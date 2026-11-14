import type { Account } from '@/lib/auth-types';

export const accountProfileUpdatedEvent = 'int-account-profile-updated';

export function notifyAccountProfileUpdated(account: Account) {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent<Account>(accountProfileUpdatedEvent, { detail: account }));
  }
}
