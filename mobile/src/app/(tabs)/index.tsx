// Home: the quickest ways to a lost property box, the boxes opened recently, and the way into
// staff mode.

import { Pressable, Text, View } from 'react-native';
import { router } from 'expo-router';
import { useSession } from '@/auth/session';
import { Icon, type IconName } from '@/components/Icon';
import { LargeTitle, Row, Screen, Section } from '@/components/ui';
import { useRecentBoxes } from '@/lib/store';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Home() {
  const s = useStyles();
  const c = useColours();
  const session = useSession();
  const recent = useRecentBoxes();

  return (
    <Screen grouped topInset>
      <LargeTitle
        title="FoundHive"
        subtitle={session?.kind === 'claimant' ? `Signed in as ${session.email}` : 'Lost property, found faster.'}
      />

      <Pressable
        accessibilityRole="search"
        accessibilityLabel="Search for a place by name"
        onPress={() => router.push('/institutions')}
        style={({ pressed }) => [s.fakeSearch, pressed && s.pressed]}
      >
        <Icon name="search" size={18} color={c.textSecondary} />
        <Text style={s.fakeSearchText}>Search libraries, gyms, campuses…</Text>
      </Pressable>

      <View style={s.tiles}>
        <Tile icon="scan" title="Scan a QR code" subtitle="On the poster" onPress={() => router.push('/scan')} primary />
        <Tile icon="keyboard" title="Enter a code" subtitle="10 letters" onPress={() => router.push('/enter-code')} />
      </View>

      {recent.length > 0 ? (
        <Section title="Recently opened">
          {recent.map((box) => (
            <Row key={box.code} icon="building" title={box.name} subtitle={`Code ${box.code}`} onPress={() => router.push(`/box/${box.code}`)} />
          ))}
        </Section>
      ) : null}

      <Section title="How it works">
        <Row icon="search" title="Find the box" subtitle="Scan, type the code, or search by name" />
        <Row icon="check" iconTint={c.primary} title="Say it's yours" subtitle="Describe something only the owner would know" />
        <Row icon="handover" iconTint={c.highlight} title="Collect it" subtitle="Show your pickup code and photo ID at the desk" />
      </Section>

      <Section title="For staff" footer="Desk staff sign in with the account their institution invited them with.">
        {session?.kind === 'staff' ? (
          <Row icon="staff" iconTint={c.primary} title="Open the staff desk" subtitle={session.institutionName} onPress={() => router.push('/staff')} />
        ) : (
          <Row icon="staff" iconTint={c.primary} title="I work at a lost property desk" onPress={() => router.push('/staff/sign-in')} />
        )}
      </Section>
    </Screen>
  );
}

type TileProps = { icon: IconName; title: string; subtitle: string; onPress: () => void; primary?: boolean };

function Tile({ icon, title, subtitle, onPress, primary }: TileProps) {
  const s = useStyles();
  const c = useColours();
  const fg = primary ? c.onPrimary : c.text;
  return (
    <Pressable
      accessibilityRole="button"
      accessibilityLabel={`${title}. ${subtitle}`}
      onPress={onPress}
      style={({ pressed }) => [s.tile, primary && s.tilePrimary, pressed && s.pressed]}
    >
      <View style={[s.tileIcon, primary && s.tileIconPrimary]}>
        <Icon name={icon} size={24} color={primary ? c.primary : c.accent} />
      </View>
      <Text style={[s.tileTitle, { color: fg }]}>{title}</Text>
      <Text style={[s.tileSubtitle, { color: primary ? c.onPrimary : c.textSecondary }]}>{subtitle}</Text>
    </Pressable>
  );
}

const useStyles = makeStyles((c) => ({
  pressed: { opacity: 0.6 },
  fakeSearch: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: space.sm,
    minHeight: 44,
    borderRadius: radius.sm,
    paddingHorizontal: space.md,
    backgroundColor: c.card,
    borderWidth: 1,
    borderColor: c.border,
  },
  fakeSearchText: { ...type.body, color: c.textSecondary },
  tiles: { flexDirection: 'row', gap: space.md },
  tile: {
    flex: 1,
    minHeight: 136,
    padding: space.lg,
    gap: space.xs,
    borderRadius: radius.md,
    backgroundColor: c.card,
    borderWidth: 1,
    borderColor: c.border,
    justifyContent: 'flex-end',
  },
  tilePrimary: { backgroundColor: c.primary, borderColor: c.primary },
  tileIcon: {
    width: 44,
    height: 44,
    borderRadius: radius.sm,
    backgroundColor: c.accentSoft,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 'auto',
  },
  tileIconPrimary: { backgroundColor: c.onPrimary },
  tileTitle: { ...type.headline },
  tileSubtitle: { ...type.footnote },
}));
