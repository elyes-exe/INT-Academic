'use client';

import { useCallback, useEffect, useRef, useState } from 'react';
import Image from 'next/image';
import { FileText, ImagePlus, LoaderCircle, MessageCircle, Paperclip, Send, Trash2, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Input } from '@/components/ui/input';
import { getCurrentAccount, type Account } from '@/lib/local-auth';

type Message = { id: number; className: string; senderId: string; senderName: string; senderRole: string; message: string; attachmentUrl: string | null; attachmentName: string | null; attachmentType: 'image' | 'pdf' | null; createdAt: string };
type AcademicClass = { id: number; name: string };
async function json<T>(response: Response): Promise<T> { const body = await response.json(); if (!response.ok) throw new Error(body.message || 'Request failed.'); return body as T; }

export default function GroupChatPage() {
  const [account, setAccount] = useState<Account | null>(null);
  const [className, setClassName] = useState('');
  const [classes, setClasses] = useState<AcademicClass[]>([]);
  const [messages, setMessages] = useState<Message[]>([]);
  const [draft, setDraft] = useState('');
  const [attachment, setAttachment] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [unsendingId, setUnsendingId] = useState<number | null>(null);
  const [error, setError] = useState('');
  const bottomRef = useRef<HTMLDivElement>(null);
  const imagePickerRef = useRef<HTMLInputElement>(null);
  const pdfPickerRef = useRef<HTMLInputElement>(null);
  const manager = account?.role === 'admin' || account?.role === 'staff';

  const loadMessages = useCallback(async (name: string, quiet = false) => {
    if (!name) { setMessages([]); setLoading(false); return; }
    if (!quiet) setLoading(true);
    try {
      const data = await json<{ messages: Message[] }>(await fetch(`/api/chat?className=${encodeURIComponent(name)}`, { cache: 'no-store' }));
      setMessages(data.messages); setError('');
    } catch (cause) { if (!quiet) setError(cause instanceof Error ? cause.message : 'Unable to load the group chat.'); }
    finally { if (!quiet) setLoading(false); }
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
          const data = await json<{ classes: AcademicClass[] }>(await fetch('/api/academic/catalogue?academicYear=2026-2027'));
          if (active) { setClasses(data.classes); if (!current.className && data.classes[0]) setClassName(data.classes[0].name); }
        }
      } catch (cause) { if (active) setError(cause instanceof Error ? cause.message : 'Unable to load classes.'); }
    })();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    void loadMessages(className);
    if (!className) return;
    const timer = window.setInterval(() => void loadMessages(className, true), 6000);
    return () => window.clearInterval(timer);
  }, [className, loadMessages]);

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: 'smooth' }); }, [messages.length]);

  const submit = async (event: React.FormEvent) => {
    event.preventDefault();
    const message = draft.trim();
    if ((!message && !attachment) || sending) return;
    setSending(true); setError('');
    try {
      let response: Response;
      if (attachment) {
        const form = new FormData();
        form.set('message', message);
        form.set('className', className);
        form.set('attachment', attachment);
        response = await fetch('/api/chat', { method: 'POST', body: form });
      } else {
        response = await fetch('/api/chat', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ message, className }) });
      }
      await json(response);
      setDraft(''); setAttachment(null); await loadMessages(className, true);
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to send your message.'); }
    finally { setSending(false); }
  };

  const unsendMessage = async (item: Message) => {
    if (!window.confirm('Unsend this message for everyone?')) return;
    setUnsendingId(item.id); setError('');
    try {
      await json(await fetch(`/api/chat?messageId=${encodeURIComponent(item.id)}`, { method: 'DELETE' }));
      setMessages((current) => current.filter((message) => message.id !== item.id));
    } catch (cause) { setError(cause instanceof Error ? cause.message : 'Unable to unsend the message.'); }
    finally { setUnsendingId(null); }
  };

  const chooseAttachment = (file: File | undefined, type: 'image' | 'pdf') => {
    if (!file) return;
    const accepted = type === 'image' ? ['image/jpeg', 'image/png', 'image/webp'].includes(file.type) : file.type === 'application/pdf' || file.name.toLowerCase().endsWith('.pdf');
    if (!accepted) { setError(type === 'image' ? 'Choose a JPG, PNG, or WEBP image.' : 'Choose a PDF document.'); return; }
    if (file.size > 4 * 1024 * 1024) { setError('Attachments must be smaller than 4 MB.'); return; }
    setError(''); setAttachment(file);
  };

  return <div className="space-y-6 p-6 md:p-8">
    <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div><p className="mb-2 flex items-center gap-2 text-sm font-semibold text-primary"><MessageCircle className="h-4 w-4" /> YOUR CLASS</p><h1 className="text-3xl font-bold">Group chat</h1><p className="mt-2 text-muted-foreground">Share questions and updates with your class.</p></div>
      {manager && <select aria-label="Choose class" className="h-11 rounded-xl border border-border bg-card px-3 text-foreground" value={className} onChange={(event) => setClassName(event.target.value)}><option value="">Choose class</option>{classes.map((item) => <option key={item.id} value={item.name}>{item.name}</option>)}</select>}
    </div>
    {error && <p role="alert" className="rounded-xl border border-destructive/30 bg-destructive/10 p-3 text-sm text-destructive">{error}</p>}
    <Card className="flex h-[min(68vh,760px)] min-h-[400px] flex-col overflow-hidden rounded-2xl border-border bg-card shadow-sm">
      <div className="flex items-center justify-between border-b border-border px-5 py-4"><div><h2 className="font-semibold">{className || 'Class conversation'}</h2><p className="text-xs text-muted-foreground">Messages refresh automatically.</p></div><span className="rounded-full bg-primary/10 px-3 py-1 text-xs font-medium text-primary">Class chat</span></div>
      <div className="flex-1 space-y-4 overflow-y-auto p-4 md:p-6">
        {loading ? <div className="flex h-full items-center justify-center text-muted-foreground"><LoaderCircle className="mr-2 h-5 w-5 animate-spin" /> Loading conversation…</div>
          : messages.length === 0 ? <div className="flex h-full flex-col items-center justify-center text-center text-muted-foreground"><MessageCircle className="mb-3 h-9 w-9" /><p className="font-medium">No messages yet</p><p className="text-sm">Start the conversation with your class.</p></div>
          : messages.map((item) => {
            const mine = item.senderId === account?.id;
            return (
              <div key={item.id} className={`flex ${mine ? 'justify-end' : 'justify-start'}`}>
                <div className={`max-w-[88%] rounded-2xl px-4 py-3 shadow-sm sm:max-w-[72%] ${mine ? 'rounded-br-md bg-primary text-primary-foreground' : 'rounded-bl-md bg-muted'}`}>
                  <div className="mb-1 flex items-center gap-2 text-xs opacity-75">
                    <span className="font-semibold">{mine ? 'You' : item.senderName}</span>
                    <span>{new Date(item.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
                    {mine && (
                      <Button
                        type="button"
                        variant="ghost"
                        size="sm"
                        className="h-7 gap-1 px-2 text-current hover:bg-background/15 hover:text-current"
                        aria-label="Unsend message"
                        title="Unsend message"
                        disabled={unsendingId === item.id}
                        onClick={() => void unsendMessage(item)}
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        <span>Unsend</span>
                      </Button>
                    )}
                  </div>
                  {item.attachmentType === 'image' && item.attachmentUrl && <a href={item.attachmentUrl} target="_blank" rel="noreferrer" className="mb-2 block overflow-hidden rounded-xl"><Image src={item.attachmentUrl} alt={item.attachmentName || 'Shared image'} width={480} height={360} unoptimized className="max-h-72 w-auto max-w-full object-cover" /></a>}
                  {item.attachmentType === 'pdf' && item.attachmentUrl && <a href={item.attachmentUrl} target="_blank" rel="noreferrer" className="mb-2 flex items-center gap-2 rounded-xl bg-background/15 p-3 text-sm font-medium underline"><FileText className="h-5 w-5 shrink-0" />{item.attachmentName || 'Open PDF'}</a>}
                  {item.message && <p className="whitespace-pre-wrap break-words text-sm">{item.message}</p>}
                </div>
              </div>
            );
          })}
        <div ref={bottomRef} />
      </div>
      <form onSubmit={submit} className="border-t border-border p-3 md:p-4">
        <input ref={imagePickerRef} hidden type="file" accept="image/jpeg,image/png,image/webp" onChange={(event) => { chooseAttachment(event.target.files?.[0], 'image'); event.target.value = ''; }} />
        <input ref={pdfPickerRef} hidden type="file" accept="application/pdf,.pdf" onChange={(event) => { chooseAttachment(event.target.files?.[0], 'pdf'); event.target.value = ''; }} />
        {attachment && <div className="mb-2 flex items-center gap-2 rounded-xl bg-muted px-3 py-2 text-sm"><FileText className="h-4 w-4 text-primary" /><span className="min-w-0 flex-1 truncate">{attachment.name}</span><Button type="button" variant="ghost" size="icon" aria-label="Remove attachment" onClick={() => setAttachment(null)}><X className="h-4 w-4" /></Button></div>}
        <div className="flex items-end gap-2"><Button type="button" variant="outline" size="icon" aria-label="Add photo" title="Add photo" disabled={!className || sending} onClick={() => imagePickerRef.current?.click()}><ImagePlus className="h-4 w-4" /></Button><Button type="button" variant="outline" size="icon" aria-label="Attach PDF" title="Attach PDF" disabled={!className || sending} onClick={() => pdfPickerRef.current?.click()}><Paperclip className="h-4 w-4" /></Button><Input value={draft} onChange={(event) => setDraft(event.target.value)} placeholder="Write a message…" maxLength={2000} disabled={!className || sending} aria-label="Message" /><Button type="submit" disabled={(!draft.trim() && !attachment) || sending || !className} className="gap-2 rounded-xl"><Send className="h-4 w-4" /><span className="hidden sm:inline">Send</span></Button></div>
      </form>
    </Card>
  </div>;
}
