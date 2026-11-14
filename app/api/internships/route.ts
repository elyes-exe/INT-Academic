import { NextResponse } from 'next/server';
import { getVerifiedAccount, isManagerRole } from '@/lib/server-feature-access';
import { deleteInternship, listInternships, saveInternship } from '@/lib/server-student-features';

export async function GET(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const className = isManagerRole(account.role) ? undefined : account.className;
  if (!className) return NextResponse.json({ message: 'Your account must be assigned to a class first.' }, { status: 403 });
  return NextResponse.json({ internships: await listInternships(className) });
}

export async function POST(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  try {
    const internship = await saveInternship(account, await request.json());
    return NextResponse.json({ internship }, { status: 201 });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to create this internship offer.';
    return NextResponse.json({ message }, { status: message.startsWith('Complete') || message.startsWith('Choose') ? 400 : 403 });
  }
}

export async function PUT(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const body = await request.json();
  if (!/^\d+$/.test(String(body.id ?? ''))) return NextResponse.json({ message: 'Internship id is required.' }, { status: 400 });
  try {
    const internship = await saveInternship(account, body, String(body.id));
    return internship
      ? NextResponse.json({ internship })
      : NextResponse.json({ message: 'Internship offer not found.' }, { status: 404 });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to update this internship offer.';
    return NextResponse.json({ message }, { status: message.startsWith('Complete') || message.startsWith('Choose') ? 400 : 403 });
  }
}

export async function DELETE(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  const id = new URL(request.url).searchParams.get('id') ?? '';
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: 'Internship id is required.' }, { status: 400 });
  try {
    const deleted = await deleteInternship(account, id);
    return deleted
      ? NextResponse.json({ deleted: true })
      : NextResponse.json({ message: 'Internship offer not found.' }, { status: 404 });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to remove the offer.' }, { status: 403 });
  }
}
