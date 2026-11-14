import { randomUUID } from 'crypto';
import { mkdir, unlink, writeFile } from 'fs/promises';
import path from 'path';
import { del, put } from '@vercel/blob';
import { NextResponse } from 'next/server';
import { getAccountById, updateAccountProfilePicture } from '@/lib/server-accounts';
import { getAuthSessionAccountId } from '@/lib/server-auth-session';

const maxAvatarSize = 2 * 1024 * 1024;
const avatarDirectory = path.join(process.cwd(), 'uploads', 'avatars');

function detectImageType(bytes: Buffer) {
  if (bytes.length >= 3 && bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return { extension: 'jpg', contentType: 'image/jpeg' };
  }

  if (bytes.length >= 8 && bytes.subarray(0, 8).equals(Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]))) {
    return { extension: 'png', contentType: 'image/png' };
  }

  if (
    bytes.length >= 12 &&
    bytes.toString('ascii', 0, 4) === 'RIFF' &&
    bytes.toString('ascii', 8, 12) === 'WEBP'
  ) {
    return { extension: 'webp', contentType: 'image/webp' };
  }

  return null;
}

async function removeAvatarFile(profilePicture: string | null | undefined) {
  const match = profilePicture?.match(/^\/uploads\/avatars\/([0-9a-f-]{36}\.(?:jpg|png|webp))$/i);
  if (match) {
    try {
      await unlink(path.join(avatarDirectory, match[1]));
    } catch (error) {
      if ((error as NodeJS.ErrnoException).code !== 'ENOENT') throw error;
    }
    return;
  }

  if (profilePicture && /^https:\/\/[a-z0-9-]+\.public\.blob\.vercel-storage\.com\//i.test(profilePicture)) {
    await del(profilePicture);
  }
}

async function saveAvatarFile(filename: string, bytes: Buffer, contentType: string) {
  if (process.env.BLOB_READ_WRITE_TOKEN) {
    const blob = await put(`avatars/${filename}`, bytes, {
      access: 'public',
      contentType,
      addRandomSuffix: false,
    });
    return { profilePicture: blob.url, localPath: null as string | null };
  }

  if (process.env.VERCEL) {
    throw new Error('Vercel Blob storage is not configured.');
  }

  const localPath = path.join(avatarDirectory, filename);
  await mkdir(avatarDirectory, { recursive: true });
  await writeFile(localPath, bytes, { flag: 'wx' });
  return { profilePicture: `/uploads/avatars/${filename}`, localPath };
}

async function getAuthenticatedAccount(request: Request) {
  const accountId = await getAuthSessionAccountId(request);
  if (!accountId) return null;
  return getAccountById(accountId);
}

export async function POST(request: Request) {
  let createdAvatar: { profilePicture: string; localPath: string | null } | null = null;

  try {
    const account = await getAuthenticatedAccount(request);
    if (!account) {
      return NextResponse.json({ message: 'Sign in to update your profile picture.' }, { status: 401 });
    }

    const formData = await request.formData();
    const file = formData.get('file');
    if (!(file instanceof File)) {
      return NextResponse.json({ message: 'Choose an image to upload.' }, { status: 400 });
    }

    if (file.size === 0 || file.size > maxAvatarSize) {
      return NextResponse.json({ message: 'Images must be no larger than 2 MB.' }, { status: 400 });
    }

    const bytes = Buffer.from(await file.arrayBuffer());
    if (bytes.length === 0 || bytes.length > maxAvatarSize) {
      return NextResponse.json({ message: 'Images must be no larger than 2 MB.' }, { status: 400 });
    }

    const imageType = detectImageType(bytes);
    if (!imageType) {
      return NextResponse.json({ message: 'Choose a JPG, PNG, or WEBP image.' }, { status: 400 });
    }

    const filename = `${randomUUID()}.${imageType.extension}`;
    createdAvatar = await saveAvatarFile(filename, bytes, imageType.contentType);

    const updated = await updateAccountProfilePicture(account.id, createdAvatar.profilePicture);
    if (!updated?.account) {
      await removeAvatarFile(createdAvatar.profilePicture);
      return NextResponse.json({ message: 'Account not found.' }, { status: 404 });
    }

    createdAvatar = null;
    try {
      await removeAvatarFile(updated.previousProfilePicture);
    } catch (error) {
      console.error('Old profile picture cleanup failed:', error);
    }
    return NextResponse.json({ account: updated.account });
  } catch (error) {
    if (createdAvatar) {
      try { await removeAvatarFile(createdAvatar.profilePicture); } catch { /* The file may already be removed. */ }
    }
    console.error('Profile picture upload failed:', error);
    return NextResponse.json({ message: 'Unable to save the profile picture.' }, { status: 500 });
  }
}

export async function DELETE(request: Request) {
  try {
    const account = await getAuthenticatedAccount(request);
    if (!account) {
      return NextResponse.json({ message: 'Sign in to update your profile picture.' }, { status: 401 });
    }

    const updated = await updateAccountProfilePicture(account.id, null);
    if (!updated?.account) {
      return NextResponse.json({ message: 'Account not found.' }, { status: 404 });
    }

    try {
      await removeAvatarFile(updated.previousProfilePicture);
    } catch (error) {
      console.error('Profile picture cleanup failed:', error);
    }
    return NextResponse.json({ account: updated.account });
  } catch (error) {
    console.error('Profile picture removal failed:', error);
    return NextResponse.json({ message: 'Unable to remove the profile picture.' }, { status: 500 });
  }
}
