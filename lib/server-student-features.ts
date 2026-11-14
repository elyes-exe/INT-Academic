import type { ResultSetHeader, RowDataPacket } from 'mysql2';
import type { Account } from '@/lib/auth-types';
import { DEFAULT_ACADEMIC_YEAR } from '@/lib/server-academics';
import { ensureMysqlSchema, getMysqlPool } from '@/lib/server-mysql';
import { deletePublicChatAttachment, validateClassSubject } from '@/lib/server-feature-access';

export type ChatMessage = {
  id: number;
  className: string;
  senderId: string;
  senderName: string;
  senderRole: string;
  message: string;
  attachmentUrl: string | null;
  attachmentName: string | null;
  attachmentType: 'image' | 'pdf' | null;
  createdAt: string;
};

function asIso(value: Date | string) {
  return value instanceof Date ? value.toISOString() : new Date(String(value)).toISOString();
}

function asDateOnly(value: Date | string) {
  return value instanceof Date ? value.toISOString().slice(0, 10) : String(value).slice(0, 10);
}

function chatRow(row: RowDataPacket): ChatMessage {
  return {
    id: Number(row.id),
    className: String(row.class_name),
    senderId: String(row.sender_id),
    senderName: String(row.sender_name),
    senderRole: String(row.sender_role),
    message: String(row.message),
    attachmentUrl: row.attachment_url ? String(row.attachment_url) : null,
    attachmentName: row.attachment_name ? String(row.attachment_name) : null,
    attachmentType: row.attachment_type === 'image' || row.attachment_type === 'pdf' ? row.attachment_type : null,
    createdAt: asIso(row.created_at),
  };
}

export async function getChatMessages(className: string) {
  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    `SELECT id, class_name, sender_id, sender_name, sender_role, message, attachment_url, attachment_name, attachment_type, created_at
     FROM group_chat_messages WHERE class_name = ? ORDER BY id DESC LIMIT 100`,
    [className],
  );
  return rows.reverse().map(chatRow);
}

export async function postChatMessage(
  account: Account,
  messageInput: unknown,
  requestedClass?: unknown,
  attachment?: { url: string; name: string; type: 'image' | 'pdf' } | null,
) {
  const message = typeof messageInput === 'string' ? messageInput.trim() : '';
  const isManager = ['admin', 'staff'].includes(account.role);
  const className = (isManager && typeof requestedClass === 'string' ? requestedClass : account.className)?.trim() ?? '';
  if (!className) throw new Error('Your account must be assigned to a class first.');
  if (!isManager && className !== account.className) throw new Error('You can only post in your assigned class.');
  if ((!message && !attachment) || message.length > 2000) throw new Error('Write up to 2,000 characters or add an attachment.');
  await ensureMysqlSchema();
  const [result] = await getMysqlPool().execute<ResultSetHeader>(
    `INSERT INTO group_chat_messages (class_name, sender_id, sender_name, sender_role, message, attachment_url, attachment_name, attachment_type)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?)`,
    [className, account.id, account.fullName, account.role, message, attachment?.url ?? null, attachment?.name ?? null, attachment?.type ?? null],
  );
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    `SELECT id, class_name, sender_id, sender_name, sender_role, message, attachment_url, attachment_name, attachment_type, created_at
     FROM group_chat_messages WHERE id = ? LIMIT 1`,
    [result.insertId],
  );
  return chatRow(rows[0]);
}

export async function deleteOwnChatMessage(account: Account, idInput: string) {
  const id = idInput.trim();
  if (!/^\d{1,15}$/.test(id) || Number(id) < 1) throw new Error('Choose a valid message to unsend.');

  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT attachment_url FROM group_chat_messages WHERE id = ? AND sender_id = ? LIMIT 1',
    [id, account.id],
  );
  const message = rows[0];
  if (!message) return false;

  const [result] = await getMysqlPool().execute<ResultSetHeader>(
    'DELETE FROM group_chat_messages WHERE id = ? AND sender_id = ?',
    [id, account.id],
  );
  if (result.affectedRows === 0) return false;

  if (message.attachment_url) {
    try {
      await deletePublicChatAttachment(String(message.attachment_url));
    } catch (error) {
      console.warn('Unable to remove an attachment for an unsent chat message.', error);
    }
  }
  return true;
}

