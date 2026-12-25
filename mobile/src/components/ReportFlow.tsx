// "I lost something here" or "I found something here", asked one question at a time (after
// Tripadvisor's trip builder): what it is as big tiles, then what it looks like, then when and where.
//
// Lost: if it's handed in later, the server's matching emails them and sends a notification to this
// phone. Items already in the box that might be it are shown straight away.
// Found: staff see the report and add the thing to the box.

import { useRef, useState } from 'react';
import { Pressable, ScrollView, Text, TextInput, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Animated, { FadeInRight, FadeOutLeft, LinearTransition, ReduceMotion, ZoomIn } from 'react-native-reanimated';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type LostReport } from '@/api/types';
import { NeedsSignIn } from '@/auth/Guard';
import { Icon } from '@/components/Icon';
import { ItemTile } from '@/components/ItemCard';
import { Button, ErrorText, FadeIn, PressableScale, Screen } from '@/components/ui';
import { nice, today } from '@/lib/format';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export type ReportMode = 'lost' | 'found';

/** The words that change between the two flows. */
const COPY = {
  lost: {
    what: 'What did you lose?',
    when: 'When did you lose it?',
    whereLabel: 'Where you lost it',
    wherePlaceholder: 'Changing rooms',
    dateLabel: 'Date you lost it',
  },
  found: {
    what: 'What did you find?',
    when: 'When did you find it?',
    whereLabel: 'Where you found it',
    wherePlaceholder: 'Table by the window',
    dateLabel: 'Date you found it',
  },
} as const;

export function ReportFlow({ mode }: { mode: ReportMode }) {
  return (
    <NeedsSignIn>
      <ReportForm mode={mode} />
    </NeedsSignIn>
  );
}

const STEPS = 3;

