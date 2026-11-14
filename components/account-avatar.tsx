import Image from 'next/image';
import { cn } from '@/lib/utils';

type AccountAvatarProps = {
  fullName: string;
  profilePicture?: string | null;
  className?: string;
};

export function AccountAvatar({ fullName, profilePicture, className }: AccountAvatarProps) {
  const initials = fullName
    .trim()
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((name) => name.charAt(0))
    .join('')
    .toUpperCase() || 'U';

  return (
    <span
      role="img"
      aria-label={fullName ? `${fullName} avatar` : 'User avatar'}
      className={cn(
        'relative inline-flex shrink-0 items-center justify-center overflow-hidden rounded-full bg-primary font-semibold text-primary-foreground',
        className,
      )}
    >
      {profilePicture ? (
        <Image
          src={profilePicture}
          alt=""
          width={96}
          height={96}
          unoptimized
          className="h-full w-full object-cover"
        />
      ) : (
        <span aria-hidden="true">{initials}</span>
      )}
    </span>
  );
}