export async function listMaterials(className: string) {
  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    `SELECT id, class_name, subject_id, subject_name, title, file_name, file_url, uploaded_by, created_at
     FROM learning_materials WHERE class_name = ? ORDER BY created_at DESC, id DESC`,
    [className],
  );
  return rows.map((row) => ({
    id: Number(row.id),
    className: String(row.class_name),
    subjectId: Number(row.subject_id),
    subjectName: String(row.subject_name),
    title: String(row.title),
    fileName: String(row.file_name),
    fileUrl: String(row.file_url),
    uploadedBy: String(row.uploaded_by),
    createdAt: asIso(row.created_at),
  }));
}

export async function createMaterial(input: {
  account: Account;
  className: unknown;
  subjectId: unknown;
  title: unknown;
  fileName: string;
  fileUrl: string;
}) {
  const title = typeof input.title === 'string' ? input.title.trim() : '';
  if (!title || title.length > 255) throw new Error('Enter a title of up to 255 characters.');
  const linked = await validateClassSubject(input.className, input.subjectId);
  if (!['admin', 'staff'].includes(input.account.role) && input.account.className !== linked.className) {
    throw new Error('You can only upload materials for your assigned class.');
  }
  await ensureMysqlSchema();
  const [result] = await getMysqlPool().execute<ResultSetHeader>(
    `INSERT INTO learning_materials (class_name, subject_id, subject_name, title, file_name, file_url, uploaded_by)
     VALUES (?, ?, ?, ?, ?, ?, ?)`,
    [linked.className, linked.subjectId, linked.subjectName, title, input.fileName, input.fileUrl, input.account.id],
  );
  return (await listMaterials(linked.className)).find((item) => item.id === Number(result.insertId)) ?? null;
}

export async function deleteMaterial(account: Account, idInput: string) {
  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT id, class_name, uploaded_by FROM learning_materials WHERE id = ? LIMIT 1', [idInput],
  );
  const material = rows[0];
  if (!material) return false;
  const manager = ['admin', 'staff'].includes(account.role);
  if (!manager && (account.className !== String(material.class_name) || String(material.uploaded_by) !== account.id)) {
    throw new Error('You can only remove materials you uploaded for your assigned class.');
  }
  await getMysqlPool().execute('DELETE FROM learning_materials WHERE id = ?', [idInput]);
  return true;
}

export async function listInternships(className?: string) {
  await ensureMysqlSchema();
  const [rows] = className
    ? await getMysqlPool().execute<RowDataPacket[]>(
        `SELECT * FROM internship_offers WHERE class_name = ? AND status = 'open' ORDER BY created_at DESC, id DESC`, [className],
      )
    : await getMysqlPool().query<RowDataPacket[]>(
        'SELECT * FROM internship_offers ORDER BY created_at DESC, id DESC',
      );
  return rows.map((row) => ({
    id: Number(row.id),
    title: String(row.title),
    company: String(row.company),
    description: String(row.description),
    className: String(row.class_name),
    subjectId: Number(row.subject_id),
    subjectName: String(row.subject_name),
    contactEmail: String(row.contact_email),
    deadline: row.deadline ? asDateOnly(row.deadline as Date | string) : null,
    status: String(row.status),
    createdAt: asIso(row.created_at),
  }));
}

