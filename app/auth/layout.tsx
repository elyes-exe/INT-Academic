'use client';

import { ThemeToggle } from '@/components/theme-toggle';
import { LanguageToggle } from '@/components/language-toggle';

export default function AuthLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className="relative min-h-dvh w-full overflow-x-hidden bg-background">
      <div className="fixed right-4 top-4 z-40 flex items-center gap-1 rounded-xl border border-white/15 bg-slate-950/45 px-2 py-1 text-white shadow-lg backdrop-blur-xl [&_button]:!text-white [&_button]:hover:!bg-white/10">
        <LanguageToggle />
        <ThemeToggle />
      </div>
      <div className="relative min-h-dvh w-full">
        {children}
      </div>
    </div>
  );
}
