'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';
import { useRouter } from 'next/navigation';
import Image from 'next/image';
import { Bell, Search, LogOut, Megaphone, Menu, Settings, UserCircle, GraduationCap, X } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu';
import { ThemeToggle } from '@/components/theme-toggle';
import { LanguageToggle } from '@/components/language-toggle';
import { getCurrentAccount, signOut } from '@/lib/local-auth';
import type { Account } from '@/lib/local-auth';
import { AccountAvatar } from '@/components/account-avatar';
import { accountProfileUpdatedEvent } from '@/lib/account-events';
import { useLanguage } from '@/lib/language-context';
import { fetchResource } from '@/lib/dashboard-client';

type NotificationAnnouncement = {
  id: number;
  title: string;
  content: string;
  target: string;
  date: string;
};

function announcementsForAccount(items: NotificationAnnouncement[], account: Account | null) {
  if (account?.role !== 'student') return items.slice(0, 10);
  const className = account.className?.trim().toLocaleLowerCase() ?? '';
  return items.filter((item) => {
    const target = item.target.trim().toLocaleLowerCase();
    return !target || ['all', 'everyone', 'all students', 'students', 'student'].includes(target) || target === className;
  }).slice(0, 10);
}

export function Header({
  onMenuClick,
  isMobileNavOpen,
}: {
  onMenuClick: () => void;
  isMobileNavOpen: boolean;
}) {
  const router = useRouter();
  const { t } = useLanguage();
  const [isNotificationsOpen, setIsNotificationsOpen] = useState(false);
  const [notifications, setNotifications] = useState<NotificationAnnouncement[]>([]);
  const [readNotificationIds, setReadNotificationIds] = useState<number[]>([]);
  const [accountId, setAccountId] = useState('');
  const [account, setAccount] = useState<Account | null>(null);
  const [hasLoadedNotifications, setHasLoadedNotifications] = useState(false);
  const [isLoadingNotifications, setIsLoadingNotifications] = useState(false);
  const [notificationError, setNotificationError] = useState('');

  useEffect(() => {
    let isMounted = true;
    Promise.all([
      getCurrentAccount(),
      fetchResource<NotificationAnnouncement>('announcements'),
    ]).then(([account, items]) => {
      if (!isMounted) return;
      const nextAccountId = account?.id ?? '';
      setAccount(account);
      setAccountId(nextAccountId);
      setNotifications(announcementsForAccount(items, account));
      setHasLoadedNotifications(true);
      try {
        const savedReadIds = nextAccountId
          ? window.localStorage.getItem(`intReadAnnouncements:${nextAccountId}`)
          : null;
        const parsedReadIds: unknown = savedReadIds ? JSON.parse(savedReadIds) : [];
        setReadNotificationIds(Array.isArray(parsedReadIds)
          ? parsedReadIds.filter((id): id is number => typeof id === 'number')
          : []);
      } catch {
        setReadNotificationIds([]);
      }
    }).catch((error) => {
      if (isMounted) {
        setNotificationError(error instanceof Error ? error.message : t('Unable to load notifications.'));
      }
    });

    const handleAccountUpdate = (event: Event) => {
      const updatedAccount = (event as CustomEvent<Account>).detail;
      if (updatedAccount) {
        setAccount(updatedAccount);
        setAccountId(updatedAccount.id);
      }
    };
    window.addEventListener(accountProfileUpdatedEvent, handleAccountUpdate);

    return () => {
      isMounted = false;
      window.removeEventListener(accountProfileUpdatedEvent, handleAccountUpdate);
    };
  }, [t]);

  useEffect(() => {
    if (!isNotificationsOpen) return;
    let isMounted = true;
    setIsLoadingNotifications(true);
    setNotificationError('');

    fetchResource<NotificationAnnouncement>('announcements')
      .then((items) => {
        if (!isMounted) return;
        const visibleItems = announcementsForAccount(items, account);
        setNotifications(visibleItems);
        setHasLoadedNotifications(true);
        const nextReadIds = visibleItems.map((item) => item.id);
        setReadNotificationIds(nextReadIds);
        if (accountId) {
          try {
            window.localStorage.setItem(`intReadAnnouncements:${accountId}`, JSON.stringify(nextReadIds));
          } catch {
            // The panel remains usable when browser storage is disabled.
          }
        }
      })
      .catch((error) => {
        if (isMounted) setNotificationError(error instanceof Error ? error.message : t('Unable to load notifications.'));
      })
      .finally(() => {
        if (isMounted) setIsLoadingNotifications(false);
      });

    return () => { isMounted = false; };
  }, [isNotificationsOpen, accountId, account, t]);

  const handleLogout = async () => {
    await signOut();
    router.replace('/auth/login');
  };

  return (
    <header className="relative z-50 flex h-[72px] shrink-0 items-center justify-between gap-3 border-b border-border bg-card/95 px-3 shadow-sm backdrop-blur-xl sm:px-6">
      <div className="flex min-w-0 flex-1 items-center gap-3 sm:gap-6">
        <Button
          type="button"
          variant="ghost"
          size="icon"
          aria-label={t(isMobileNavOpen ? 'Close navigation menu' : 'Open navigation menu')}
          aria-expanded={isMobileNavOpen}
          title={t(isMobileNavOpen ? 'Close navigation menu' : 'Open navigation menu')}
          className="shrink-0 rounded-xl lg:hidden"
          onClick={onMenuClick}
        >
          {isMobileNavOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </Button>

        <Link href="/dashboard" className="flex shrink-0 items-center gap-2.5" aria-label={t('INT Academic home')}>
          <Image src="/logo.png" alt="" width={38} height={38} priority className="rounded-lg" />
          <span className="hidden sm:block">
            <span className="block text-sm font-bold leading-tight tracking-wide text-foreground">INT</span>
            <span className="block text-[10px] font-semibold uppercase tracking-[0.14em] text-muted-foreground">Academic</span>
          </span>
        </Link>

        {/* Search Bar */}
        <div className="hidden min-w-0 max-w-md flex-1 sm:block">
          <div className="relative">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted-foreground" />
            <Input
              type="search"
              placeholder={t('Search...')}
              className="h-10 rounded-xl border-border bg-secondary/70 pl-10 text-foreground placeholder:text-muted-foreground focus:border-primary focus:ring-primary"
            />
          </div>
        </div>
      </div>

      <div className="hidden min-w-0 max-w-64 flex-1 items-center justify-center xl:flex">
        <div className="flex items-center gap-2 rounded-xl border border-border bg-secondary/50 px-3 py-2 text-xs font-semibold text-muted-foreground">
          <GraduationCap className="h-4 w-4 shrink-0 text-primary" />
          <span className="truncate">{account?.className || t(account?.role ?? 'Academic portal')}</span>
        </div>
      </div>

      {/* Right Actions */}
      <div className="ml-auto flex shrink-0 items-center gap-0.5 sm:gap-2">
        <div className="hidden items-center gap-1 md:flex">
          <LanguageToggle />
          <ThemeToggle />
        </div>
        <div className="md:hidden"><ThemeToggle /></div>

        {/* Notifications */}
        <Popover open={isNotificationsOpen} onOpenChange={setIsNotificationsOpen}>
          <PopoverTrigger asChild>
            <Button
              type="button"
              variant="ghost"
              size="icon"
              aria-label={t('Notifications')}
              aria-expanded={isNotificationsOpen}
              title={t('Notifications')}
              className="relative text-foreground hover:bg-primary/5 hover:text-primary"
            >
              <Bell className="w-5 h-5" />
              {(!hasLoadedNotifications || notifications.some((item) => !readNotificationIds.includes(item.id))) && (
                <span className="absolute top-1 right-1 h-2 w-2 rounded-full bg-primary" />
              )}
            </Button>
          </PopoverTrigger>
          <PopoverContent align="end" className="w-[min(24rem,calc(100vw-2rem))] p-0">
            <div className="flex items-center justify-between border-b border-border px-4 py-3">
              <h2 className="font-semibold">{t('Notifications')}</h2>
              <span className="text-xs text-muted-foreground">{notifications.length}</span>
            </div>
            <div className="max-h-96 overflow-y-auto">
              {isLoadingNotifications ? (
                <p className="px-4 py-8 text-center text-sm text-muted-foreground">{t('Loading notifications...')}</p>
              ) : notificationError ? (
                <p role="alert" className="px-4 py-8 text-center text-sm text-destructive">{notificationError}</p>
              ) : notifications.length === 0 ? (
                <p className="px-4 py-8 text-center text-sm text-muted-foreground">{t('No notifications yet')}</p>
              ) : notifications.map((item) => (
                <article key={item.id} className="border-b border-border px-4 py-3 last:border-0">
                  <div className="flex items-start gap-3">
                    <Megaphone className="mt-0.5 h-4 w-4 shrink-0 text-primary" />
                    <div className="min-w-0">
                      <h3 className="text-sm font-medium">{item.title}</h3>
                      <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">{item.content}</p>
                      <time className="mt-2 block text-xs text-muted-foreground">{item.date}</time>
                    </div>
                  </div>
                </article>
              ))}
            </div>
            <div className="border-t border-border p-3">
              <Button asChild variant="outline" className="w-full" onClick={() => setIsNotificationsOpen(false)}>
                <Link href="/dashboard/announcements">{t('View all announcements')}</Link>
              </Button>
            </div>
          </PopoverContent>
        </Popover>

        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <Button
              type="button"
              variant="ghost"
              size="icon"
              aria-label={t('Open account menu')}
              title={account?.fullName ?? t('Account')}
              className="h-10 w-10 rounded-full border border-border bg-secondary/60 p-0 shadow-none hover:bg-secondary"
            >
              <AccountAvatar
                fullName={account?.fullName ?? ''}
                profilePicture={account?.profilePicture}
                className="h-9 w-9 text-xs"
              />
            </Button>
          </DropdownMenuTrigger>
          <DropdownMenuContent align="end" className="w-56">
            <DropdownMenuLabel className="truncate">{account?.fullName ?? t('Account')}</DropdownMenuLabel>
            <DropdownMenuSeparator />
            <DropdownMenuItem asChild>
              <Link href="/dashboard/settings#profile">
                <UserCircle className="h-4 w-4" />
                {t('My profile')}
              </Link>
            </DropdownMenuItem>
            <DropdownMenuItem asChild>
              <Link href="/dashboard/settings">
                <Settings className="h-4 w-4" />
                {t('Settings')}
              </Link>
            </DropdownMenuItem>
            <DropdownMenuSeparator />
            <DropdownMenuItem onSelect={handleLogout}>
              <LogOut className="h-4 w-4" />
              {t('Log out')}
            </DropdownMenuItem>
          </DropdownMenuContent>
        </DropdownMenu>
      </div>
    </header>
  );
}