function dayBefore(date: string): string {
  const d = new Date(`${date}T12:00:00`);
  d.setDate(d.getDate() - 1);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

type When = 'today' | 'yesterday' | 'earlier';
const WHEN_LABEL: Record<When, string> = { today: 'Today', yesterday: 'Yesterday', earlier: 'Earlier' };

function ReportForm({ mode }: { mode: ReportMode }) {
  const copy = COPY[mode];
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const { code } = useLocalSearchParams<{ code: string }>();
  const [step, setStep] = useState(0);
  const [category, setCategory] = useState<Category | null>(null);
  const [description, setDescription] = useState('');
  const [when, setWhen] = useState<When>('today');
  const [earlier, setEarlier] = useState(dayBefore(dayBefore(today())));
  const [whereLost, setWhereLost] = useState('');
  const [handedIn, setHandedIn] = useState(true);
  const [thanked, setThanked] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [saved, setSaved] = useState<LostReport | null>(null);
  const advance = useRef<ReturnType<typeof setTimeout> | null>(null);
  const tile = (width - space.lg * 2 - space.md) / 2;

  const dateLost = when === 'today' ? today() : when === 'yesterday' ? dayBefore(today()) : earlier.trim();
  const canGoOn = step === 0 ? category !== null : step === 1 ? description.trim().length > 0 : dateLost.length > 0;

  function back() {
    if (step === 0) router.back();
    else setStep(step - 1);
  }

  function pick(cat: Category) {
    setCategory(cat);
    if (advance.current) clearTimeout(advance.current);
    advance.current = setTimeout(() => setStep(1), 260);
  }

  async function submit() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      if (mode === 'found') {
        await api(`/api/v1/public/boxes/${code}/found-reports`, {
          method: 'POST',
          body: { category, description: description.trim(), dateFound: dateLost, whereFound: whereLost.trim() || null, handedIn },
        });
        setThanked(true);
      } else {
        setSaved(
          await api<LostReport>(`/api/v1/public/boxes/${code}/lost-reports`, {
            method: 'POST',
            body: { category, description: description.trim(), dateLost, whereLost: whereLost.trim() || null },
          }),
        );
      }
    } catch (e) {
      if (e instanceof ApiError) {
        setError(e.message);
        setFieldErrors(e.fieldErrors);
        // Go back to the question the server didn't like.
        if (e.fieldErrors.category) setStep(0);
        else if (e.fieldErrors.description) setStep(1);
        // The two flows name the date and place differently; show either under the same inputs.
        const f = e.fieldErrors;
        if (f.dateFound || f.whereFound) setFieldErrors({ ...f, dateLost: f.dateFound ?? f.dateLost, whereLost: f.whereFound ?? f.whereLost });
      }
    } finally {
      setBusy(false);
    }
  }

  if (thanked) {
    return (
      <Screen topInset footer={<Button label="Back to box" onPress={() => router.back()} />}>
        <View style={s.doneHead}>
          <Animated.View entering={ZoomIn.springify().damping(14).reduceMotion(ReduceMotion.System)} style={s.doneIcon}>
            <Icon name="heart" size={36} color={brand.onCyan} />
          </Animated.View>
          <FadeIn index={1} style={s.doneWords}>
            <Text style={s.doneTitle} accessibilityRole="header">
              Thank you
            </Text>
            <Text style={s.doneBody}>{handedIn ? 'Staff will add it to the box.' : 'Please hand it to staff when you can.'}</Text>
          </FadeIn>
        </View>
      </Screen>
    );
  }

  if (saved) {
    const matches = saved.possibleMatches;
    const tileWidth = (width - space.lg * 2 - space.md) / 2;
    return (
      <Screen
        topInset
        footer={
          <>
            <Button label="Back to box" onPress={() => router.back()} />
            <Button label="My reports" kind="plain" onPress={() => router.navigate('/me')} />
          </>
        }
      >
        <View style={s.doneHead}>
          <Animated.View entering={ZoomIn.springify().damping(14).reduceMotion(ReduceMotion.System)} style={s.doneIcon}>
            <Icon name="bell" size={36} color={brand.onCyan} />
          </Animated.View>
          <FadeIn index={1} style={s.doneWords}>
            <Text style={s.doneTitle} accessibilityRole="header">
              We’ll watch for it
            </Text>
            <Text style={s.doneBody}>
              {matches.length > 0 ? `${matches.length} possible match${matches.length === 1 ? '' : 'es'} already here` : 'We’ll tell you if it turns up.'}
            </Text>
          </FadeIn>
        </View>
        {matches.length > 0 ? (
          <View style={s.grid}>
            {matches.map((item, i) => (
              <FadeIn key={item.id} index={i + 2} style={{ width: tileWidth }}>
                <ItemTile item={item} onPress={() => router.push(`/box/${code}/item/${item.id}`)} />
              </FadeIn>
            ))}
          </View>
        ) : null}
      </Screen>
    );
  }

  const last = step === STEPS - 1;

  return (
    <View style={s.screen}>
      <View style={[s.top, { paddingTop: insets.top + space.sm }]}>
        <Pressable accessibilityRole="button" accessibilityLabel={step === 0 ? 'Close' : 'Back'} hitSlop={10} onPress={back} style={s.round}>
          <Icon name={step === 0 ? 'close' : 'back'} size={18} color={c.text} />
        </Pressable>
        <View style={s.bar} accessibilityRole="progressbar" accessibilityValue={{ min: 1, max: STEPS, now: step + 1 }}>
          {Array.from({ length: STEPS }, (_, i) => (
            <View key={i} style={[s.barPart, i <= step && s.barPartOn]} />
          ))}
        </View>
        <Text style={s.count}>
          {step + 1}/{STEPS}
        </Text>
      </View>

      <ScrollView
        style={s.flex}
        contentContainerStyle={s.body}
        automaticallyAdjustKeyboardInsets
        keyboardShouldPersistTaps="handled"
        keyboardDismissMode="on-drag"
      >
        <Animated.View
          key={step}
          entering={FadeInRight.duration(260).reduceMotion(ReduceMotion.System)}
          exiting={FadeOutLeft.duration(160).reduceMotion(ReduceMotion.System)}
          layout={LinearTransition}
          style={s.stepWrap}
        >
          {step === 0 ? (
            <>
              <Text style={s.question} accessibilityRole="header">
                {copy.what}
              </Text>
              <Text style={s.sub}>Pick the closest one.</Text>
              <View style={s.tiles} accessibilityRole="radiogroup">
                {CATEGORIES.map((cat) => {
                  const on = cat === category;
                  return (
                    <PressableScale
                      key={cat}
                      accessibilityRole="button"
                      accessibilityState={{ selected: on }}
                      accessibilityLabel={nice(cat)}
                      onPress={() => pick(cat)}
                      scaleTo={0.95}
                      style={[s.tile, { width: tile }, on && s.tileOn]}
                    >
                      <View style={[s.tileIcon, on && s.tileIconOn]}>
                        <Icon name={cat} size={22} color={on ? c.primary : c.link} />
                      </View>
                      <Text style={[s.tileText, on && s.tileTextOn]} numberOfLines={1}>
                        {nice(cat)}
                      </Text>
                    </PressableScale>
                  );
                })}
              </View>
            </>
          ) : step === 1 ? (
            <>
              <Text style={s.question} accessibilityRole="header">
                What does it look like?
              </Text>
              <Text style={s.sub}>Colour, brand, anything on it.</Text>
              <TextInput
                accessibilityLabel="Describe it"
                value={description}
                onChangeText={setDescription}
                placeholder="Navy backpack with a pink keyring"
                placeholderTextColor={c.textTertiary}
                multiline
                autoFocus
                style={[s.big, fieldErrors.description ? s.bad : null]}
              />
              {fieldErrors.description ? <Text style={s.error}>{fieldErrors.description}</Text> : null}
            </>
          ) : (
            <>
              <Text style={s.question} accessibilityRole="header">
                When and where?
              </Text>
              <Text style={s.label}>{copy.when}</Text>
              <View style={s.pills} accessibilityRole="radiogroup">
                {(['today', 'yesterday', 'earlier'] as const).map((w) => {
                  const on = w === when;
                  return (
                    <PressableScale
                      key={w}
                      accessibilityRole="button"
                      accessibilityState={{ selected: on }}
                      onPress={() => setWhen(w)}
                      scaleTo={0.95}
                      style={[s.pill, on && s.pillOn]}
                    >
                      <Text style={[s.pillText, on && s.pillTextOn]}>{WHEN_LABEL[w]}</Text>
                    </PressableScale>
                  );
                })}
              </View>
              {when === 'earlier' ? (
                <TextInput
                  accessibilityLabel={copy.dateLabel}
                  accessibilityHint="Year, month and day, like 2026-12-01"
                  value={earlier}
                  onChangeText={setEarlier}
                  placeholder="2026-12-01"
                  placeholderTextColor={c.textTertiary}
                  keyboardType="numbers-and-punctuation"
                  style={[s.line, fieldErrors.dateLost ? s.bad : null]}
                />
              ) : null}
              {fieldErrors.dateLost ? <Text style={s.error}>{fieldErrors.dateLost}</Text> : null}

              <View style={s.labelRow}>
                <Text style={s.label}>Where, roughly?</Text>
                <Text style={s.optional}>Optional</Text>
              </View>
              <View style={[s.lineWrap, fieldErrors.whereLost ? s.bad : null]}>
                <Icon name="location" size={18} color={c.textSecondary} />
                <TextInput
                  accessibilityLabel={copy.whereLabel}
                  value={whereLost}
                  onChangeText={setWhereLost}
                  placeholder={copy.wherePlaceholder}
                  placeholderTextColor={c.textTertiary}
                  style={s.lineInput}
                />
              </View>
              {fieldErrors.whereLost ? <Text style={s.error}>{fieldErrors.whereLost}</Text> : null}

              {mode === 'found' ? (
                <>
                  <Text style={s.label}>Did you hand it in?</Text>
                  <View style={s.pills} accessibilityRole="radiogroup">
                    {([true, false] as const).map((yes) => {
                      const on = yes === handedIn;
                      return (
                        <PressableScale
                          key={String(yes)}
                          accessibilityRole="button"
                          accessibilityState={{ selected: on }}
                          onPress={() => setHandedIn(yes)}
                          scaleTo={0.95}
                          style={[s.pill, on && s.pillOn]}
                        >
                          <Text style={[s.pillText, on && s.pillTextOn]}>{yes ? 'Yes, to staff' : 'Not yet'}</Text>
                        </PressableScale>
                      );
                    })}
                  </View>
                </>
              ) : null}
            </>
          )}
          <ErrorText message={error} />
        </Animated.View>
      </ScrollView>

      <View style={[s.foot, { paddingBottom: Math.max(insets.bottom, space.lg) }]}>
        {last ? (
          <Button label="Send report" icon={mode === 'found' ? 'handover' : 'bell'} onPress={submit} busy={busy} disabled={!canGoOn} style={s.send} />
        ) : (
          <PressableScale
            accessibilityRole="button"
            accessibilityLabel="Next"
            accessibilityState={{ disabled: !canGoOn }}
            disabled={!canGoOn}
            onPress={() => setStep(step + 1)}
            style={[s.next, !canGoOn && s.nextOff]}
          >
            <Text style={s.nextText}>Next</Text>
            <Icon name="arrow" size={16} color={c.onPrimary} />
          </PressableScale>
        )}
      </View>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  screen: { flex: 1, backgroundColor: c.background },
  flex: { flex: 1 },
  top: { flexDirection: 'row', alignItems: 'center', gap: space.md, paddingHorizontal: space.lg, paddingBottom: space.sm },
  round: { width: 40, height: 40, borderRadius: 20, backgroundColor: c.card, alignItems: 'center', justifyContent: 'center' },
  bar: { flex: 1, flexDirection: 'row', gap: 6 },
  barPart: { flex: 1, height: 6, borderRadius: 3, backgroundColor: c.border },
  barPartOn: { backgroundColor: c.primary },
  count: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.textSecondary, minWidth: 28, textAlign: 'right' },
  body: { paddingHorizontal: space.lg, paddingTop: space.lg, paddingBottom: space.xl },
  stepWrap: { gap: space.md },
  question: { ...type.largeTitle, color: c.text },
  sub: { ...type.body, color: c.textSecondary, marginTop: -space.sm, marginBottom: space.sm },
  tiles: { flexDirection: 'row', flexWrap: 'wrap', gap: space.md },
  tile: {
    height: 104,
    padding: space.md,
    borderRadius: radius.md,
    borderWidth: 1.5,
    borderColor: c.border,
    backgroundColor: c.card,
    justifyContent: 'space-between',
  },
  tileOn: { backgroundColor: c.primary, borderColor: c.primary },
  tileIcon: { width: 40, height: 40, borderRadius: 20, backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
  tileIconOn: { backgroundColor: c.onPrimary },
  tileText: { ...type.headline, color: c.text },
  tileTextOn: { color: c.onPrimary },
  big: {
    ...type.title2,
    minHeight: 180,
    padding: space.lg,
    borderRadius: radius.md,
    borderWidth: 1.5,
    borderColor: c.border,
    backgroundColor: c.card,
    color: c.text,
    textAlignVertical: 'top',
  },
  bad: { borderColor: brand.pink },
  error: { ...type.subhead, color: c.danger },
  label: { ...type.headline, color: c.text, marginTop: space.sm },
  labelRow: { flexDirection: 'row', alignItems: 'baseline', justifyContent: 'space-between', marginTop: space.md },
  optional: { ...type.subhead, color: c.textTertiary },
  pills: { flexDirection: 'row', gap: space.sm },
  pill: {
    flex: 1,
    height: 52,
    borderRadius: radius.full,
    borderWidth: 1.5,
    borderColor: c.border,
    backgroundColor: c.card,
    alignItems: 'center',
    justifyContent: 'center',
  },
  pillOn: { backgroundColor: c.primary, borderColor: c.primary },
  pillText: { ...type.headline, color: c.text },
  pillTextOn: { color: c.onPrimary },
  line: {
    ...type.body,
    height: 54,
    paddingHorizontal: space.lg,
    borderRadius: radius.md,
    borderWidth: 1.5,
    borderColor: c.border,
    backgroundColor: c.card,
    color: c.text,
  },
  lineWrap: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    height: 54,
    paddingHorizontal: space.lg,
    borderRadius: radius.md,
    borderWidth: 1.5,
    borderColor: c.border,
    backgroundColor: c.card,
  },
  lineInput: { ...type.body, flex: 1, height: '100%', color: c.text },
  foot: { flexDirection: 'row', justifyContent: 'flex-end', paddingHorizontal: space.lg, paddingTop: space.md },
  next: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    height: 54,
    paddingHorizontal: space.xl,
    borderRadius: radius.full,
    backgroundColor: c.primary,
  },
  nextOff: { opacity: 0.35 },
  nextText: { ...type.headline, color: c.onPrimary },
  send: { flex: 1 },
  doneHead: { alignItems: 'center', gap: space.lg, paddingTop: space.xxl },
  doneIcon: { width: 84, height: 84, borderRadius: 42, backgroundColor: brand.cyan, alignItems: 'center', justifyContent: 'center' },
  doneWords: { alignItems: 'center', gap: space.sm },
  doneTitle: { ...type.largeTitle, color: c.text, textAlign: 'center' },
  doneBody: { ...type.body, color: c.textSecondary, textAlign: 'center' },
  grid: { flexDirection: 'row', flexWrap: 'wrap', gap: space.md, marginTop: space.lg },
}));
