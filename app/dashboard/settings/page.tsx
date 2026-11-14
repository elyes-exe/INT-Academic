'use client';

import { useEffect, useRef, useState } from 'react';
import type { ChangeEvent } from 'react';
import Link from 'next/link';
import { Bell, Database, GraduationCap, Lock, Mail, Phone, UserCircle, Users } from 'lucide-react';
import { AccountAvatar } from '@/components/account-avatar';
import { Button } from '@/components/ui/button';
import { Card } from '@/components/ui/card';
import { Field, FieldGroup, FieldLabel } from '@/components/ui/field';
import { Input } from '@/components/ui/input';
import { Switch } from '@/components/ui/switch';
import { getCurrentAccount, updateAccountProfile } from '@/lib/local-auth';
import type { Account } from '@/lib/local-auth';
import { notifyAccountProfileUpdated } from '@/lib/account-events';
import { useLanguage } from '@/lib/language-context';
import { useRoleAccess } from '@/lib/use-role-access';

type Preferences = {
  notifications: boolean;
  emailAlerts: boolean;
  twoFactor: boolean;
};

type SystemSettings = Preferences & {
  instituteName: string;
  email: string;
  phone: string;
  address: string;
};

const defaultSystemSettings: SystemSettings = {
  instituteName: 'INT App',
  email: '',
  phone: '',
  address: '',
  notifications: true,
  emailAlerts: true,
  twoFactor: false,
};

