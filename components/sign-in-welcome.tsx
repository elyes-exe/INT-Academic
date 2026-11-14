'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { AccountAvatar } from '@/components/account-avatar';
import type { Account } from '@/lib/auth-types';
import { useLanguage } from '@/lib/language-context';

export function SignInWelcome({ account }: { account: Account }) {
  const router = useRouter();
  const { t } = useLanguage();

  useEffect(() => {
    const timer = window.setTimeout(() => router.replace('/dashboard'), 3000);
    return () => window.clearTimeout(timer);
  }, [router]);

  return (
    <div
      role="status"
      aria-live="polite"
      className="welcome-screen fixed inset-0 z-[100] grid min-h-dvh place-items-center overflow-hidden bg-background/95 px-5 backdrop-blur-xl"
    >
      <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
        <div className="welcome-aura absolute left-1/2 top-1/2 h-[22rem] w-[22rem] -translate-x-1/2 -translate-y-1/2 rounded-full bg-primary/15 blur-3xl" />
        <div className="absolute left-[18%] top-[22%] h-32 w-32 rounded-full bg-primary/10 blur-3xl" />
        <div className="absolute bottom-[16%] right-[18%] h-40 w-40 rounded-full bg-primary/10 blur-3xl" />
      </div>

      <div className="relative flex w-full max-w-lg flex-col items-center text-center">
        <div className="relative mb-8 flex h-44 w-44 items-center justify-center sm:h-52 sm:w-52">
          <div className="welcome-orbit absolute inset-0 rounded-full border border-primary/35" />
          <div className="absolute inset-3 rounded-full border border-primary/20" />
          <div className="absolute inset-0 rounded-full bg-primary/10 blur-2xl" />
          <div className="welcome-avatar relative z-10 rounded-full border-4 border-primary bg-card p-1.5">
            <AccountAvatar
              fullName={account.fullName}
              profilePicture={account.profilePicture}
              className="h-32 w-32 text-4xl sm:h-40 sm:w-40"
            />
          </div>
          <span className="welcome-orbit-dot absolute right-4 top-7 h-3 w-3 rounded-full bg-primary shadow-[0_0_18px_var(--primary)]" />
        </div>

        <p className="text-xs font-bold uppercase tracking-[0.2em] text-primary">INT Academic</p>
        <h1 className="mt-3 text-3xl font-bold tracking-tight text-foreground sm:text-4xl">
          {t('Welcome')}, {account.fullName}
        </h1>
        <p className="mt-3 text-sm text-muted-foreground sm:text-base">
          {t('Your dashboard is getting ready')}
        </p>

        <div className="mt-9 h-1.5 w-44 overflow-hidden rounded-full bg-secondary">
          <span className="welcome-progress-fill block h-full rounded-full bg-primary" />
        </div>
      </div>
    </div>
  );
}
