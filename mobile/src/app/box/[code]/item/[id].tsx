// One item: a tall photo with round back and share buttons, then a white sheet that rises over it with
// the place, the name, three matching fact tiles (what it is, when it was found, where) (what it is, when it was found, where), a short
// "About", and one wide button at the bottom.

import { useEffect, useState } from 'react';
import { Share, Text, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import type { PublicBox, PublicItem } from '@/api/types';
import { Icon, type IconName } from '@/components/Icon';
import { ItemPhoto } from '@/components/ItemCard';
import { Button, EmptyState, FadeIn, IconButton, Loading, Screen } from '@/components/ui';
import { daysAgo, nice, shortDate } from '@/lib/format';
import { goBack } from '@/lib/nav';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Item() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const { height } = useWindowDimensions();
  const { code, id } = useLocalSearchParams<{ code: string; id: string }>();
  const [item, setItem] = useState<PublicItem | null>(null);
  const [place, setPlace] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api<PublicItem>(`/api/v1/public/boxes/${code}/items/${id}`, { auth: false })
      .then(setItem)
      .catch((e: ApiError) => setError(e.message));
    api<PublicBox>(`/api/v1/public/boxes/${code}`, { auth: false })
      .then((box) => setPlace(box.institutionName))
      .catch(() => setPlace(null));
  }, [code, id]);

  const back = (right?: boolean) => (
    <View style={[s.topBar, { top: insets.top + space.sm }]} pointerEvents="box-none">
      <IconButton icon="back" label="Back" tone="float" onPress={goBack} />
      {right && item ? (
        <IconButton
          icon="share"
          label="Share"
          tone="float"
          onPress={() => Share.share({ message: `${item.name}${place ? ` at ${place}` : ''}, on FoundHive (box ${code})` })}
        />
      ) : null}
    </View>
  );

  if (error) {
    return (
      <View style={s.flex}>
        <Screen topInset>
          <View style={{ height: 48 }} />
          <EmptyState icon="error" title="Not available" message={error} action={<Button label="Back" kind="secondary" onPress={goBack} />} />
        </Screen>
        {back()}
      </View>
    );
  }
  if (!item) {
    return <Loading />;
  }
  return (
    <View style={s.flex}>
      <Screen bleed footer={<Button label="This is mine" onPress={() => router.push(`/box/${code}/claim/${item.id}`)} />}>
        <ItemPhoto item={item} size={96} style={[s.photo, { height: Math.round(height * 0.56) }]} />
        <FadeIn style={s.sheet}>
          {place ? (
            <View style={s.place}>
              <Icon name="building" size={13} color={c.link} />
              <Text style={s.placeText} numberOfLines={1}>
                {place}
              </Text>
            </View>
          ) : null}
          <Text style={s.title} accessibilityRole="header">
            {item.name}
          </Text>
          <View style={s.facts}>
            <Fact icon={item.category} label="Type" value={nice(String(item.category))} />
            <Fact icon="calendar" label="Found" value={shortDate(item.dateFound)} note={daysAgo(item.dateFound)} />
            <Fact icon="location" label="Where" value={item.building || 'At the desk'} />
          </View>
          {item.description ? (
            <View style={s.about}>
              <Text style={s.aboutLabel}>About</Text>
              <Text style={s.description}>{item.description}</Text>
            </View>
          ) : null}
        </FadeIn>
      </Screen>
      {back(true)}
    </View>
  );
}

/** One fact as a small tile: an icon in a round chip, a tiny label, the value, and an optional note. */
function Fact({ icon, label, value, note }: { icon: IconName; label: string; value: string; note?: string }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.fact} accessible accessibilityLabel={`${label}: ${value}${note ? `, ${note}` : ''}`}>
      <View style={s.factIcon}>
        <Icon name={icon} size={15} color={c.onPrimary} />
      </View>
      <Text style={s.factLabel}>{label}</Text>
      <Text style={s.factValue} numberOfLines={2} adjustsFontSizeToFit minimumFontScale={0.8}>
        {value}
      </Text>
      {note ? <Text style={s.factNote}>{note}</Text> : null}
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1, backgroundColor: c.background },
  topBar: { position: 'absolute', left: space.lg, right: space.lg, flexDirection: 'row', justifyContent: 'space-between' },
  photo: { width: '100%' },
  sheet: {
    marginTop: -32,
    marginHorizontal: space.sm,
    padding: space.lg,
    paddingTop: space.xl,
    gap: space.md,
    borderRadius: 28,
    backgroundColor: c.card,
  },
  place: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    gap: 6,
    paddingHorizontal: space.md,
    paddingVertical: 6,
    borderRadius: radius.full,
    backgroundColor: c.accentSoft,
    maxWidth: '100%',
  },
  placeText: { ...type.footnote, fontFamily: type.headline.fontFamily, color: c.link, flexShrink: 1 },
  title: { ...type.largeTitle, color: c.text },
  facts: { flexDirection: 'row', gap: space.sm, marginTop: space.xs },
  fact: { flex: 1, padding: space.md, gap: 2, borderRadius: radius.md, backgroundColor: c.accentSoft },
  factIcon: { width: 30, height: 30, borderRadius: 15, alignItems: 'center', justifyContent: 'center', marginBottom: space.sm, backgroundColor: c.primary },
  factLabel: { ...type.caption, color: c.textSecondary },
  factValue: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },
  factNote: { ...type.caption, fontFamily: type.headline.fontFamily, color: c.textSecondary },
  about: { gap: space.xs, marginTop: space.sm, paddingTop: space.md, borderTopWidth: 1, borderTopColor: c.border },
  aboutLabel: { ...type.eyebrow, color: c.textTertiary, textTransform: 'uppercase' },
  description: { ...type.body, color: c.text },
}));
