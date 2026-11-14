import { createHmac, randomInt, randomUUID, timingSafeEqual } from 'crypto';
import type { RowDataPacket } from 'mysql2';
import { ensureMysqlSchema, getMysqlPool } from '@/lib/server-mysql';
import { getAuthSessionSigningSecret } from '@/lib/server-auth-session';

export type VerificationPurpose = 'signup' | 'password-reset';

type VerificationRecord = RowDataPacket & {
  email: string;
  code_hash: string;
  purpose: VerificationPurpose;
  expires_at: number | string;
};

const codeLifetimeMs = 15 * 60 * 1000;

function normalizeEmail(email: string) {
  return email.trim().toLowerCase();
}

async function hashCode(verificationId: string, code: string) {
  const secret = await getAuthSessionSigningSecret();
  return createHmac('sha256', secret)
    .update(`${verificationId}\0${code.trim()}`)
    .digest('hex');
}

export async function createVerificationCode(email: string, purpose: VerificationPurpose) {
  await ensureMysqlSchema();

  const verificationId = randomUUID();
  const code = String(randomInt(100000, 1000000));
  const expiresAt = Date.now() + codeLifetimeMs;
  const codeHash = await hashCode(verificationId, code);
  const pool = getMysqlPool();

  await pool.execute('DELETE FROM verification_codes WHERE expires_at <= ?', [Date.now()]);
  await pool.execute(
    'INSERT INTO verification_codes (id, email, code_hash, purpose, expires_at) VALUES (?, ?, ?, ?, ?)',
    [verificationId, normalizeEmail(email), codeHash, purpose, expiresAt],
  );

  return { verificationId, code, expiresAt };
}

export async function verifyEmailCode(input: {
  verificationId: string;
  email: string;
  code: string;
  purpose: VerificationPurpose;
}) {
  await ensureMysqlSchema();

  const pool = getMysqlPool();
  const [rows] = await pool.execute<VerificationRecord[]>(
    'SELECT email, code_hash, purpose, expires_at FROM verification_codes WHERE id = ? LIMIT 1',
    [input.verificationId],
  );
  const record = rows[0];

  if (!record || Number(record.expires_at) <= Date.now()) {
    if (record) {
      await pool.execute('DELETE FROM verification_codes WHERE id = ?', [input.verificationId]);
    }
    return { success: false, message: 'The verification code expired. Please request a new one.' };
  }

  const storedHash = Buffer.from(record.code_hash, 'hex');
  const suppliedHash = Buffer.from(await hashCode(input.verificationId, input.code), 'hex');
  const matches =
    record.email === normalizeEmail(input.email) &&
    record.purpose === input.purpose &&
    storedHash.length === suppliedHash.length &&
    timingSafeEqual(storedHash, suppliedHash);

  if (!matches) {
    return { success: false, message: 'Invalid verification code.' };
  }

  await pool.execute('DELETE FROM verification_codes WHERE id = ?', [input.verificationId]);
  return { success: true };
}
