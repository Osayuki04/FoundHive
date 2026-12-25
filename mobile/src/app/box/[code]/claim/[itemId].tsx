// "This is mine". The claimant answers two questions that fit the item (lib/claimQuestions.ts) and
// can add anything else; staff compare that with the private notebook before deciding. After
// sending, a confirmation says what happens next.

import { useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import Animated, { ReduceMotion, ZoomIn } from 'react-native-reanimated';
import { api, ApiError } from '@/api/client';
import type { MyClaim, PublicItem } from '@/api/types';
import { NeedsSignIn } from '@/auth/Guard';
import { Icon } from '@/components/Icon';
import { ItemPhoto } from '@/components/ItemCard';
import { Button, ErrorText, Eyebrow, FadeIn, Field, Screen } from '@/components/ui';
import { CLAIM_QUESTIONS, claimDescription } from '@/lib/claimQuestions';
import { formatDate } from '@/lib/format';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function ClaimScreen() {
  return (
    <NeedsSignIn>
      <ClaimForm />
    </NeedsSignIn>
  );
}

function ClaimForm() {
  const s = useStyles();
  const { code, itemId } = useLocalSearchParams<{ code: string; itemId: string }>();
  const [item, setItem] = useState<PublicItem | null>(null);
  const [fullName, setFullName] = useState('');
  const [phone, setPhone] = useState('');
  const [description, setDescription] = useState('');
  const [answers, setAnswers] = useState(['', '']);
  const [whereLost, setWhereLost] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [sent, setSent] = useState<MyClaim | null>(null);

  // Only for the summary at the top; the form works without it.
  useEffect(() => {
    api<PublicItem>(`/api/v1/public/boxes/${code}/items/${itemId}`, { auth: false }).then(setItem, () => setItem(null));
  }, [code, itemId]);

  async function submit() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      setSent(
        await api<MyClaim>(`/api/v1/public/boxes/${code}/items/${itemId}/claims`, {
          method: 'POST',
          body: {
            fullName: fullName.trim(),
            phone: phone.trim() || null,
            description: claimDescription(item?.category, answers, description),
            whereLost: whereLost.trim() || null,
          },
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

  if (sent) {
    return <Sent claim={sent} />;
  }

  return (
    <Screen
      footer={
        <Button
          label="Send claim"
          kind="primary"
          icon="check"
          onPress={submit}
          busy={busy}
          disabled={!fullName.trim() || !claimDescription(item?.category, answers, description)}
        />
      }
    >
      {item ? (
        <FadeIn style={s.summary}>
          <ItemPhoto item={item} size={22} style={s.thumb} />
          <View style={s.flex}>
            <Text style={s.summaryName} numberOfLines={1}>
              {item.name}
            </Text>
            <Text style={s.summaryMeta}>Found {formatDate(item.dateFound)}</Text>
          </View>
        </FadeIn>
      ) : null}

      <View style={s.group}>
        <Eyebrow>Prove it’s yours</Eyebrow>
        {item
          ? CLAIM_QUESTIONS[item.category].map((q, i) => (
              <Field
                key={q.ask}
                label={q.ask}
                value={answers[i]}
                onChangeText={(text) => setAnswers((before) => before.map((a, j) => (j === i ? text : a)))}
                placeholder={q.placeholder}
              />
            ))
          : null}
        <Field
          label={item ? 'Anything else?' : 'Describe it'}
          hint="Only the owner would know."
          optional={Boolean(item)}
          value={description}
          onChangeText={setDescription}
          multiline
          placeholder={item ? 'Anything only you would know' : 'Black leather, a train ticket inside, scuff on one corner…'}
          error={fieldErrors.description}
        />
        <Field label="Where?" optional value={whereLost} onChangeText={setWhereLost} placeholder="Second floor reading room" error={fieldErrors.whereLost} />
      </View>

      <View style={s.group}>
        <Eyebrow>About you</Eyebrow>
        <Field
          label="Full name"
          hint="As on your photo ID."
          value={fullName}
          onChangeText={setFullName}
          autoComplete="name"
          textContentType="name"
          error={fieldErrors.fullName}
        />
        <Field label="Phone" optional value={phone} onChangeText={setPhone} keyboardType="phone-pad" autoComplete="tel" error={fieldErrors.phone} />
      </View>
      <ErrorText message={error} />
    </Screen>
  );
}

/** The confirmation: what was sent, and the three things that happen next. */
function Sent({ claim }: { claim: MyClaim }) {
  const s = useStyles();
  const c = useColours();
  return (
    <Screen
      footer={
        <>
          <Button label="My claims" icon="ticket" onPress={() => router.dismissTo('/me')} />
          <Button label="Back to box" kind="plain" onPress={() => router.back()} />
        </>
      }
    >
      <View style={s.sentHead}>
        <Animated.View entering={ZoomIn.springify().damping(14).reduceMotion(ReduceMotion.System)} style={s.check}>
          <Icon name="check" size={40} color={brand.onPink} />
        </Animated.View>
        <FadeIn index={1} style={s.sentWords}>
          <Text style={s.sentTitle} accessibilityRole="header">
            Claim sent
          </Text>
          <Text style={s.sentBody}>{claim.itemName}</Text>
        </FadeIn>
      </View>
      <FadeIn index={2} style={s.next}>
        <NextStep icon="claims" title="Desk checks it" />
        <NextStep icon="bell" title="We tell you" />
        <NextStep icon="ticket" title="You collect it" color={c.highlight} />
      </FadeIn>
    </Screen>
  );
}

function NextStep({ icon, title, color }: { icon: 'claims' | 'bell' | 'ticket'; title: string; color?: string }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.step}>
      <View style={[s.stepIcon, { backgroundColor: color ?? c.accentSoft }]}>
        <Icon name={icon} size={18} color={color ? brand.onPink : c.selected} />
      </View>
      <View style={s.flex}>
        <Text style={s.stepTitle}>{title}</Text>
      </View>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  summary: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.md, backgroundColor: c.field },
  thumb: { width: 56, height: 56, borderRadius: radius.sm },
  summaryName: { ...type.headline, color: c.text },
  summaryMeta: { ...type.footnote, color: c.textSecondary },
  group: { gap: space.lg },
  sentHead: { alignItems: 'center', gap: space.lg, paddingTop: space.xxl },
  check: { width: 88, height: 88, borderRadius: 44, backgroundColor: brand.pink, alignItems: 'center', justifyContent: 'center' },
  sentWords: { alignItems: 'center', gap: space.sm },
  sentTitle: { ...type.largeTitle, color: c.text, textAlign: 'center' },
  sentBody: { ...type.body, color: c.textSecondary, textAlign: 'center' },
  next: { gap: space.md, marginTop: space.lg, padding: space.lg, borderRadius: radius.tile, borderWidth: 1, borderColor: c.border },
  step: { flexDirection: 'row', gap: space.md, alignItems: 'center' },
  stepIcon: { width: 40, height: 40, borderRadius: 20, alignItems: 'center', justifyContent: 'center' },
  stepTitle: { ...type.headline, color: c.text },
}));
