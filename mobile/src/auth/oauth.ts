// Signing in with Google or Microsoft.
//
// Supabase runs the sign-in page for us. We open it in a secure in-app browser, Google or Microsoft sends the
// person back to the app with a one-time code, and we swap that code for a Supabase token. Then we hand that
// token to the FoundHive server, which checks it with Supabase and gives us normal FoundHive tokens: the same
// ones a password or email-code login gives, so the rest of the app doesn't change. We don't keep the
// Supabase session.

import { createClient, type SupabaseClient } from '@supabase/supabase-js';
import Constants, { ExecutionEnvironment } from 'expo-constants';
import { getExpoGoProjectConfig, isRunningInExpoGo } from 'expo';
import * as Linking from 'expo-linking';
import * as WebBrowser from 'expo-web-browser';
import { api } from '@/api/client';
import type { TokenResponse } from '@/api/types';

const SUPABASE_URL = process.env.EXPO_PUBLIC_SUPABASE_URL;
const SUPABASE_KEY = process.env.EXPO_PUBLIC_SUPABASE_PUBLISHABLE_KEY;

/** False when mobile/.env.local has no Supabase settings: the buttons stay hidden. */
export const oauthAvailable = Boolean(SUPABASE_URL && SUPABASE_KEY);

export type Provider = 'google' | 'azure';

/** The person closed the sign-in page. Not an error worth showing. */
export class SignInCancelled extends Error {}

let client: SupabaseClient | null = null;

function supabase(): SupabaseClient {
  client ??= createClient(SUPABASE_URL!, SUPABASE_KEY!, {
    auth: { flowType: 'pkce', persistSession: false, autoRefreshToken: false, detectSessionInUrl: false },
  });
  return client;
}

const NAMES: Record<Provider, string> = { google: 'Google', azure: 'Microsoft' };

const APP_ADDRESS = 'foundhive://auth-callback';

/**
 * Where Google or Microsoft send the person back to.
 *
 * A real build answers foundhive://auth-callback. Expo Go can't: it only answers exp:// links pointing at the
 * development server. Expo's own "are we in Expo Go?" guess can be wrong (for example when expo-dev-client is
 * installed), so we also ask the phone whether anything can open foundhive:// links at all.
 */
export async function returnAddress(): Promise<string> {
  const devServer = getExpoGoProjectConfig()?.debuggerHost ?? Constants.expoConfig?.hostUri;
  const looksLikeExpoGo =
    isRunningInExpoGo() ||
    Constants.appOwnership === 'expo' ||
    Constants.executionEnvironment === ExecutionEnvironment.StoreClient;
  let appCanOpenItsOwnLinks = !looksLikeExpoGo;
  if (appCanOpenItsOwnLinks) {
    try {
      appCanOpenItsOwnLinks = await Linking.canOpenURL(APP_ADDRESS);
    } catch {
      appCanOpenItsOwnLinks = false;
    }
  }
  if (!appCanOpenItsOwnLinks && devServer) {
    return `exp://${devServer}/--/auth-callback`;
  }
  return APP_ADDRESS;
}

/** FoundHive's tokens, the email address Google or Microsoft confirmed, and the name and photo they shared. */
export type SignedIn = { tokens: TokenResponse; email: string; name: string | null; photo: string | null };

/** Google calls them full_name/avatar_url (and name/picture); Microsoft shares a name but no photo URL. */
function profileOf(metadata: Record<string, unknown> | undefined): { name: string | null; photo: string | null } {
  const text = (key: string) => (typeof metadata?.[key] === 'string' && metadata[key] ? (metadata[key] as string) : null);
  return { name: text('full_name') ?? text('name'), photo: text('avatar_url') ?? text('picture') };
}

export async function signInWith(provider: Provider, as: 'STAFF' | 'CLAIMANT'): Promise<SignedIn> {
  const redirectTo = await returnAddress();
  if (__DEV__) {
    console.log(`[sign-in] ${NAMES[provider]} will return to ${redirectTo}`);
  }
  const { data, error } = await supabase().auth.signInWithOAuth({
    provider,
    options: {
      redirectTo,
      skipBrowserRedirect: true,
      // Microsoft only shares the email address when asked for it.
      scopes: provider === 'azure' ? 'email' : undefined,
    },
  });
  if (error || !data.url) {
    throw new Error(`Couldn't open ${NAMES[provider]} sign-in. Try again.`);
  }

  const result = await WebBrowser.openAuthSessionAsync(data.url, redirectTo);
  if (result.type !== 'success') {
    throw new SignInCancelled();
  }

  const params = Linking.parse(result.url).queryParams ?? {};
  const code = typeof params.code === 'string' ? params.code : null;
  if (!code) {
    const reason = typeof params.error_description === 'string' ? params.error_description : null;
    throw new Error(reason ?? `${NAMES[provider]} didn't sign you in. Try again.`);
  }

  const { data: exchanged, error: exchangeError } = await supabase().auth.exchangeCodeForSession(code);
  if (exchangeError || !exchanged.session) {
    throw new Error(`Couldn't finish signing in with ${NAMES[provider]}. Try again.`);
  }

  try {
    const tokens = await api<TokenResponse>('/api/v1/auth/supabase', {
      method: 'POST',
      body: { accessToken: exchanged.session.access_token, as },
      auth: false,
    });
    return { tokens, email: exchanged.session.user.email ?? '', ...profileOf(exchanged.session.user.user_metadata) };
  } finally {
    // From here on the app uses FoundHive's tokens, so forget the Supabase session.
    await supabase().auth.signOut({ scope: 'local' });
  }
}
