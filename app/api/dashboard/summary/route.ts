import { NextResponse } from 'next/server';
import { getDashboardSummary } from '@/lib/dashboard-data';
import { getAccountById } from '@/lib/server-accounts';
import { getAuthSessionAccountId } from '@/lib/server-auth-session';
import { listResource } from '@/lib/dashboard-data';

export async function GET(request: Request) {
  const accountId = await getAuthSessionAccountId(request);
  const account = accountId ? await getAccountById(accountId) : null;

  if (!account || account.status !== 'verified') {
    return NextResponse.json({ message: 'A verified account is required.' }, { status: 401 });
  }

  const summary = await getDashboardSummary(account.role === 'admin' ? undefined : account.className ?? '');

  if (account.role === 'student') {
    const announcements = await listResource('announcements');
    const className = (account.className ?? '').trim().toLocaleLowerCase();
    const visible = (announcements ?? []).filter((item) => {
      const target = String(item.target ?? '').trim().toLocaleLowerCase();
      return !target || ['all', 'everyone', 'all students', 'students', 'student'].includes(target) || target === className;
    });
    summary.latestAnnouncements = visible.slice(0, 3);
    summary.counts.announcements = visible.length;
    summary.recentActivity = [];
  } else if (account.role !== 'admin') {
    summary.recentActivity = [];
    summary.latestAnnouncements = [];
  }

  if (account.role !== 'admin') {
    summary.counts.accounts = 0;
    summary.counts.pendingAccounts = 0;
  }

  return NextResponse.json(summary);
}
