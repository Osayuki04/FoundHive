// Lesson 16: "This is mine". The claimant describes the item in their own words; staff compare that
// with the private notebook (lesson 8) before deciding.

import { useState } from 'react';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { MyClaim } from '@/api/types';
import { NeedsSignIn } from '@/auth/Guard';
import { Body, Button, ErrorText, Field, Screen, Title } from '@/components/ui';

export default function ClaimScreen() {
  return (
    <NeedsSignIn>
      <ClaimForm />
    </NeedsSignIn>
  );
}

function ClaimForm() {
  const { code, itemId } = useLocalSearchParams<{ code: string; itemId: string }>();
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [description, setDescription] = useState('');
  const [whereLost, setWhereLost] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function submit() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      await api<MyClaim>(`/api/v1/public/boxes/${code}/items/${itemId}/claims`, {
        method: 'POST',
        body: {
          fullName: fullName.trim(),
          phone: phone.trim() || null,
          description: description.trim(),
          whereLost: whereLost.trim() || null,
        },
      });
      router.replace('/me');
    } catch (e) {
      if (e instanceof ApiError) {
        setError(e.message);
        setFieldErrors(e.fieldErrors);
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen>
      <Title>Tell us it's yours</Title>
      <Body muted>
        Describe something only the owner would know: what's inside, a scratch, a sticker. You'll show photo
        ID when you collect it, so use the name on your ID.
      </Body>
      <Field label="Full name (as on your ID)" value={fullName} onChangeText={setFullName} autoComplete="name" error={fieldErrors.fullName} />
      <Field label="Phone (optional)" value={phone} onChangeText={setPhone} keyboardType="phone-pad" error={fieldErrors.phone} />
      <Field
        label="Describe it"
        value={description}
        onChangeText={setDescription}
        multiline
        style={{ minHeight: 120, textAlignVertical: 'top', paddingTop: 12 }}
        error={fieldErrors.description}
      />
      <Field label="Where did you lose it? (optional)" value={whereLost} onChangeText={setWhereLost} error={fieldErrors.whereLost} />
      <ErrorText message={error} />
      <Button label="Send my claim" onPress={submit} busy={busy} />
    </Screen>
  );
}
