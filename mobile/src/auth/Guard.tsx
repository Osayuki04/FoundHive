// Lesson 15: wrap a screen in <NeedsSignIn> and people who aren't signed in are sent to sign in
// first, then brought back. Like the `if (!isset($_SESSION['user'])) header('Location: login.php')`
// at the top of a PHP page.

import { type ReactNode } from 'react';
import { Redirect, usePathname } from 'expo-router';
import { useSession } from './session';

export function NeedsSignIn({ children }: { children: ReactNode }) {
  const session = useSession();
  const here = usePathname();
  if (session?.kind !== 'claimant') {
    return <Redirect href={`/sign-in?next=${encodeURIComponent(here)}` as never} />;
  }
  return <>{children}</>;
}

export function NeedsStaff({ children }: { children: ReactNode }) {
  const session = useSession();
  if (session?.kind !== 'staff') {
    return <Redirect href="/staff/sign-in" />;
  }
  return <>{children}</>;
}
