import { NextResponse } from 'next/server';
import { getVerifiedAccount } from '@/lib/server-feature-access';
import { listInternshipApplications } from '@/lib/server-student-features';

type Context = { params: Promise<{ id: string }> };

export async function GET(request: Request, context: Context) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const { id } = await context.params;
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: 'Internship id is invalid.' }, { status: 400 });
  try {
    return NextResponse.json({ applications: await listInternshipApplications(account, id) });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to load applications.' }, { status: 403 });
  }
}
