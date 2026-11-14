'use client';

import { useEffect, useState } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import { Sidebar } from '@/components/sidebar';
import { Header } from '@/components/header';
import { getCurrentAccount } from '@/lib/local-auth';
import { useLanguage } from '@/lib/language-context';

export default function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const router = useRouter();
  const pathname = usePathname();
  const { t } = useLanguage();
  const [isReady, setIsReady] = useState(false);
  const [isMobileNavOpen, setIsMobileNavOpen] = useState(false);
  const currentSegment = pathname.split('/').filter(Boolean).at(-1) ?? 'dashboard';
  const routeLabels: Record<string, string> = {
    dashboard: 'Dashboard',
    students: 'Students',
    staff: 'Staff',
    timetable: 'Timetable',
    classrooms: 'Classrooms',
    exams: 'Materials',
    materials: 'Materials',
    chat: 'Group chat',
    internships: 'Stage',
    announcements: 'Announcements',
    accounts: 'Accounts',
    subjects: 'Subjects',
    settings: 'Settings',
  };

  useEffect(() => {
    let isMounted = true;
    setIsReady(false);

    async function checkAccess() {
      const account = await getCurrentAccount();

      if (!isMounted) {
        return;
      }

      if (!account) {
        router.replace('/auth/login');
        return;
      }

      if (account.status !== 'verified') {
        router.replace('/auth/pending');
        return;
      }

      if (account.role === 'student' && !account.className) {
        router.replace('/auth/pending');
        return;
      }

      const isManager = account.role === 'admin' || account.role === 'staff';
      if (!isManager && pathname.startsWith('/dashboard/staff')) {
        router.replace('/dashboard');
        return;
      }

      setIsReady(true);
    }

    checkAccess();

    return () => {
      isMounted = false;
    };
  }, [pathname, router]);

  if (!isReady) {
    return (
      <div className="flex h-screen items-center justify-center bg-background text-muted-foreground">
        {t('Checking account access...')}
      </div>
    );
  }

  return (
    <div className="flex h-dvh flex-col bg-background">
      <Header
        isMobileNavOpen={isMobileNavOpen}
        onMenuClick={() => setIsMobileNavOpen((isOpen) => !isOpen)}
      />
      <Sidebar isMobileOpen={isMobileNavOpen} onMobileClose={() => setIsMobileNavOpen(false)} />
      <main className="portal-main min-h-0 flex-1 overflow-auto bg-background">
        <div className="px-page pt-5">
          <div className="portal-breadcrumb">
            <span>INT Academic</span>
            <span aria-hidden="true">/</span>
            <span aria-current="page">{t(routeLabels[currentSegment] ?? currentSegment)}</span>
          </div>
        </div>
        <div className="portal-content">{children}</div>
      </main>
    </div>
  );
}
