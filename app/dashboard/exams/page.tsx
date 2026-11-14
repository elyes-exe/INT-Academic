'use client';

import { useEffect } from 'react';
import { useRouter } from 'next/navigation';

export default function ExamsPage() {
  const router = useRouter();
  useEffect(() => { router.replace('/dashboard/materials'); }, [router]);
  return <div className="p-8 text-muted-foreground">Opening subject materials…</div>;
}
