'use client';

import { useCallback, useEffect, useMemo, useState } from 'react';
import { BookOpen, Download, FileText, LoaderCircle, Plus, Trash2, UploadCloud } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { getCurrentAccount, type Account } from '@/lib/local-auth';

type Material = { id: number; className: string; subjectId: number; subjectName: string; title: string; fileName: string; fileUrl: string; uploadedBy: string; createdAt: string };
type AcademicClass = { id: number; name: string };
type Subject = { id: number; name: string; category: string; teacherName?: string };

async function readJson<T>(response: Response): Promise<T> {
  const body = await response.json();
  if (!response.ok) throw new Error(body.message || 'Request failed.');
  return body as T;
}

export default function MaterialsPage() {
  const [account, setAccount] = useState<Account | null>(null);
  const [classes, setClasses] = useState<AcademicClass[]>([]);
  const [className, setClassName] = useState('');
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [subjectId, setSubjectId] = useState('');
  const [materials, setMaterials] = useState<Material[]>([]);
  const [title, setTitle] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const isManager = account?.role === 'admin' || account?.role === 'staff';
  const canUpload = isManager || account?.role === 'teacher' || account?.role === 'prof';
  const grouped = useMemo(() => materials.reduce<Record<string, Material[]>>((acc, item) => {
    (acc[item.subjectName] ??= []).push(item);
    return acc;
  }, {}), [materials]);

  const loadMaterials = useCallback(async (selectedClass: string) => {
    if (!selectedClass) { setMaterials([]); setLoading(false); return; }
    setLoading(true);
    try {
      const response = await fetch(`/api/learning-materials?className=${encodeURIComponent(selectedClass)}`);
      const body = await readJson<{ materials: Material[] }>(response);
      setMaterials(body.materials);
      setError('');
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load materials.');
    } finally { setLoading(false); }
  }, []);

  useEffect(() => {
    let active = true;
    void (async () => {
      try {
        const current = await getCurrentAccount();
        if (!active || !current) return;
        setAccount(current);
        if (current.className) setClassName(current.className);
        if (current.role === 'admin' || current.role === 'staff') {
          const response = await fetch('/api/academic/catalogue?academicYear=2026-2027');
          const data = await readJson<{ classes: AcademicClass[] }>(response);
          if (active) {
            setClasses(data.classes);
            if (!current.className && data.classes[0]) setClassName(data.classes[0].name);
          }
        }
      } catch (cause) { if (active) setError(cause instanceof Error ? cause.message : 'Unable to load classes.'); }
    })();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!className) return;
    void loadMaterials(className);
    void fetch(`/api/academic/subjects?className=${encodeURIComponent(className)}&academicYear=2026-2027`)
      .then((response) => readJson<{ subjects: Subject[] }>(response))
      .then((data) => { setSubjects(data.subjects); setSubjectId((old) => data.subjects.some((item) => String(item.id) === old) ? old : String(data.subjects[0]?.id ?? '')); })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Unable to load subjects.'));
  }, [className, loadMaterials]);

  const handleUpload = async (event: React.FormEvent) => {
    event.preventDefault();
    if (!file || !className || !subjectId) { setError('Choose a class, subject, and PDF file.'); return; }
    setBusy(true); setError('');
    const form = new FormData();
    form.set('className', className); form.set('subjectId', subjectId); form.set('title', title.trim()); form.set('file', file);
    try {
      await readJson(await fetch('/api/learning-materials', { method: 'POST', body: form }));
      setTitle(''); setFile(null);
      const input = document.getElementById('material-pdf') as HTMLInputElement | null;
      if (input) input.value = '';
      await loadMaterials(className);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to upload the PDF.'); }
    finally { setBusy(false); }
  };

  const removeMaterial = async (id: number) => {
    if (!window.confirm('Remove this PDF from the class materials?')) return;
    try {
      await readJson(await fetch(`/api/learning-materials?id=${id}`, { method: 'DELETE' }));
      await loadMaterials(className);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to remove material.'); }
  };

  return (
    <div className="space-y-6 p-6 md:p-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <p className="mb-2 flex items-center gap-2 text-sm font-semibold text-primary"><BookOpen className="h-4 w-4" /> CLASS LEARNING</p>
          <h1 className="text-3xl font-bold text-foreground">Subject materials</h1>
          <p className="mt-2 text-muted-foreground">PDF lessons and resources, organized by class and subject.</p>
        </div>
        {isManager && <select aria-label="Choose class" className="h-11 rounded-xl border border-border bg-card px-3 text-foreground" value={className} onChange={(event) => setClassName(event.target.value)}>
          <option value="">Choose a class</option>{classes.map((item) => <option key={item.id} value={item.name}>{item.name}</option>)}
        </select>}
      </div>

      {error && <p role="alert" className="rounded-xl border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{error}</p>}

      {canUpload && <Card className="rounded-2xl border-border bg-card p-5 shadow-sm md:p-6">
        <h2 className="mb-4 flex items-center gap-2 text-lg font-semibold"><UploadCloud className="h-5 w-5 text-primary" /> Upload a subject PDF</h2>
        <form onSubmit={handleUpload} className="grid gap-4 md:grid-cols-2">
          {!isManager && <div className="flex items-center rounded-xl border border-border bg-muted/30 px-3 text-sm">{className || 'Your account needs a class assignment.'}</div>}
          <select className="h-11 rounded-xl border border-border bg-background px-3 text-foreground" value={subjectId} onChange={(event) => setSubjectId(event.target.value)} required>
            <option value="">Choose subject</option>{subjects.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.category}</option>)}
          </select>
          <Input value={title} onChange={(event) => setTitle(event.target.value)} placeholder="PDF title" maxLength={255} required />
          <Input id="material-pdf" type="file" accept="application/pdf,.pdf" onChange={(event) => setFile(event.target.files?.[0] ?? null)} required className="cursor-pointer" />
          <div className="flex items-center justify-end"><Button type="submit" disabled={busy || !className || !subjects.length} className="gap-2 rounded-xl">{busy ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Plus className="h-4 w-4" />} Upload PDF</Button></div>
        </form>
        <p className="mt-3 text-xs text-muted-foreground">PDF only, up to 4 MB. Students in the selected class can view it.</p>
      </Card>}

      {loading ? <div className="flex items-center justify-center py-16 text-muted-foreground"><LoaderCircle className="mr-2 h-5 w-5 animate-spin" /> Loading class materials…</div>
        : Object.keys(grouped).length === 0 ? <Card className="rounded-2xl border-dashed border-border p-10 text-center"><BookOpen className="mx-auto mb-3 h-8 w-8 text-muted-foreground" /><h2 className="font-semibold">No PDFs yet</h2><p className="mt-1 text-sm text-muted-foreground">Uploaded material will appear here under its subject.</p></Card>
        : <div className="space-y-5">{Object.entries(grouped).map(([subject, items]) => <section key={subject}>
          <div className="mb-3 flex items-center justify-between"><h2 className="text-lg font-semibold">{subject}</h2><span className="text-sm text-muted-foreground">{items.length} file{items.length === 1 ? '' : 's'}</span></div>
          <div className="grid gap-3 md:grid-cols-2">{items.map((item) => <Card key={item.id} className="flex items-center gap-4 rounded-2xl border-border bg-card p-4 shadow-sm">
            <div className="rounded-xl bg-primary/10 p-3 text-primary"><FileText className="h-5 w-5" /></div>
            <div className="min-w-0 flex-1"><p className="truncate font-semibold">{item.title}</p><p className="truncate text-sm text-muted-foreground">{item.fileName} · {new Date(item.createdAt).toLocaleDateString()}</p></div>
            <a href={item.fileUrl} download={item.fileName} aria-label={`Download ${item.title}`} className="rounded-lg p-2 text-primary hover:bg-primary/10"><Download className="h-5 w-5" /></a>
            {canUpload && (isManager || item.uploadedBy === account?.id) && <button type="button" aria-label={`Remove ${item.title}`} onClick={() => void removeMaterial(item.id)} className="rounded-lg p-2 text-muted-foreground hover:bg-destructive/10 hover:text-destructive"><Trash2 className="h-4 w-4" /></button>}
          </Card>)}</div>
        </section>)}</div>}
    </div>
  );
}