export async function saveInternship(account: Account, input: Record<string, unknown>, id?: string) {
  if (!['admin', 'staff'].includes(account.role)) throw new Error('Only administrators and staff can manage internship offers.');
  const title = typeof input.title === 'string' ? input.title.trim() : '';
  const company = typeof input.company === 'string' ? input.company.trim() : '';
  const description = typeof input.description === 'string' ? input.description.trim() : '';
  const status = input.status === 'closed' ? 'closed' : 'open';
  const deadline = typeof input.deadline === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(input.deadline) ? input.deadline : null;
  const contactEmail = typeof input.contactEmail === 'string' && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(input.contactEmail)
    ? input.contactEmail.trim().slice(0, 255) : 'intyathrebstage@gmail.com';
  if (!title || title.length > 255 || !description || description.length > 10000 || company.length > 255) {
    throw new Error('Complete the internship title, company, and description with valid values.');
  }
  const linked = await validateClassSubject(input.className, input.subjectId);
  await ensureMysqlSchema();
  if (id) {
    await getMysqlPool().execute(
      `UPDATE internship_offers SET title = ?, company = ?, description = ?, class_name = ?, subject_id = ?,
       subject_name = ?, contact_email = ?, deadline = ?, status = ? WHERE id = ?`,
      [title, company, description, linked.className, linked.subjectId, linked.subjectName, contactEmail, deadline, status, id],
    );
    return (await listInternships()).find((item) => item.id === Number(id)) ?? null;
  }
  const [result] = await getMysqlPool().execute<ResultSetHeader>(
    `INSERT INTO internship_offers (title, company, description, class_name, subject_id, subject_name,
     contact_email, deadline, status, created_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    [title, company, description, linked.className, linked.subjectId, linked.subjectName, contactEmail, deadline, status, account.id],
  );
  return (await listInternships()).find((item) => item.id === Number(result.insertId)) ?? null;
}

export async function deleteInternship(account: Account, id: string) {
  if (!['admin', 'staff'].includes(account.role)) throw new Error('Only administrators and staff can manage internship offers.');
  await ensureMysqlSchema();
  const [result] = await getMysqlPool().execute<ResultSetHeader>('DELETE FROM internship_offers WHERE id = ?', [id]);
  return result.affectedRows > 0;
}

export async function applyToInternship(account: Account, id: string, cvName: string, cvData: Buffer) {
  if (account.role !== 'student') throw new Error('Only students can submit internship applications.');
  await ensureMysqlSchema();
  const [offers] = await getMysqlPool().execute<RowDataPacket[]>(
    `SELECT id FROM internship_offers WHERE id = ? AND class_name = ? AND status = 'open' LIMIT 1`,
    [id, account.className ?? ''],
  );
  if (!offers[0]) throw new Error('This internship is not available for your class.');
  await getMysqlPool().execute(
    `INSERT INTO internship_applications (internship_id, student_id, student_name, student_email, cv_name, cv_data)
     VALUES (?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE student_name = VALUES(student_name),
     student_email = VALUES(student_email), cv_name = VALUES(cv_name), cv_data = VALUES(cv_data),
     status = 'submitted', created_at = CURRENT_TIMESTAMP`,
    [id, account.id, account.fullName, account.email, cvName, cvData],
  );
}

export async function listInternshipApplications(account: Account, id: string) {
  if (!['admin', 'staff'].includes(account.role)) throw new Error('Only administrators and staff can view applications.');
  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    `SELECT id, internship_id, student_id, student_name, student_email, cv_name, status, created_at
     FROM internship_applications WHERE internship_id = ? ORDER BY created_at DESC`, [id],
  );
  return rows.map((row) => ({
    id: Number(row.id),
    internshipId: Number(row.internship_id),
    studentId: String(row.student_id),
    studentName: String(row.student_name),
    studentEmail: String(row.student_email),
    cvName: String(row.cv_name),
    status: String(row.status),
    createdAt: asIso(row.created_at),
  }));
}

export async function getInternshipCv(account: Account, applicationId: string) {
  await ensureMysqlSchema();
  const [rows] = await getMysqlPool().execute<RowDataPacket[]>(
    'SELECT student_id, cv_name, cv_data FROM internship_applications WHERE id = ? LIMIT 1', [applicationId],
  );
  const row = rows[0];
  if (!row) return null;
  if (account.id !== String(row.student_id) && !['admin', 'staff'].includes(account.role)) {
    throw new Error('You cannot access another student\'s CV.');
  }
  return { name: String(row.cv_name), data: Buffer.from(row.cv_data as Buffer) };
}

export async function getMaterialClassForAccount(account: Account, requestedClass?: string | null) {
  const manager = ['admin', 'staff'].includes(account.role);
  const className = manager ? requestedClass?.trim() : account.className?.trim();
  if (!className) throw new Error('Choose a class.' );
  if (!manager && account.className !== className) throw new Error('You can only view your assigned class.');
  return className;
}

export const currentFeatureAcademicYear = DEFAULT_ACADEMIC_YEAR;
