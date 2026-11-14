import { NextResponse } from 'next/server';
import { canUploadClassMaterials, getVerifiedAccount, readPdfFile, savePublicPdf, validateClassSubject } from '@/lib/server-feature-access';
import { createMaterial, deleteMaterial, getMaterialClassForAccount, listMaterials } from '@/lib/server-student-features';

export const maxDuration = 60;

export async function GET(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  try {
    const requested = new URL(request.url).searchParams.get('className');
    const className = await getMaterialClassForAccount(account, requested);
    return NextResponse.json({ materials: await listMaterials(className), className });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to load materials.' }, { status: 403 });
  }
}

export async function POST(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  if (!canUploadClassMaterials(account.role)) return NextResponse.json({ message: 'Only teachers and staff can upload subject materials.' }, { status: 403 });
  try {
    const form = await request.formData();
    const linked = await validateClassSubject(form.get('className'), form.get('subjectId'));
    if (!['admin', 'staff'].includes(account.role) && account.className !== linked.className) {
      return NextResponse.json({ message: 'You can only upload materials for your assigned class.' }, { status: 403 });
    }
    const file = await readPdfFile(form.get('file'));
    const url = await savePublicPdf('learning-materials', file.name, file.bytes);
    const material = await createMaterial({
      account,
      className: form.get('className'),
      subjectId: form.get('subjectId'),
      title: form.get('title'),
      fileName: file.name,
      fileUrl: url,
    });
    return NextResponse.json({ material }, { status: 201 });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to upload the PDF.';
    return NextResponse.json({ message }, { status: message.startsWith('Choose') || message.startsWith('Enter') ? 400 : 403 });
  }
}

export async function DELETE(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  if (!canUploadClassMaterials(account.role)) return NextResponse.json({ message: 'You cannot remove materials.' }, { status: 403 });
  const id = new URL(request.url).searchParams.get('id') ?? '';
  if (!/^\d+$/.test(id)) return NextResponse.json({ message: 'Material id is required.' }, { status: 400 });
  try {
    const deleted = await deleteMaterial(account, id);
    return deleted
      ? NextResponse.json({ deleted: true })
      : NextResponse.json({ message: 'Material not found.' }, { status: 404 });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to remove the material.' }, { status: 403 });
  }
}
