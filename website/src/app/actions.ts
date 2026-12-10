'use server';

import { INSTITUTION_KINDS } from '@/lib/sample';

export type WaitlistField = 'name' | 'email' | 'institutionName' | 'institutionKind';

export interface WaitlistState {
  status: 'idle' | 'joined' | 'error';
  message?: string;
  fieldErrors?: Partial<Record<WaitlistField, string>>;
  values?: Partial<Record<WaitlistField, string>>;
  joinedAs?: { name: string; email: string };
}

const API = process.env.FOUNDHIVE_API_URL ?? 'http://localhost:8080';
const EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const KINDS = new Set<string>(INSTITUTION_KINDS.map((k) => k.value));

/** The waitlist form. Checks the obvious things here, then hands the sign-up to the FoundHive API. */
export async function joinWaitlist(_before: WaitlistState, form: FormData): Promise<WaitlistState> {
  const values = {
    name: String(form.get('name') ?? '').trim(),
    email: String(form.get('email') ?? '').trim(),
    institutionName: String(form.get('institutionName') ?? '').trim(),
    institutionKind: String(form.get('institutionKind') ?? ''),
  };

  // A field people can't see. Only bots fill it in; tell them it worked and save nothing.
  if (String(form.get('website') ?? '') !== '') {
    return { status: 'joined', joinedAs: { name: values.name, email: values.email } };
  }

  const fieldErrors: WaitlistState['fieldErrors'] = {};
  if (!values.name) fieldErrors.name = 'Tell us your name.';
  else if (values.name.length > 100) fieldErrors.name = 'Use 100 characters or fewer.';
  if (!values.email) fieldErrors.email = 'Enter your work email.';
  else if (!EMAIL.test(values.email) || values.email.length > 254) fieldErrors.email = 'That doesn’t look like an email address.';
  if (!values.institutionName) fieldErrors.institutionName = 'Tell us where you work.';
  else if (values.institutionName.length > 150) fieldErrors.institutionName = 'Use 150 characters or fewer.';
  if (!KINDS.has(values.institutionKind)) fieldErrors.institutionKind = 'Choose what sort of place it is.';
  if (Object.keys(fieldErrors).length > 0) {
    return { status: 'error', fieldErrors, values };
  }

  try {
    const response = await fetch(`${API}/api/v1/public/waitlist`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(values),
      cache: 'no-store',
      signal: AbortSignal.timeout(8000),
    });
    if (response.ok) {
      return { status: 'joined', joinedAs: { name: values.name, email: values.email } };
    }
    if (response.status === 400) {
      const problem = (await response.json().catch(() => null)) as { errors?: Record<string, string> } | null;
      return {
        status: 'error',
        values,
        fieldErrors: (problem?.errors ?? {}) as WaitlistState['fieldErrors'],
        message: problem?.errors ? undefined : 'Something in the form isn’t right. Check it and try again.',
      };
    }
    if (response.status === 429) {
      return { status: 'error', values, message: 'Lots of people are joining right now. Wait a minute and try again.' };
    }
    return { status: 'error', values, message: 'We couldn’t add you just now. Try again in a minute.' };
  } catch {
    return { status: 'error', values, message: 'We couldn’t reach FoundHive just now. Try again in a minute.' };
  }
}
