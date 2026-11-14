import { NextResponse } from 'next/server';
import { getVerifiedAccount, readPdfFile } from '@/lib/server-feature-access';
import { applyToInternship } from '@/lib/server-student-features';

export const maxDuration = 60;
type Context = { params: Promise<{ id: string }> };

export async function POST(request: Request, context: Context) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: 'Internship id is invalid.' }, { status: 400 });
  try {
    const form = await request.formData();
    const cv = await readPdfFile(form.get('cv'));
    await applyToInternship(account, id, cv.name, cv.bytes);
    return NextResponse.json({ submitted: true }, { status: 201 });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to submit your CV.';
    return NextResponse.json({ message }, { status: message.startsWith('Choose') ? 400 : 403 });
  }
}
