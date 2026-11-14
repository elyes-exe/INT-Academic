'use client';

import { useState } from 'react';
import { useRouter } from 'next/navigation';
import Image from 'next/image';
import Link from 'next/link';
import { AlertCircle, ArrowLeft, CheckCircle2, MailCheck, UserPlus } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Card } from '@/components/ui/card';
import { GoogleSignInButton } from '@/components/google-sign-in-button';
import { FieldGroup, Field, FieldLabel } from '@/components/ui/field';
import { createStudentAccount, findAccountByEmail } from '@/lib/local-auth';
import { useLanguage } from '@/lib/language-context';

type SignupStep = 'details' | 'verify' | 'created';

export default function SignupPage() {
  const { t } = useLanguage();
  const router = useRouter();
  const [step, setStep] = useState<SignupStep>('details');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [code, setCode] = useState('');
  const [verificationId, setVerificationId] = useState('');
  const [devCode, setDevCode] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');

  const validateDetails = async () => {
    if (!fullName || !email || !password || !confirmPassword) {
      return 'Please fill in all fields.';
    }

    if (await findAccountByEmail(email)) {
      return 'An account with this email already exists.';
    }

    if (password.length < 6) {
      return 'Password must be at least 6 characters.';
    }

    if (password !== confirmPassword) {
      return 'Passwords do not match.';
    }

    return '';
  };

  const requestVerificationCode = async (event?: React.FormEvent) => {
    event?.preventDefault();
    setError('');

    const validationError = await validateDetails();

    if (validationError) {
      setError(validationError);
      return;
    }

    setIsLoading(true);

    try {
      const response = await fetch('/api/auth/send-code', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email,
          fullName,
          purpose: 'signup',
        }),
      });
      const data = await response.json();

      if (!response.ok) {
        setError(data.message || 'Unable to send verification code.');
        return;
      }

      setVerificationId(data.verificationId);
      setDevCode(data.devCode || '');
      setStep('verify');
    } catch {
      setError('Unable to send verification code.');
    } finally {
      setIsLoading(false);
    }
  };

  const verifyAndCreateAccount = async (event: React.FormEvent) => {
    event.preventDefault();
    setError('');

    if (!verificationId || !code) {
      setError('Enter the verification code sent to your email.');
      return;
    }

    setIsLoading(true);

    try {
      const response = await fetch('/api/auth/verify-code', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          verificationId,
          email,
          code,
          purpose: 'signup',
        }),
      });
      const data = await response.json();

      if (!response.ok) {
        setError(data.message || 'Invalid verification code.');
        return;
      }

      const result = await createStudentAccount({ fullName, email, password });

      if (!result.success) {
        setError(result.message);
        return;
      }

      setStep('created');

      setTimeout(() => {
        router.push('/auth/pending');
      }, 900);
    } catch {
      setError('Unable to verify code.');
    } finally {
      setIsLoading(false);
    }
  };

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
          <h1 className="mt-2 text-3xl font-bold tracking-tight text-white">{t('Create student account')}</h1>
          <p className="mt-2 text-sm text-white/70">{t('Verify your email, then wait for admin approval')}</p>
        </div>

          {step === 'details' && (
            <form onSubmit={requestVerificationCode} className="space-y-5">
              {error && (
                <div className="flex items-center gap-3 rounded-xl border border-red-300/30 bg-red-950/40 p-3 text-red-100">
                  <AlertCircle className="h-4 w-4 shrink-0 text-red-300" />
                  <span className="text-sm">{t(error)}</span>
                </div>
              )}

              <FieldGroup>
                <Field>
                  <FieldLabel className="text-sm font-medium text-white/90">{t('Full Name')}</FieldLabel>
                  <Input
                    placeholder={t('Enter your full name')}
                    value={fullName}
                    onChange={(event) => setFullName(event.target.value)}
                    className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                    required
                  />
                </Field>
              </FieldGroup>

              <FieldGroup>
                <Field>
                  <FieldLabel className="text-sm font-medium text-white/90">{t('Email Address')}</FieldLabel>
                  <Input
                    type="email"
                    placeholder="student@int.edu"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                    required
                  />
                </Field>
              </FieldGroup>

              <FieldGroup>
                <Field>
                  <FieldLabel className="text-sm font-medium text-white/90">{t('Password')}</FieldLabel>
                  <Input
                    type="password"
                    placeholder={t('Create a password')}
                    value={password}
                    onChange={(event) => setPassword(event.target.value)}
                    className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                    required
                  />
                </Field>
              </FieldGroup>

              <FieldGroup>
                <Field>
                  <FieldLabel className="text-sm font-medium text-white/90">{t('Confirm Password')}</FieldLabel>
                  <Input
                    type="password"
                    placeholder={t('Confirm your password')}
                    value={confirmPassword}
                    onChange={(event) => setConfirmPassword(event.target.value)}
                    className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                    required
                  />
                </Field>
              </FieldGroup>

              <Button
                type="submit"
                className="h-11 w-full rounded-xl bg-primary font-semibold text-primary-foreground transition-all hover:bg-primary/90"
                disabled={isLoading}
              >
                <MailCheck className="w-4 h-4 mr-2" />
                {t(isLoading ? 'Sending code...' : 'Send Verification Code')}
              </Button>
            </form>
          )}

          {step === 'verify' && (
            <form onSubmit={verifyAndCreateAccount} className="space-y-5">
              {error && (
                <div className="flex items-center gap-3 rounded-xl border border-red-300/30 bg-red-950/40 p-3 text-red-100">
                  <AlertCircle className="h-4 w-4 shrink-0 text-red-300" />
                  <span className="text-sm">{t(error)}</span>
                </div>
              )}

              <div className="flex items-start gap-3 rounded-xl border border-white/15 bg-white/5 p-3">
                <MailCheck className="mt-0.5 h-5 w-5 text-primary" />
                <div>
                  <p className="text-sm font-semibold text-white">{t('Check your email')}</p>
                  <p className="text-sm text-white/70">{t('We sent a 6-digit code to')} {email}.</p>
                </div>
              </div>

              {devCode && (
                <div className="rounded-xl border border-white/15 bg-white/5 p-3">
                  <p className="mb-1 text-xs font-semibold text-white/75">{t('Development Code')}</p>
                  <p className="font-mono text-sm text-white">{devCode}</p>
                </div>
              )}

              <FieldGroup>
                <Field>
                  <FieldLabel className="text-sm font-medium text-white/90">{t('Verification Code')}</FieldLabel>
                  <Input
                    inputMode="numeric"
                    maxLength={6}
                    placeholder={t('Enter 6-digit code')}
                    value={code}
                    onChange={(event) => setCode(event.target.value)}
                    className="h-11 rounded-xl border-white/20 bg-white/10 text-white shadow-none placeholder:text-white/45 focus-visible:bg-white/15"
                    required
                  />
                </Field>
              </FieldGroup>

              <Button
                type="submit"
                className="h-11 w-full rounded-xl bg-primary font-semibold text-primary-foreground transition-all hover:bg-primary/90"
                disabled={isLoading}
              >
                <UserPlus className="w-4 h-4 mr-2" />
                {t(isLoading ? 'Verifying...' : 'Verify and Create Account')}
              </Button>

              <Button
                type="button"
                variant="ghost"
                className="w-full text-white/70 hover:text-white"
                onClick={() => requestVerificationCode()}
                disabled={isLoading}
              >
                {t('Send another code')}
              </Button>
            </form>
          )}

          {step === 'created' && (
            <div className="space-y-5">
              <div className="flex items-center gap-3 rounded-xl border border-green-300/20 bg-green-950/30 p-3 text-green-100">
                <CheckCircle2 className="h-4 w-4 shrink-0 text-green-300" />
                <span className="text-sm">{t('Email verified. Your account is waiting for admin approval.')}</span>
              </div>
              <Button asChild className="h-11 w-full rounded-xl bg-primary text-primary-foreground hover:bg-primary/90">
                <Link href="/auth/pending">{t('View Status')}</Link>
              </Button>
            </div>
          )}

          {step === 'details' && (
            <div className="mt-5">
              <GoogleSignInButton label="Sign up with Google" appearance="glass" />
            </div>
          )}

          <div className="mt-6 border-t border-white/15 pt-5">
            <Button asChild variant="ghost" className="w-full text-white/70 hover:text-white">
              <Link href="/auth/login">
                <ArrowLeft className="w-4 h-4 mr-2" />
                {t('Back to login')}
              </Link>
            </Button>
          </div>
      </Card>
    </main>
  );
}
