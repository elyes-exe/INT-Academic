import { readFile } from 'fs/promises';
import path from 'path';
import { NextResponse } from 'next/server';

export const runtime = 'nodejs';

const avatarDirectory = path.join(process.cwd(), 'uploads', 'avatars');
const fileTypes: Record<string, string> = {
  jpg: 'image/jpeg',
  png: 'image/png',
  webp: 'image/webp',
};

export async function GET(
  _request: Request,
  { params }: { params: Promise<{ filename: string }> },
) {
  const { filename } = await params;
  if (!/^[0-9a-f-]{36}\.(?:jpg|png|webp)$/i.test(filename)) {
    return NextResponse.json({ message: 'Image not found.' }, { status: 404 });
  }

  const extension = filename.split('.').pop()?.toLowerCase() ?? '';
  try {
    const image = await readFile(path.join(avatarDirectory, filename));
    return new Response(Uint8Array.from(image), {
      headers: {
        'Content-Type': fileTypes[extension],
        'Cache-Control': 'public, max-age=31536000, immutable',
        'X-Content-Type-Options': 'nosniff',
      },
    });
  } catch {
    return NextResponse.json({ message: 'Image not found.' }, { status: 404 });
  }
}
