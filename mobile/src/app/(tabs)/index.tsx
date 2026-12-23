// Home, after Timeleft's: a title with your face on the right, quick chips, a sideways row of the
// busiest boxes as big photo cards, then every place as a short list.

import { useCallback, useState } from 'react';
import { RefreshControl, ScrollView, Text, View, useWindowDimensions } from 'react-native';
import { Image } from 'expo-image';
import { router, useFocusEffect } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api } from '@/api/client';
import type { Page, PublicInstitution } from '@/api/types';
import { useSession } from '@/auth/session';
import { Avatar } from '@/components/Avatar';
import { Icon, type IconName } from '@/components/Icon';
import { FadeIn, PressableScale, SkeletonList } from '@/components/ui';
import { placePhoto } from '@/lib/images';
import { radius, space, useTabBarSpace, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Home() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const tabSpace = useTabBarSpace();
  const { width } = useWindowDimensions();
  const session = useSession();
  const [places, setPlaces] = useState<PublicInstitution[] | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(async () => {
    try {
      const page = await api<Page<PublicInstitution>>('/api/v1/public/institutions?page=0&size=30', { auth: false });
      setPlaces(page.content);
    } catch {
      setPlaces((before) => before ?? []);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  const busiest = places ? [...places].sort((a, b) => b.itemsInTheBox - a.itemsInTheBox).slice(0, 6) : [];
  const cardWidth = Math.min(width * 0.74, 320);

  return (
    <ScrollView
      style={s.screen}
      contentContainerStyle={{ paddingTop: insets.top + space.md, paddingBottom: tabSpace }}
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={async () => {
            setRefreshing(true);
            await load();
            setRefreshing(false);
          }}
          tintColor={c.accent}
        />
      }
    >
      <View style={s.header}>
        <Text style={s.title} accessibilityRole="header">
          Lost & found
        </Text>
        <PressableScale accessibilityLabel={session ? 'Profile' : 'Sign up'} onPress={() => router.push('/account')} scaleTo={0.9} style={s.avatarRing}>
          <Avatar session={session} size={42} />
        </PressableScale>
      </View>

      <ScrollView horizontal showsHorizontalScrollIndicator={false} contentContainerStyle={s.chips} style={s.chipsScroll}>
        <Chip icon="scan" label="Scan" onPress={() => router.push('/scan')} />
        <Chip icon="keyboard" label="Enter code" onPress={() => router.push('/enter-code')} />
        <Chip icon="search" label="Search" onPress={() => router.push('/institutions')} />
        <Chip icon="staff" label="Staff" onPress={() => router.push(session?.kind === 'staff' ? '/staff' : '/staff/sign-in')} />
      </ScrollView>

      <Text style={s.section} accessibilityRole="header">
        Waiting now
      </Text>
      <Text style={s.sectionSub}>Most items handed in</Text>

      {places === null ? (
        <View style={s.pad}>
          <SkeletonList rows={3} />
        </View>
      ) : (
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          snapToInterval={cardWidth + space.md}
          decelerationRate="fast"
          contentContainerStyle={s.cards}
        >
          {busiest.map((place, i) => (
            <FadeIn key={place.publicCode} index={i}>
              <PressableScale
                accessibilityLabel={`${place.name}. ${place.itemsInTheBox} items`}
                onPress={() => router.push(`/box/${place.publicCode}`)}
                style={[s.card, { width: cardWidth }]}
              >
                <Image source={placePhoto(place.name)} style={s.cardPhoto} contentFit="cover" accessible={false} />
                <View style={s.cardBody}>
                  <Text style={s.cardName} numberOfLines={1}>
                    {place.name}
                  </Text>
                  <View style={s.cardFoot}>
                    <Text style={s.cardCount}>{place.itemsInTheBox} items</Text>
                    <View style={s.go}>
                      <Icon name="arrow" size={14} color={c.onPrimary} />
                    </View>
                  </View>
                </View>
              </PressableScale>
            </FadeIn>
          ))}
        </ScrollView>
      )}

      {places && places.length > 0 ? (
        <>
          <Text style={[s.section, s.sectionGap]} accessibilityRole="header">
            All places
          </Text>
          <View style={s.list}>
            {places.map((place) => (
              <PressableScale
                key={place.publicCode}
                accessibilityLabel={`${place.name}. ${place.itemsInTheBox} items`}
                onPress={() => router.push(`/box/${place.publicCode}`)}
                scaleTo={0.98}
                style={s.row}
              >
                <Image source={placePhoto(place.name)} style={s.rowPhoto} contentFit="cover" accessible={false} />
                <View style={s.flex}>
                  <Text style={s.rowName} numberOfLines={1}>
                    {place.name}
                  </Text>
                  <Text style={s.rowCount}>{place.itemsInTheBox} items</Text>
                </View>
                <View style={s.go}>
                  <Icon name="arrow" size={14} color={c.onPrimary} />
                </View>
              </PressableScale>
            ))}
          </View>
        </>
      ) : null}
    </ScrollView>
  );
}

function Chip({ icon, label, onPress }: { icon: IconName; label: string; onPress: () => void }) {
  const s = useStyles();
  const c = useColours();
  return (
    <PressableScale accessibilityLabel={label} onPress={onPress} scaleTo={0.94} style={s.chip}>
      <Icon name={icon} size={14} color={c.text} />
      <Text style={s.chipText}>{label}</Text>
    </PressableScale>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  screen: { flex: 1, backgroundColor: c.grouped },
  pad: { paddingHorizontal: space.lg },
  header: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: space.lg },
  title: { ...type.largeTitle, color: c.text },
  avatarRing: { borderRadius: 24, padding: 2, backgroundColor: c.card, borderWidth: 1, borderColor: c.border },

  chipsScroll: { flexGrow: 0, marginTop: space.md },
  chips: { gap: space.sm, paddingHorizontal: space.lg },
  chip: { flexDirection: 'row', alignItems: 'center', gap: 6, paddingHorizontal: space.md, height: 34, borderRadius: radius.full, backgroundColor: c.field },
  chipText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },

  section: { ...type.title2, color: c.text, paddingHorizontal: space.lg, marginTop: space.xl },
  sectionGap: { marginTop: space.xxl, marginBottom: space.md },
  sectionSub: { ...type.subhead, color: c.textSecondary, paddingHorizontal: space.lg, marginTop: 2, marginBottom: space.md },

  cards: { gap: space.md, paddingHorizontal: space.lg },
  card: { borderRadius: radius.tile, backgroundColor: c.card, overflow: 'hidden' },
  cardPhoto: { width: '100%', height: 150, backgroundColor: c.field },
  cardBody: { padding: space.lg, gap: space.md },
  cardName: { ...type.headline, fontSize: 18, color: c.text },
  cardFoot: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  cardCount: { ...type.subhead, color: c.textSecondary },
  go: { width: 30, height: 30, borderRadius: 15, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' },

  list: { paddingHorizontal: space.lg, gap: space.sm },
  row: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.tile, backgroundColor: c.card },
  rowPhoto: { width: 52, height: 52, borderRadius: radius.card, backgroundColor: c.field },
  rowName: { ...type.headline, color: c.text },
  rowCount: { ...type.subhead, color: c.textSecondary, marginTop: 2 },
}));
