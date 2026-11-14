import { NextResponse } from 'next/server';
import { getVerifiedAccount, readChatAttachment, savePublicChatAttachment } from '@/lib/server-feature-access';
import { deleteOwnChatMessage, getChatMessages, getMaterialClassForAccount, postChatMessage } from '@/lib/server-student-features';

export async function GET(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  try {
    const requested = new URL(request.url).searchParams.get('className');
    const className = await getMaterialClassForAccount(account, requested);
    return NextResponse.json({ className, messages: await getChatMessages(className) });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to load group chat.' }, { status: 403 });
  }
}

export async function POST(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  try {
    const isMultipart = request.headers.get('content-type')?.toLowerCase().includes('multipart/form-data');
    let body: { message?: unknown; className?: unknown };
    let attachment: { url: string; name: string; type: 'image' | 'pdf' } | null = null;
    if (isMultipart) {
      const form = await request.formData();
      body = { message: form.get('message'), className: form.get('className') };
      const file = form.get('attachment');
      if (file instanceof File) {
        const validated = await readChatAttachment(file);
        const url = await savePublicChatAttachment(validated.extension, validated.contentType, validated.bytes);
        attachment = { url, name: validated.name, type: validated.type };
      }
    } else {
      body = await request.json();
    }
    const message = await postChatMessage(account, body.message, body.className, attachment);
    return NextResponse.json({ message }, { status: 201 });
  } catch (error) {
    const message = error instanceof Error ? error.message : 'Unable to post your message.';
    const isInputError = ['Write', 'Choose', 'Attachments', 'Only valid'].some((prefix) => message.startsWith(prefix));
    return NextResponse.json({ message }, { status: isInputError ? 400 : 403 });
  }
}

export async function DELETE(request: Request) {
  const account = await getVerifiedAccount(request);
  if (!account) return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });

  const messageId = new URL(request.url).searchParams.get('messageId');
  if (!messageId || !/^\d{1,15}$/.test(messageId) || Number(messageId) < 1) {
    return NextResponse.json({ message: 'Choose a valid message to unsend.' }, { status: 400 });
  }

  try {
    const removed = await deleteOwnChatMessage(account, messageId);
    if (!removed) return NextResponse.json({ message: 'Message not found or it is not yours to unsend.' }, { status: 404 });
    return NextResponse.json({ message: 'Message unsent.' });
  } catch (error) {
    return NextResponse.json({ message: error instanceof Error ? error.message : 'Unable to unsend the message.' }, { status: 500 });
  }
}
