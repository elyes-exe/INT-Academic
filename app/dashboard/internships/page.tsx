'use client';

import { useEffect, useState } from 'react';
import { BriefcaseBusiness, Download, FileText, LoaderCircle, Mail, Plus, Send, Trash2 } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { getCurrentAccount, type Account } from '@/lib/local-auth';
import { useLanguage } from '@/lib/language-context';

type Internship = { id: number; title: string; company: string; description: string; className: string; subjectId: number; subjectName: string; contactEmail: string; deadline: string | null; status: string; createdAt: string };
type AcademicClass = { id: number; name: string };
type Subject = { id: number; name: string; category: string };
type Application = { id: number; studentName: string; studentEmail: string; cvName: string; status: string; createdAt: string };
async function json<T>(response: Response): Promise<T> { const body = await response.json(); if (!response.ok) throw new Error(body.message || 'Request failed.'); return body as T; }

const emptyForm = { title: '', company: '', description: '', className: '', subjectId: '', contactEmail: 'intyathrebstage@gmail.com', deadline: '' };

export default function InternshipsPage() {
  const { t } = useLanguage();
  const [account, setAccount] = useState<Account | null>(null);
  const [offers, setOffers] = useState<Internship[]>([]);
  const [classes, setClasses] = useState<AcademicClass[]>([]);
  const [subjects, setSubjects] = useState<Subject[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [cvs, setCvs] = useState<Record<number, File | null>>({});
  const [applications, setApplications] = useState<Record<number, Application[]>>({});
  const [busyId, setBusyId] = useState<number | null>(null);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [loading, setLoading] = useState(true);
  const manager = account?.role === 'admin' || account?.role === 'staff';
  const student = account?.role === 'student';

  const loadOffers = async () => {
    setLoading(true);
    try { const data = await json<{ internships: Internship[] }>(await fetch('/api/internships', { cache: 'no-store' })); setOffers(data.internships); }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to load stage offers.'); }
    finally { setLoading(false); }
  };

  useEffect(() => {
    let active = true;
    void (async () => {
      try {
        const current = await getCurrentAccount();
        if (!active || !current) return;
        setAccount(current);
        if (current.role === 'admin' || current.role === 'staff') {
          const data = await json<{ classes: AcademicClass[] }>(await fetch('/api/academic/catalogue?academicYear=2026-2027'));
          if (active) { setClasses(data.classes); setForm((old) => ({ ...old, className: data.classes[0]?.name ?? '' })); }
        }
        if (active) await loadOffers();
      } catch (cause) { if (active) { setError(cause instanceof Error ? cause.message : 'Unable to load stage offers.'); setLoading(false); } }
    })();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!form.className || !manager) { setSubjects([]); return; }
    void fetch(`/api/academic/subjects?className=${encodeURIComponent(form.className)}&academicYear=2026-2027`)
      .then((response) => json<{ subjects: Subject[] }>(response))
      .then((data) => { setSubjects(data.subjects); setForm((old) => ({ ...old, subjectId: data.subjects.some((item) => String(item.id) === old.subjectId) ? old.subjectId : String(data.subjects[0]?.id ?? '') })); })
      .catch((cause) => setError(cause instanceof Error ? cause.message : 'Unable to load subjects.'));
  }, [form.className, manager]);

  const saveOffer = async (event: React.FormEvent) => {
    event.preventDefault(); setError(''); setNotice('');
    try {
      await json(await fetch('/api/internships', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(form) }));
      setForm((old) => ({ ...emptyForm, className: old.className, subjectId: old.subjectId })); setNotice('Stage offer published.'); await loadOffers();
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to publish offer.'); }
  };

  const apply = async (offer: Internship) => {
    const file = cvs[offer.id];
    if (!file) { setError('Choose your CV as a PDF before applying.'); return; }
    setBusyId(offer.id); setError(''); setNotice('');
    const data = new FormData(); data.set('cv', file);
    try { await json(await fetch(`/api/internships/${offer.id}/apply`, { method: 'POST', body: data })); setNotice('Your CV was sent successfully.'); setCvs((old) => ({ ...old, [offer.id]: null })); }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to send your CV.'); }
    finally { setBusyId(null); }
  };

  const removeOffer = async (id: number) => {
    if (!window.confirm('Delete this stage offer?')) return;
    try { await json(await fetch(`/api/internships?id=${id}`, { method: 'DELETE' })); await loadOffers(); }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to delete this offer.'); }
  };

  const showApplications = async (offer: Internship) => {
    if (applications[offer.id]) { setApplications((old) => { const next = { ...old }; delete next[offer.id]; return next; }); return; }
    try { const data = await json<{ applications: Application[] }>(await fetch(`/api/internships/${offer.id}/applications`)); setApplications((old) => ({ ...old, [offer.id]: data.applications })); }
    catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to view applications.'); }
  };

  return <div className="space-y-6 p-6 md:p-8">
    <div><p className="mb-2 flex items-center gap-2 text-sm font-semibold text-primary"><BriefcaseBusiness className="h-4 w-4" />{t('Stage opportunities').toLocaleUpperCase()}</p><h1 className="text-3xl font-bold">{t('Stage')}</h1><p className="mt-2 text-muted-foreground">{t('Offers are assigned to a class and subject. Submit a CV PDF or contact the INT stage office.')}</p></div>
    {error && <p role="alert" className="rounded-xl border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{error}</p>}
    {notice && <p role="status" className="rounded-xl border border-emerald-500/30 bg-emerald-500/10 p-3 text-sm text-emerald-700 dark:text-emerald-300">{notice}</p>}
    {manager && <Card className="rounded-2xl border-border bg-card p-5 shadow-sm md:p-6">
      <h2 className="mb-4 flex items-center gap-2 text-lg font-semibold"><Plus className="h-5 w-5 text-primary" /> Add a stage offer</h2>
      <form onSubmit={saveOffer} className="grid gap-4 md:grid-cols-2">
        <Input placeholder="Offer title" value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} maxLength={255} required />
        <Input placeholder="Company or organization" value={form.company} onChange={(event) => setForm({ ...form, company: event.target.value })} maxLength={255} />
        <select className="h-11 rounded-xl border border-border bg-background px-3 text-foreground" value={form.className} onChange={(event) => setForm({ ...form, className: event.target.value, subjectId: '' })} required><option value="">Choose class</option>{classes.map((item) => <option key={item.id} value={item.name}>{item.name}</option>)}</select>
        <select className="h-11 rounded-xl border border-border bg-background px-3 text-foreground" value={form.subjectId} onChange={(event) => setForm({ ...form, subjectId: event.target.value })} required><option value="">Choose subject</option>{subjects.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select>
        <Textarea className="md:col-span-2 min-h-28" placeholder="Description, requirements, and application instructions" value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} maxLength={10000} required />
        <Input type="email" placeholder="Contact email" value={form.contactEmail} onChange={(event) => setForm({ ...form, contactEmail: event.target.value })} />
        <Input type="date" aria-label="Deadline" value={form.deadline} onChange={(event) => setForm({ ...form, deadline: event.target.value })} />
        <div className="md:col-span-2 flex justify-end"><Button className="gap-2 rounded-xl" type="submit" disabled={!subjects.length}><Plus className="h-4 w-4" /> Publish offer</Button></div>
      </form>
    </Card>}

    {loading ? <div className="flex justify-center py-16 text-muted-foreground"><LoaderCircle className="mr-2 h-5 w-5 animate-spin" /> Loading offers…</div>
      : offers.length === 0 ? <Card className="rounded-2xl border-dashed p-10 text-center"><BriefcaseBusiness className="mx-auto mb-3 h-8 w-8 text-muted-foreground" /><p className="font-semibold">No stage offers for this class yet</p><p className="mt-1 text-sm text-muted-foreground">New opportunities will appear here.</p></Card>
      : <div className="grid gap-4">{offers.map((offer) => <Card key={offer.id} className="rounded-2xl border-border bg-card p-5 shadow-sm md:p-6">
        <div className="flex flex-wrap items-start justify-between gap-4"><div className="min-w-0 flex-1"><div className="mb-2 flex flex-wrap items-center gap-2"><h2 className="text-xl font-semibold">{offer.title}</h2><span className="rounded-full bg-primary/10 px-3 py-1 text-xs font-semibold text-primary">{offer.subjectName}</span></div><p className="text-sm text-muted-foreground">{offer.company || 'INT opportunity'} · {offer.className}{offer.deadline ? ` · Deadline ${offer.deadline}` : ''}</p></div>{manager && <Button variant="ghost" size="icon" aria-label="Delete offer" onClick={() => void removeOffer(offer.id)}><Trash2 className="h-4 w-4 text-destructive" /></Button>}</div>
        <p className="mt-4 whitespace-pre-wrap leading-relaxed text-foreground/90">{offer.description}</p>
        <div className="mt-5 flex flex-wrap items-center gap-3 border-t border-border pt-4">
          {student && <><Input type="file" accept="application/pdf,.pdf" aria-label="Upload CV PDF" className="max-w-sm" onChange={(event) => setCvs((old) => ({ ...old, [offer.id]: event.target.files?.[0] ?? null }))} /><Button onClick={() => void apply(offer)} disabled={busyId === offer.id} className="gap-2 rounded-xl">{busyId === offer.id ? <LoaderCircle className="h-4 w-4 animate-spin" /> : <Send className="h-4 w-4" />} Apply with CV</Button></>}
          <a className="inline-flex items-center gap-2 text-sm font-medium text-primary hover:underline" href={`mailto:${offer.contactEmail}?subject=${encodeURIComponent(offer.title)}`}><Mail className="h-4 w-4" /> Email {offer.contactEmail}</a>
          {manager && <Button variant="outline" className="gap-2 rounded-xl" onClick={() => void showApplications(offer)}><FileText className="h-4 w-4" /> {applications[offer.id] ? 'Hide applications' : 'Applications'}</Button>}
        </div>
        {applications[offer.id] && <div className="mt-4 space-y-2 border-t border-border pt-4">{applications[offer.id].length === 0 ? <p className="text-sm text-muted-foreground">No applications yet.</p> : applications[offer.id].map((item) => <div key={item.id} className="flex flex-wrap items-center justify-between gap-3 rounded-xl bg-muted/50 p-3"><div><p className="font-medium">{item.studentName}</p><p className="text-sm text-muted-foreground">{item.studentEmail} · {item.cvName}</p></div><div className="flex items-center gap-4"><a href={`mailto:${encodeURIComponent(item.studentEmail)}?subject=${encodeURIComponent(`Your application for ${offer.title}`)}`} className="inline-flex items-center gap-2 text-sm font-semibold text-primary hover:underline"><Mail className="h-4 w-4" /> Contact student</a><a href={`/api/internships/applications/${item.id}/cv`} className="inline-flex items-center gap-2 text-sm font-semibold text-primary hover:underline"><Download className="h-4 w-4" /> Download CV</a></div></div>)}</div>}
      </Card>)}</div>}
    <p className="text-center text-sm text-muted-foreground">Need help? Contact <a className="font-medium text-primary hover:underline" href="mailto:intyathrebstage@gmail.com">intyathrebstage@gmail.com</a></p>
  </div>;
}
