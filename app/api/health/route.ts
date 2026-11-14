import { NextResponse } from 'next/server';
import { ensureMysqlSchema, getMysqlPool } from '@/lib/server-mysql';

export const runtime = 'nodejs';

export async function GET() {
  try {
    await ensureMysqlSchema();
    await getMysqlPool().query('SELECT 1');
    return NextResponse.json({ status: 'ok' });
  } catch (error) {
    console.error('[health] API or database is unavailable:', error);
    return NextResponse.json({ status: 'unavailable' }, { status: 503 });
  }
}
