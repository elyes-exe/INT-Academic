import { randomUUID } from 'crypto';
import { mkdir, unlink, writeFile } from 'fs/promises';
import path from 'path';
import { del, put } from '@vercel/blob';
import { getAccountById } from '@/lib/server-accounts';
import { getAuthSessionAccountId } from '@/lib/server-auth-session';
import type { Account } from '@/lib/auth-types';
import type { RowDataPacket } from 'mysql2';
import { DEFAULT_ACADEMIC_YEAR, listClassSubjects } from '@/lib/server-academics';

export const maxPdfSize = 4 * 1024 * 1024;

export async function getVerifiedAccount(request: Request): Promise<Account | null> {
  const accountId = await getAuthSessionAccountId(request);
  if (!accountId) return null;
  const account = await getAccountById(accountId);
  return account?.status === 'verified' ? account : null;
}

export function isManagerRole(role: string) {
  return role === 'admin' || role === 'staff';
}

export function canUploadClassMaterials(role: string) {
  return isManagerRole(role) || role === 'teacher' || role === 'prof';
}

export function safePdfName(name: string) {
  const base = path.basename(name || 'document.pdf');
  const safe = base.normalize('NFKC').replace(/[^\w.() -]/g, '_').replace(/\s+/g, ' ').trim();
  return (safe || 'document.pdf').slice(0, 240);
}

export async function readPdfFile(file: FormDataEntryValue | null) {
  if (!(file instanceof File)) throw new Error('Choose a PDF file.');
  if (file.size <= 0 || file.size > maxPdfSize) throw new Error('PDF files must be no larger than 4 MB.');
  const bytes = Buffer.from(await file.arrayBuffer());
  if (bytes.length < 5 || bytes.subarray(0, 5).toString('ascii') !== '%PDF-') {
    throw new Error('The selected file is not a valid PDF.');
  }
  return { bytes, name: safePdfName(file.name) };
}

export async function savePublicPdf(folder: string, _name: string, bytes: Buffer) {
  const filename = `${randomUUID()}.pdf`;
  if (process.env.BLOB_READ_WRITE_TOKEN) {
    const blob = await put(`${folder}/${filename}`, bytes, {
      access: 'public',
      contentType: 'application/pdf',
      addRandomSuffix: false,
    });
    return blob.url;
  }
  if (process.env.VERCEL) throw new Error('Vercel Blob storage is not configured.');
  const relativePath = path.join('uploads', 'documents', folder, filename).replace(/\\/g, '/');
  const absolutePath = path.join(process.cwd(), 'public', relativePath);
  await mkdir(path.dirname(absolutePath), { recursive: true });
  await writeFile(absolutePath, bytes, { flag: 'wx' });
  return `/${relativePath}`;
}

export async function readChatAttachment(file: FormDataEntryValue | null) {
  if (!(file instanceof File)) throw new Error('Choose an image or PDF attachment.');
  if (file.size <= 0 || file.size > 4 * 1024 * 1024) throw new Error('Attachments must be smaller than 4 MB.');
  const bytes = Buffer.from(await file.arrayBuffer());
  const head = bytes.subarray(0, 16);
  let type: 'image' | 'pdf';
  let extension: string;
  let contentType: string;
  if (bytes.subarray(0, 5).toString('ascii') === '%PDF-') {
    type = 'pdf'; extension = 'pdf'; contentType = 'application/pdf';
  } else if (head[0] === 0xff && head[1] === 0xd8 && head[2] === 0xff) {
    type = 'image'; extension = 'jpg'; contentType = 'image/jpeg';
  } else if (head.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]))) {
    type = 'image'; extension = 'png'; contentType = 'image/png';
  } else if (head.subarray(0, 4).toString('ascii') === 'RIFF' && head.subarray(8, 12).toString('ascii') === 'WEBP') {
    type = 'image'; extension = 'webp'; contentType = 'image/webp';
  } else {
    throw new Error('Only valid JPG, PNG, WEBP images or PDF files are supported.');
  }
  const rawName = path.basename(file.name || `attachment.${extension}`);
  const name = rawName.normalize('NFKC').replace(/[^\w.() -]/g, '_').replace(/\s+/g, ' ').trim().slice(0, 240) || `attachment.${extension}`;
  return { bytes, name, type, extension, contentType };
}

export async function savePublicChatAttachment(extension: string, contentType: string, bytes: Buffer) {
  const filename = `${randomUUID()}.${extension}`;
  if (process.env.BLOB_READ_WRITE_TOKEN) {
    const blob = await put(`chat/${filename}`, bytes, {
      access: 'public',
      contentType,
      addRandomSuffix: false,
    });
    return blob.url;
  }
  if (process.env.VERCEL) throw new Error('Vercel Blob storage is not configured.');
  const relativePath = path.join('uploads', 'chat', filename).replace(/\\/g, '/');
  const absolutePath = path.join(process.cwd(), 'public', relativePath);
  await mkdir(path.dirname(absolutePath), { recursive: true });
  await writeFile(absolutePath, bytes, { flag: 'wx' });
  return `/${relativePath}`;
}

export async function deletePublicChatAttachment(url: string) {
  if (process.env.BLOB_READ_WRITE_TOKEN) {
    let parsed: URL | null = null;
    try { parsed = new URL(url); } catch { parsed = null; }
    const isChatBlob = parsed?.protocol === 'https:'
      && parsed.hostname.endsWith('public.blob.vercel-storage.com')
      && /^\/chat\/[0-9a-f-]{36}\.(jpg|png|webp|pdf)$/i.test(parsed.pathname);
    if (parsed && isChatBlob) {
      await del(url);
      return;
    }
  }

  if (url.startsWith('/uploads/chat/')) {
    const filename = path.basename(url);
    if (/^[0-9a-f-]{36}\.(jpg|png|webp|pdf)$/i.test(filename)) {
      await unlink(path.join(process.cwd(), 'public', 'uploads', 'chat', filename)).catch((error: NodeJS.ErrnoException) => {
        if (error.code !== 'ENOENT') throw error;
      });
    }
  }
}

export function currentAcademicYear() {
  const now = new Date();
  const year = now.getUTCFullYear();
  const startsThisYear = now.getUTCMonth() + 1 >= 9;
  const start = startsThisYear ? year : year - 1;
  return `${start}-${start + 1}`;
}

export async function validateClassSubject(classNameInput: unknown, subjectIdInput: unknown) {
  const className = typeof classNameInput === 'string' ? classNameInput.trim() : '';
  const subjectId = Number(subjectIdInput);
  if (!className || !Number.isInteger(subjectId) || subjectId <= 0) {
    throw new Error('Choose a class and one of its subjects.');
  }

  const result = await listClassSubjects(className, DEFAULT_ACADEMIC_YEAR);
  const subject = result.subjects.find((item) => item.id === subjectId);
  if (!result.classInfo || !subject) throw new Error('That subject is not available for the selected class.');
  return {
    classId: result.classInfo.id,
    className: result.classInfo.name,
    subjectId: subject.id,
    subjectName: subject.name,
  };
}
