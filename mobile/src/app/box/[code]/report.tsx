// Lesson 16: "I lost something here". If it's handed in later, the server's matching (lesson 11)
// emails them, and (lesson 18) sends a notification to this phone.

import { useState } from 'react';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type LostReport } from '@/api/types';
import { NeedsSignIn } from '@/auth/Guard';
import { Button, Caption, Choices, EmptyState, ErrorText, Field, Screen, Title } from '@/components/ui';
import { nice, today } from '@/lib/format';

export default function ReportScreen() {
  return (
    <NeedsSignIn>
      <ReportForm />
    </NeedsSignIn>
  );
}

function ReportForm() {
  const { code } = useLocalSearchParams<{ code: string }>();
  const [category, setCategory] = useState<Category | null>(null);
  const [description, setDescription] = useState('');
  const [dateLost, setDateLost] = useState(today());
  const [whereLost, setWhereLost] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [saved, setSaved] = useState<LostReport | null>(null);

  async function submit() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      setSaved(
        await api<LostReport>(`/api/v1/public/boxes/${code}/lost-reports`, {
          method: 'POST',
          body: { category, description: description.trim(), dateLost, whereLost: whereLost.trim() || null },
        }),
      );
    } catch (e) {
      if (e instanceof ApiError) {
        setError(e.message);
        setFieldErrors(e.fieldErrors);
      }
    } finally {
      setBusy(false);
    }
  }

  if (saved) {
    return (
      <Screen grouped>
        <EmptyState
          icon="bell"
          title="We'll keep an eye out"
          message={
            saved.possibleMatches.length > 0
              ? `${saved.possibleMatches.length} item(s) already in the box might be yours. Have a look.`
              : "If something like it is handed in, we'll email you and send a notification."
          }
        />
        <Button label="Look in the box" onPress={() => router.back()} />
        <Button label="See my reports" kind="plain" onPress={() => router.navigate('/me')} />
      </Screen>
    );
  }

  return (
    <Screen grouped>
      <Title>What did you lose?</Title>
      <Choices options={CATEGORIES} value={category} onChange={setCategory} label={nice} />
      {fieldErrors.category ? <Caption>{fieldErrors.category}</Caption> : null}
      <Field
        label="Describe it"
        value={description}
        onChangeText={setDescription}
        multiline
        error={fieldErrors.description}
      />
      <Field label="When?" hint="Year-month-day, like 2026-12-01" value={dateLost} onChangeText={setDateLost} error={fieldErrors.dateLost} />
      <Field label="Where? (optional)" value={whereLost} onChangeText={setWhereLost} error={fieldErrors.whereLost} />
      <ErrorText message={error} />
      <Button label="Send report" icon="bell" onPress={submit} busy={busy} />
    </Screen>
  );
}
