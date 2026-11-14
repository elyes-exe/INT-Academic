'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import {
  LayoutDashboard,
  Users,
  UserCheck,
  Calendar,
  FileText,
  Megaphone,
  Settings,
  UserCog,
  BookOpen,
  BookMarked,
  BriefcaseBusiness,
} from 'lucide-react';
import type { LucideIcon } from 'lucide-react';
import { cn } from '@/lib/utils';
import { Account, getCurrentAccount } from '@/lib/local-auth';
import { useLanguage } from '@/lib/language-context';
import { AccountAvatar } from '@/components/account-avatar';
import { accountProfileUpdatedEvent } from '@/lib/account-events';

type NavItem = {
  label: string;
  href: string;
  icon: LucideIcon;
  adminOnly?: boolean;
  managerOnly?: boolean;
};

const navItems: NavItem[] = [
  { label: 'Dashboard', href: '/dashboard', icon: LayoutDashboard },
  { label: 'Students', href: '/dashboard/students', icon: Users },
  { label: 'Staff', href: '/dashboard/staff', icon: UserCheck, managerOnly: true },
  { label: 'Timetable', href: '/dashboard/timetable', icon: Calendar },
  { label: 'Materials', href: '/dashboard/materials', icon: BookMarked },
  { label: 'Stage', href: '/dashboard/internships', icon: BriefcaseBusiness },
  { label: 'Announcements', href: '/dashboard/announcements', icon: Megaphone },
  { label: 'Accounts', href: '/dashboard/accounts', icon: UserCog, adminOnly: true },
  { label: 'Subjects', href: '/dashboard/subjects', icon: BookOpen, adminOnly: true },
  { label: 'Settings', href: '/dashboard/settings', icon: Settings },
];

export function Sidebar({
  isMobileOpen = false,
  onMobileClose,
}: {
  isMobileOpen?: boolean;
  onMobileClose?: () => void;
}) {
  const pathname = usePathname();
  const { t } = useLanguage();
  const [account, setAccount] = useState<Account | null>(null);

  useEffect(() => {
    let isMounted = true;

    async function loadAccount() {
      const currentAccount = await getCurrentAccount();
      if (isMounted) setAccount(currentAccount);
    }

    const handleAccountUpdate = (event: Event) => {
      const updatedAccount = (event as CustomEvent<Account>).detail;
      if (updatedAccount) setAccount(updatedAccount);
    };

    window.addEventListener(accountProfileUpdatedEvent, handleAccountUpdate);
    loadAccount();

    return () => {
      isMounted = false;
      window.removeEventListener(accountProfileUpdatedEvent, handleAccountUpdate);
    };
  }, []);

  const visibleNavItems = navItems.filter((item) => {
    if (item.adminOnly && account?.role !== 'admin') return false;
    if (item.managerOnly && account?.role !== 'admin' && account?.role !== 'staff') return false;
    return true;
  });

  return (
    <div className={cn(
      'lg:relative lg:z-30',
      isMobileOpen ? 'fixed inset-0 z-40 lg:static' : 'hidden lg:block',
    )}>
      {isMobileOpen && (
        <button
          type="button"
          aria-label={t('Close navigation menu')}
          className="absolute inset-0 bg-black/50 lg:hidden"
          onClick={onMobileClose}
        />
      )}
      <nav
        aria-label={t('Main navigation')}
        className="absolute left-0 right-0 top-[72px] z-10 max-h-[calc(100dvh-72px)] overflow-y-auto border-b border-border bg-sidebar px-4 py-4 shadow-floating lg:relative lg:top-auto lg:z-auto lg:max-h-none lg:overflow-x-auto lg:overflow-y-hidden lg:border-b lg:bg-card lg:px-5 lg:py-0 lg:shadow-none"
      >
        <ul className="mx-auto flex w-full max-w-[1600px] flex-col gap-1 lg:flex-row lg:items-center lg:justify-center lg:gap-1">
          {visibleNavItems.map((item) => {
            const Icon = item.icon;
            const isActive = pathname === item.href ||
              (item.href !== '/dashboard' && pathname.startsWith(item.href + '/'));

            return (
              <li key={item.href} className="shrink-0">
                <Link
                  href={item.href}
                  onClick={onMobileClose}
                  aria-current={isActive ? 'page' : undefined}
                  className={cn(
                    'relative flex items-center gap-3 rounded-xl px-4 py-3 text-sm font-semibold transition-colors lg:h-[54px] lg:gap-2.5 lg:rounded-none lg:px-3 lg:py-0',
                    isActive
                      ? 'bg-primary/10 text-primary lg:bg-transparent lg:after:absolute lg:after:inset-x-3 lg:after:bottom-0 lg:after:h-[3px] lg:after:rounded-full lg:after:bg-primary'
                      : 'text-sidebar-foreground/75 hover:bg-sidebar-accent hover:text-foreground lg:hover:bg-transparent lg:hover:text-primary',
                  )}
                >
                  <Icon className="h-4 w-4 shrink-0" aria-hidden="true" />
                  <span>{t(item.label)}</span>
                </Link>
              </li>
            );
          })}
        </ul>

        <div className="mt-4 flex items-center gap-3 rounded-xl border border-sidebar-border bg-sidebar-accent/70 p-3 lg:hidden">
          <AccountAvatar
            fullName={account?.fullName ?? ''}
            profilePicture={account?.profilePicture}
            className="h-10 w-10 text-xs"
          />
          <div className="min-w-0">
            <p className="truncate text-sm font-semibold text-foreground">{account?.fullName ?? t('User')}</p>
            <p className="truncate text-xs text-muted-foreground">{account?.email ?? ''}</p>
          </div>
        </div>
      </nav>
    </div>
  );
}
