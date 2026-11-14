import { NextResponse } from 'next/server';
import { getVerifiedAccount } from '@/lib/server-feature-access';
import { getInternshipCv } from '@/lib/server-student-features';

type Context = { params: Promise<{ applicationId: string }> };

export async function GET(request: Request, context: Context) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const { applicationId } = await context.params;
  if (!/^\d+$/.test(applicationId)) return NextResponse.json({ message: 'Application id is invalid.' }, { status: 400 });
  try {
    const cv = await getInternshipCv(account, applicationId);
    if (!cv) return NextResponse.json({ message: 'CV not found.' }, { status: 404 });
    const safeName = cv.name.replace(/["\\\r\n]/g, '_');
    return new Response(new Uint8Array(cv.data), {
      headers: {
        'Content-Type': 'application/pdf',
        'Content-Disposition': `attachment; filename="${safeName}"`,
        'Cache-Control': 'private, no-store',
        'X-Content-Type-Options': 'nosniff',
      },
    });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to access this CV.' }, { status: 403 });
  }
}
