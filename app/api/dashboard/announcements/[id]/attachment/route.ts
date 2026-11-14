import { NextResponse } from 'next/server';
import type { RowDataPacket } from 'mysql2';
import { ensureMysqlSchema, getMysqlPool } from '@/lib/server-mysql';
import { getVerifiedAccount, readPdfFile, savePublicPdf } from '@/lib/server-feature-access';

export const maxDuration = 60;
type Context = { params: Promise<{ id: string }> };

export async function POST(request: Request, context: Context) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  if (!['admin', 'staff'].includes(account.role)) return NextResponse.json({ message: 'Only staff can attach files to announcements.' }, { status: 403 });
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: 'Announcement id is invalid.' }, { status: 400 });
  try {
    const form = await request.formData();
    const pdf = await readPdfFile(form.get('file'));
    const url = await savePublicPdf('announcements', pdf.name, pdf.bytes);
    await ensureMysqlSchema();
    const [existing] = await getMysqlPool().execute<RowDataPacket[]>(
      'SELECT id FROM announcements WHERE id = ? LIMIT 1', [id],
    );
    if (!existing[0]) return NextResponse.json({ message: 'Announcement not found.' }, { status: 404 });
    await getMysqlPool().execute(
      'UPDATE announcements SET attachment_url = ?, attachment_name = ? WHERE id = ?', [url, pdf.name, id],
    );
    return NextResponse.json({ attachmentUrl: url, attachmentName: pdf.name });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to upload the PDF.';
    return NextResponse.json({ message }, { status: message.startsWith('Choose') ? 400 : 500 });
  }
}
