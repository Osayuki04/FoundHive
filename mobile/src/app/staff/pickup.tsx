// The owner is at the desk. They show their pickup code (8 letters and numbers, capitals matter);
// staff type it and check their photo ID before handing the item over.

import { useState } from 'react';
import { Text, View } from 'react-native';
import Animated, { ReduceMotion, ZoomIn } from 'react-native-reanimated';
import { api, ApiError } from '@/api/client';
import type { ClaimDetail } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { CodeInput } from '@/components/CodeInput';
import { Icon } from '@/components/Icon';
import { Button, ErrorText, FadeIn, PressableScale, Screen } from '@/components/ui';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const CODE_LENGTH = 8;

export default function PickupScreen() {
  return (
    <NeedsStaff>
      <Pickup />
    </NeedsStaff>
  );
}

function Pickup() {
  const s = useStyles();
  const c = useColours();
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [code, setCode] = useState('');
  const [idChecked, setIdChecked] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState<ClaimDetail | null>(null);

  async function handOver() {
    setBusy(true);
    setError(null);
    try {
      setDone(
        await api<ClaimDetail>(`/api/v1/institutions/${slug}/pickups`, {
          method: 'POST',
          body: { code: code.trim(), idChecked },
        }),
      );
      setCode('');
      setIdChecked(false);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  if (done) {
    // White on green in light mode, night on bright green in dark mode.
    return (
      <Screen footer={<Button label="Hand over another" icon="handover" onPress={() => setDone(null)} />}>
        <View style={s.doneHead}>
          <Animated.View entering={ZoomIn.springify().damping(14).reduceMotion(ReduceMotion.System)} style={s.doneIcon}>
            <Icon name="check" size={40} color={c.onPrimary} />
          </Animated.View>
          <FadeIn index={1} style={s.doneWords}>
            <Text style={s.doneTitle} accessibilityRole="header">
              Handed over
            </Text>
            <Text style={s.doneBody}>
              {done.item.name} went home with {done.fullName}. It has left the box.
            </Text>
          </FadeIn>
        </View>
      </Screen>
    );
  }

  return (
    <Screen
      footer={
        <Button
          label="Hand it over"
          kind="highlight"
          icon="handover"
          busy={busy}
          disabled={!idChecked || code.trim().length === 0}
          onPress={handOver}
        />
      }
    >
      <Text style={s.lead}>Ask for their pickup code. It’s on the ticket in their FoundHive app.</Text>
      <CodeInput label="Pickup code" value={code} onChange={setCode} length={CODE_LENGTH} autoFocus />
      <Text style={s.hint}>Capitals matter: k and K are different.</Text>

      <PressableScale
        accessibilityRole="button"
        accessibilityState={{ selected: idChecked }}
        accessibilityLabel="I checked their photo ID, and the name matches the claim"
        onPress={() => setIdChecked(!idChecked)}
        scaleTo={0.98}
        style={[s.check, idChecked && s.checkOn]}
      >
        <View style={[s.box, idChecked && s.boxOn]}>{idChecked ? <Icon name="check" size={16} color={c.onSelected} /> : null}</View>
        <View style={s.flex}>
          <Text style={s.checkTitle}>I checked their photo ID</Text>
          <Text style={s.checkBody}>The name on it matches the name on the claim.</Text>
        </View>
        <Icon name="idCard" size={26} color={idChecked ? c.selected : c.textTertiary} />
      </PressableScale>
      <ErrorText message={error} />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  lead: { ...type.body, color: c.textSecondary },
  hint: { ...type.footnote, color: c.textTertiary, marginTop: -space.sm },
  check: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.md, borderWidth: 1.5, borderColor: c.border },
  checkOn: { borderColor: c.selected, backgroundColor: c.accentSoft },
  box: { width: 26, height: 26, borderRadius: 8, borderWidth: 2, borderColor: c.textTertiary, alignItems: 'center', justifyContent: 'center' },
  boxOn: { backgroundColor: c.selected, borderColor: c.selected },
  checkTitle: { ...type.headline, color: c.text },
  checkBody: { ...type.footnote, color: c.textSecondary },
  doneHead: { alignItems: 'center', gap: space.lg, paddingTop: space.xxxl },
  doneIcon: { width: 92, height: 92, borderRadius: 46, backgroundColor: c.success, alignItems: 'center', justifyContent: 'center' },
  doneWords: { alignItems: 'center', gap: space.sm },
  doneTitle: { ...type.largeTitle, color: c.text },
  doneBody: { ...type.body, color: c.textSecondary, textAlign: 'center' },
}));
