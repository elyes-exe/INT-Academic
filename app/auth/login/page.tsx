'use client';

import { useState } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card } from '@/components/ui/card';
import { GoogleSignInButton } from '@/components/google-sign-in-button';
import { FieldGroup, Field, FieldLabel } from '@/components/ui/field';
import { AlertCircle, ArrowRight, UserPlus } from 'lucide-react';
import { signIn } from '@/lib/local-auth';
import type { Account } from '@/lib/local-auth';
import { useLanguage } from '@/lib/language-context';
import { SignInWelcome } from '@/components/sign-in-welcome';

export default function LoginPage() {
  const { t } = useLanguage();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');
  const [welcomeAccount, setWelcomeAccount] = useState<Account | null>(null);

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setIsLoading(true);

    if (!email || !password) {
      setError('Please fill in all fields');
      setIsLoading(false);
      return;
    }

    setTimeout(async () => {
      const result = await signIn(email, password);

      if (result.success) {
        setWelcomeAccount(result.account);
      } else {
        setError(result.message);
      }

      setIsLoading(false);
    }, 600);
  };

  if (welcomeAccount) {
    return <SignInWelcome account={welcomeAccount} />;
  }

  return (
    <main className="auth-campus-background relative isolate flex min-h-dvh w-full items-center justify-center overflow-hidden px-4 py-24 sm:px-6 sm:py-20">
      <Link href="/auth/login" className="absolute left-5 top-5 z-10 flex items-center gap-3 sm:left-8 sm:top-7" aria-label="INT App">
        <span className="flex h-11 w-11 items-center justify-center rounded-xl border border-white/30 bg-white/95 p-1 shadow-lg shadow-black/20 sm:h-12 sm:w-12">
          <Image src="/logo.png" alt="" width={42} height={42} priority className="h-full w-full object-contain" />
        </span>
        <span>
          <span className="block text-lg font-bold leading-tight tracking-wide text-white">INT App</span>
          <span className="hidden text-xs font-medium text-white/70 sm:block">{t('Academic Management System')}</span>
        </span>
      </Link>

      <Card className="w-full max-w-md gap-0 rounded-2xl border border-white/25 bg-slate-900/60 p-6 text-white shadow-2xl shadow-black/30 backdrop-blur-2xl sm:p-8">
        <div className="mb-7 text-center">
          <p className="text-xs font-semibold uppercase tracking-[0.2em] text-white/65">INT Academic</p>
          <h1 className="mt-2 text-3xl font-bold tracking-tight text-white">{t('Sign in')}</h1>
          <p className="mt-2 text-sm text-white/70">{t('Access your academic portal')}</p>
        </div>

        <form onSubmit={handleLogin} className="space-y-5">
          {error && (
            <div className="flex items-center gap-3 rounded-xl border border-red-300/30 bg-red-950/40 p-3 text-red-100">
              <AlertCircle className="h-4 w-4 shrink-0 text-red-300" />
              <span className="text-sm">{t(error)}</span>
            </div>
          )}

          <FieldGroup className="gap-4">
            <Field>
              <FieldLabel className="text-sm font-medium text-white/90">{t('Email Address')}</FieldLabel>
              <Input
                type="email"
                placeholder="your.email@institution.edu"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                required
              />
            </Field>
            <Field>
              <FieldLabel className="text-sm font-medium text-white/90">{t('Password')}</FieldLabel>
              <Input
                type="password"
                placeholder={t('Enter your password')}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                required
              />
            </Field>
          </FieldGroup>

          <div className="flex justify-end">
            <Link href="/auth/forgot-password" className="text-sm text-white/75 transition-colors hover:text-white">
              {t('Forgot password?')}
            </Link>
          </div>

          <Button
            type="submit"
            className="h-11 w-full rounded-xl bg-primary font-semibold text-primary-foreground shadow-lg shadow-primary/25 transition hover:-translate-y-0.5 hover:bg-primary/90"
            disabled={isLoading}
          >
            {t(isLoading ? 'Logging in...' : 'Login')}
            {!isLoading && <ArrowRight className="h-4 w-4" aria-hidden="true" />}
          </Button>
        </form>

        <div className="mt-5">
          <GoogleSignInButton appearance="glass" />
        </div>

        <div className="mt-6 border-t border-white/15 pt-5">
          <Button asChild variant="outline" className="h-11 w-full rounded-xl border-white/20 bg-white/5 text-white hover:bg-white/10 hover:text-white">
            <Link href="/auth/signup">
              <UserPlus className="mr-2 h-4 w-4" />
              {t('Create Student Account')}
            </Link>
          </Button>
        </div>
      </Card>
    </main>
  );
}