export default function SettingsPage() {
  const { t } = useLanguage();
  const { role } = useRoleAccess();
  const [account, setAccount] = useState<Account | null>(null);
  const [profile, setProfile] = useState({ fullName: '', phone: '' });
  const [systemSettings, setSystemSettings] = useState<SystemSettings>(defaultSystemSettings);
  const [preferences, setPreferences] = useState<Preferences>(defaultSystemSettings);
  const [isSaving, setIsSaving] = useState(false);
  const [message, setMessage] = useState('');
  const [avatarFile, setAvatarFile] = useState<File | null>(null);
  const [avatarPreview, setAvatarPreview] = useState<string | null>(null);
  const [avatarMessage, setAvatarMessage] = useState('');
  const [isSavingAvatar, setIsSavingAvatar] = useState(false);
  const avatarPreviewUrl = useRef<string | null>(null);

  const loadSettings = async () => {
    const [currentAccount, preferencesResponse] = await Promise.all([
      getCurrentAccount(),
      fetch('/api/dashboard/settings'),
    ]);

    if (currentAccount) {
      setAccount(currentAccount);
      setProfile({
        fullName: currentAccount.fullName,
        phone: currentAccount.phone ?? '',
      });
    }

    if (preferencesResponse.ok) {
      const data = await preferencesResponse.json();

      if (data.settings) {
        setSystemSettings(data.settings);
        setPreferences({
          notifications: Boolean(data.settings.notifications),
          emailAlerts: Boolean(data.settings.emailAlerts),
          twoFactor: Boolean(data.settings.twoFactor),
        });
      }
    }
  };

  useEffect(() => {
    loadSettings();
  }, []);

  useEffect(() => {
    return () => {
      if (avatarPreviewUrl.current) URL.revokeObjectURL(avatarPreviewUrl.current);
    };
  }, []);

  const handleAvatarSelect = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;

    if (file.size > 2 * 1024 * 1024) {
      setAvatarMessage(t('Images must be no larger than 2 MB.'));
      return;
    }

    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      setAvatarMessage(t('Choose a JPG, PNG, or WEBP image.'));
      return;
    }

    if (avatarPreviewUrl.current) URL.revokeObjectURL(avatarPreviewUrl.current);
    avatarPreviewUrl.current = URL.createObjectURL(file);
    setAvatarFile(file);
    setAvatarPreview(avatarPreviewUrl.current);
    setAvatarMessage('');
  };

  const handleSaveAvatar = async () => {
    if (!avatarFile) return;

    setIsSavingAvatar(true);
    setAvatarMessage('');
    try {
      const formData = new FormData();
      formData.append('file', avatarFile);
      const response = await fetch('/api/auth/account/profile-picture', {
        method: 'POST',
        body: formData,
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Unable to save the profile picture.');

      if (avatarPreviewUrl.current) URL.revokeObjectURL(avatarPreviewUrl.current);
      avatarPreviewUrl.current = null;
      setAccount(data.account);
      setAvatarFile(null);
      setAvatarPreview(data.account.profilePicture ?? null);
      notifyAccountProfileUpdated(data.account);
      setAvatarMessage(t('Profile picture saved successfully.'));
    } catch (error) {
      setAvatarMessage(error instanceof Error ? error.message : t('Unable to save the profile picture.'));
    } finally {
      setIsSavingAvatar(false);
    }
  };

  const handleRemoveAvatar = async () => {
    setIsSavingAvatar(true);
    setAvatarMessage('');
    try {
      const response = await fetch('/api/auth/account/profile-picture', { method: 'DELETE' });
      const data = await response.json();
      if (!response.ok) throw new Error(data.message || 'Unable to remove the profile picture.');

      if (avatarPreviewUrl.current) URL.revokeObjectURL(avatarPreviewUrl.current);
      avatarPreviewUrl.current = null;
      setAccount(data.account);
      setAvatarFile(null);
      setAvatarPreview(null);
      notifyAccountProfileUpdated(data.account);
      setAvatarMessage(t('Profile picture removed.'));
    } catch (error) {
      setAvatarMessage(error instanceof Error ? error.message : t('Unable to remove the profile picture.'));
    } finally {
      setIsSavingAvatar(false);
    }
  };

  const handleSave = async () => {
    if (!account) {
      return;
    }

    setIsSaving(true);
    setMessage('');

    try {
      const updatedAccount = await updateAccountProfile(account.id, profile);

      await fetch('/api/dashboard/settings', {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          ...systemSettings,
          ...preferences,
        }),
      });

      setAccount(updatedAccount);
      notifyAccountProfileUpdated(updatedAccount);
      setProfile({
        fullName: updatedAccount.fullName,
        phone: updatedAccount.phone ?? '',
      });
      setMessage('Account information saved successfully.');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'Unable to save account information.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div className="p-page">
      <div>
        <h1 className="text-3xl font-bold text-foreground mb-2">{t('Settings')}</h1>
        <p className="text-muted-foreground">{t('Manage your account information and preferences')}</p>
      </div>

      <div className="mt-8 space-y-6">
        <Card className="overflow-hidden border border-border bg-card p-0 shadow-portal">
          <div className="h-1 w-full bg-primary" />
          <div className="flex w-full flex-col items-center px-5 py-8 text-center sm:px-8">
            <div className="rounded-full border-4 border-primary/25 p-1 shadow-portal">
              <AccountAvatar
                fullName={account?.fullName ?? profile.fullName}
                profilePicture={avatarPreview ?? account?.profilePicture}
                className="h-28 w-28 text-3xl sm:h-32 sm:w-32"
              />
            </div>
            <h2 className="mt-5 text-2xl font-bold tracking-tight text-foreground sm:text-3xl">
              {account?.fullName || profile.fullName || t('My Account')}
            </h2>
            <div className="mt-2 flex flex-wrap items-center justify-center gap-2 text-sm text-muted-foreground">
              {account?.email && (
                <span className="inline-flex items-center gap-2 rounded-full border border-border bg-secondary/60 px-3 py-1.5">
                  <Mail className="h-3.5 w-3.5 text-primary" />
                  {account.email}
                </span>
              )}
              {profile.phone && (
                <span className="inline-flex items-center gap-2 rounded-full border border-border bg-secondary/60 px-3 py-1.5">
                  <Phone className="h-3.5 w-3.5 text-primary" />
                  {profile.phone}
                </span>
              )}
            </div>
            <div className="mt-4 flex flex-wrap items-center justify-center gap-2">
              {account?.className && (
                <span className="inline-flex items-center gap-2 rounded-full bg-primary px-3 py-1.5 text-xs font-bold text-primary-foreground">
                  <GraduationCap className="h-3.5 w-3.5" />
                  {account.className}
                </span>
              )}
              {account?.role && (
                <span className="rounded-full border border-border px-3 py-1.5 text-xs font-bold uppercase tracking-wide text-muted-foreground">
                  {t(account.role)}
                </span>
              )}
            </div>
          </div>
        </Card>

        <Card id="profile" className="bg-card border border-border p-6 shadow-portal">
          <div className="flex items-center gap-3 mb-6">
            <UserCircle className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">{t('My Account')}</h2>
          </div>

          <div className="mb-6 flex flex-col gap-4 rounded-xl border border-border bg-secondary/50 p-4 sm:flex-row sm:items-center">
            <AccountAvatar
              fullName={account?.fullName ?? profile.fullName}
              profilePicture={avatarPreview ?? account?.profilePicture}
              className="h-20 w-20 text-xl"
            />
            <div className="min-w-0 flex-1">
              <p className="font-medium text-foreground">{t('Profile picture')}</p>
              <p className="mt-1 text-sm text-muted-foreground">{t('JPG, PNG, or WEBP · up to 2 MB')}</p>
              <div className="mt-3 flex flex-wrap gap-2">
                <input
                  id="profile-picture-input"
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleAvatarSelect}
                  className="sr-only"
                />
                <Button asChild variant="outline" className="border-border bg-card">
                  <label htmlFor="profile-picture-input" className="cursor-pointer">{t('Choose photo')}</label>
                </Button>
                <Button
                  type="button"
                  onClick={handleSaveAvatar}
                  disabled={!avatarFile || isSavingAvatar}
                  className="bg-primary text-primary-foreground hover:bg-primary/90"
                >
                  {t(isSavingAvatar ? 'Saving...' : 'Save photo')}
                </Button>
                <Button
                  type="button"
                  variant="ghost"
                  onClick={handleRemoveAvatar}
                  disabled={isSavingAvatar}
                  className="text-foreground"
                >
                  {t('Remove photo')}
                </Button>
              </div>
              {avatarMessage && <p role="status" className="mt-2 text-sm text-muted-foreground">{t(avatarMessage)}</p>}
            </div>
          </div>

          <div className="space-y-4">
            <FieldGroup>
              <Field>
                <FieldLabel>{t('Full Name')}</FieldLabel>
                <Input
                  value={profile.fullName}
                  onChange={(event) => setProfile({ ...profile, fullName: event.target.value })}
                  placeholder={t('Your full name')}
                />
              </Field>
            </FieldGroup>
            <FieldGroup>
              <Field>
                <FieldLabel>{t('Email Address')}</FieldLabel>
                <Input type="email" value={account?.email ?? ''} disabled className="bg-secondary" />
              </Field>
            </FieldGroup>
            <FieldGroup>
              <Field>
                <FieldLabel>{t('Phone Number')}</FieldLabel>
                <Input
                  value={profile.phone}
                  onChange={(event) => setProfile({ ...profile, phone: event.target.value })}
                  placeholder={t('Add your phone number')}
                />
              </Field>
            </FieldGroup>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <FieldGroup>
                <Field>
                  <FieldLabel>{t('Role')}</FieldLabel>
                  <Input value={t(account?.role ?? '')} disabled className="capitalize bg-secondary" />
                </Field>
              </FieldGroup>
              <FieldGroup>
                <Field>
                  <FieldLabel>{t('Account Status')}</FieldLabel>
                  <Input value={t(account?.status ?? '')} disabled className="capitalize bg-secondary" />
                </Field>
              </FieldGroup>
            </div>
          </div>
        </Card>

        <Card className="bg-card border border-border p-6">
          <div className="flex items-center gap-3 mb-6">
            <Bell className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">{t('Notifications')}</h2>
          </div>
          <div className="space-y-4">
            <div className="flex items-center justify-between">
              <div>
                <p className="font-medium text-foreground">{t('Push Notifications')}</p>
                <p className="text-sm text-muted-foreground">{t('Receive push notifications for important updates')}</p>
              </div>
              <Switch
                checked={preferences.notifications}
                onCheckedChange={(checked) => setPreferences({ ...preferences, notifications: checked })}
              />
            </div>
            <div className="flex items-center justify-between pt-4 border-t border-border">
              <div>
                <p className="font-medium text-foreground">{t('Email Alerts')}</p>
                <p className="text-sm text-muted-foreground">{t('Receive email notifications for events and changes')}</p>
              </div>
              <Switch
                checked={preferences.emailAlerts}
                onCheckedChange={(checked) => setPreferences({ ...preferences, emailAlerts: checked })}
              />
            </div>
          </div>
        </Card>

        <Card className="bg-card border border-border p-6">
          <div className="flex items-center gap-3 mb-6">
            <Lock className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">{t('Security')}</h2>
          </div>
          <div className="flex items-center justify-between">
            <div>
              <p className="font-medium text-foreground">{t('Two-Factor Authentication')}</p>
              <p className="text-sm text-muted-foreground">{t('Add an extra layer of security to your account')}</p>
            </div>
            <Switch
              checked={preferences.twoFactor}
              onCheckedChange={(checked) => setPreferences({ ...preferences, twoFactor: checked })}
            />
          </div>
        </Card>

        {role === 'admin' && <Card className="bg-card border border-border p-6">
          <div className="flex items-center gap-3 mb-6">
            <Users className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">{t('User Management')}</h2>
          </div>
          <div className="space-y-3">
            <Button asChild variant="outline" className="w-full text-foreground border-border hover:bg-secondary justify-start">
              <Link href="/dashboard/accounts">{t('Manage Account Verification')}</Link>
            </Button>
            <Button asChild variant="outline" className="w-full text-foreground border-border hover:bg-secondary justify-start">
              <Link href="/dashboard/accounts">{t('Set User Permissions')}</Link>
            </Button>
          </div>
        </Card>}

        <Card className="bg-card border border-border p-6">
          <div className="flex items-center gap-3 mb-6">
            <Database className="w-5 h-5 text-primary" />
            <h2 className="text-xl font-bold text-foreground">{t('Data Management')}</h2>
          </div>
          <p className="text-sm text-muted-foreground">{t('Application data is stored in XAMPP MySQL database `int_app`.')}</p>
        </Card>

        <div className="flex flex-col gap-3 pt-6 md:flex-row md:items-center md:justify-between">
          <p className={message.includes('successfully') ? 'text-sm text-green-700 dark:text-green-300' : 'text-sm text-destructive'}>
            {t(message)}
          </p>
          <div className="flex justify-end gap-3">
            <Button
              type="button"
              variant="outline"
              onClick={loadSettings}
              className="text-foreground border-border hover:bg-secondary"
            >
              {t('Cancel')}
            </Button>
            <Button
              onClick={handleSave}
              disabled={!account || isSaving}
              className="bg-primary hover:bg-primary/90 text-primary-foreground"
            >
              {t(isSaving ? 'Saving...' : 'Save Changes')}
            </Button>
          </div>
        </div>
      </div>
    </div>
  );
}
