// The Google and Microsoft buttons, for the sign-up, log-in and staff screens. Hidden when the app has
// no Supabase settings (mobile/.env.local).

import { useEffect, useState } from 'react';
import { ApiError } from '@/api/client';
import { oauthAvailable, returnAddress, signInWith, SignInCancelled, type Provider, type SignedIn } from '@/auth/oauth';
import { GoogleLogo, MicrosoftLogo } from '@/components/BrandLogos';
import { Button, ErrorText, OrDivider } from '@/components/ui';

type Props = {
  as: 'STAFF' | 'CLAIMANT';
  onSignedIn: (signedIn: SignedIn) => Promise<void>;
  /** "Sign up with" on the sign-up screen, "Continue with" elsewhere. */
  verb?: string;
  /** Where the "or" line goes: under the buttons when they come first, over them when they come last. */
  or?: 'above' | 'below';
};

export function OAuthButtons({ as, onSignedIn, verb = 'Continue with', or = 'above' }: Props) {
  const [busy, setBusy] = useState<Provider | null>(null);
  const [error, setError] = useState<string | null>(null);
  // Development only: logs where Google and Microsoft will send you back to, to make set-up problems easy to spot.
  useEffect(() => {
    if (__DEV__ && oauthAvailable) {
      returnAddress().then((address) => console.log(`[sign-in] returns to ${address}`), () => {});
    }
  }, []);

  if (!oauthAvailable) {
    return null;
  }

  async function go(provider: Provider) {
    setBusy(provider);
    setError(null);
    try {
      await onSignedIn(await signInWith(provider, as));
    } catch (e) {
      if (!(e instanceof SignInCancelled)) {
        setError(e instanceof ApiError || e instanceof Error ? e.message : 'Something went wrong.');
      }
    } finally {
      setBusy(null);
    }
  }

  return (
    <>
      {or === 'above' ? <OrDivider /> : null}
      <Button
        label={`${verb} Google`}
        kind="secondary"
        leading={<GoogleLogo />}
        onPress={() => go('google')}
        busy={busy === 'google'}
        disabled={busy !== null}
      />
      <Button
        label={`${verb} Microsoft`}
        kind="secondary"
        leading={<MicrosoftLogo />}
        onPress={() => go('azure')}
        busy={busy === 'azure'}
        disabled={busy !== null}
      />
      <ErrorText message={error} />
      {or === 'below' ? <OrDivider /> : null}
    </>
  );
}
