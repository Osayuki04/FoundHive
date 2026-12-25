// The desk's home screen: the three jobs as big tiles (log, review, hand over), then everything in the
// box, newest first, filtered by status.

import { useCallback, useState } from 'react';
import { FlatList, RefreshControl, Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import type { ClaimSummary, FoundReport, ItemStatus, Page, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Halftone } from '@/components/Halftone';
import { Icon, type IconName } from '@/components/Icon';
import { ItemCard } from '@/components/ItemCard';
import { Choices, EmptyState, ErrorText, Eyebrow, FadeIn, IconButton, Pill, PressableScale, SkeletonList } from '@/components/ui';
import { nice } from '@/lib/format';
import { images } from '@/lib/images';
import { goBack } from '@/lib/nav';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const STATUSES: ItemStatus[] = ['HELD', 'OVERDUE', 'CLAIMED', 'RETURNED', 'DONATED', 'DISPOSED', 'HANDED_TO_POLICE'];

export default function StaffHomeScreen() {
  return (
    <NeedsStaff>
      <StaffHome />
    </NeedsStaff>
  );
}

function StaffHome() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [status, setStatus] = useState<ItemStatus | null>(null);
  const [items, setItems] = useState<StaffItem[] | null>(null);
  const [toReview, setToReview] = useState<number | null>(null);
  const [foundWaiting, setFoundWaiting] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const query = new URLSearchParams({ size: '50' });
      if (status) query.set('status', status);
      const page = await api<Page<StaffItem>>(`/api/v1/institutions/${slug}/items?${query}`);
      setItems(page.content);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setLoading(false);
    }
    // How many claims are waiting: one small page is enough, the total comes with it.
    api<Page<ClaimSummary>>(`/api/v1/institutions/${slug}/claims?status=SUBMITTED&size=1`).then(
      (page) => setToReview(page.totalElements),
      () => setToReview(null),
    );
    api<Page<FoundReport>>(`/api/v1/institutions/${slug}/found-reports?size=1`).then(
      (page) => setFoundWaiting(page.totalElements),
      () => setFoundWaiting(null),
    );
  }, [slug, status]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  return (
    <View style={s.screen}>
      <FlatList
        style={s.flex}
        contentContainerStyle={[s.inside, { paddingTop: insets.top + space.sm, paddingBottom: insets.bottom + space.xxl }]}
        data={items ?? []}
        keyExtractor={(item) => item.id}
        ItemSeparatorComponent={() => <View style={s.gap} />}
        refreshControl={<RefreshControl refreshing={loading && items !== null} onRefresh={load} tintColor={c.accent} />}
        ListHeaderComponent={
          <View style={s.header}>
            <View style={s.topRow}>
              <IconButton icon="back" label="Back" onPress={goBack} />
              <View style={s.topRight}>
                <Pill text="Staff desk" tone="brand" />
                <IconButton icon="settings" label="Settings" onPress={() => router.push('/staff/settings')} />
              </View>
            </View>
            <FadeIn>
              <Text style={s.title} accessibilityRole="header" numberOfLines={2}>
                {session?.kind === 'staff' ? session.institutionName : 'Staff desk'}
              </Text>
            </FadeIn>

            <FadeIn index={1}>
              <PressableScale accessibilityLabel="Add a found item. Photo, description, where it was found." onPress={() => router.push('/staff/add-item')} style={s.add}>
                <Halftone width={170} height={150} color={brand.navy} cell={10} style={s.dots} />
                <View style={s.addIcon}>
                  <Icon name="add" size={24} color={brand.cyan} />
                </View>
                <View>
                  <Text style={s.addTitle}>Add a found item</Text>
                  <Text style={s.addBody}>Photo, what it is, where it was found</Text>
                </View>
              </PressableScale>
            </FadeIn>

            <FadeIn index={2} style={s.tiles}>
              <Tile
                icon="claims"
                title="Claims"
                body={toReview ? `${toReview} to review` : 'None waiting'}
                onPress={() => router.push('/staff/claims')}
                bg={brand.navy}
                fg={brand.onNavy}
                badge={toReview ?? 0}
              />
              <Tile icon="handover" title="Hand over" body="Check code and ID" onPress={() => router.push('/staff/pickup')} bg={brand.pink} fg={brand.onPink} />
            </FadeIn>
            <FadeIn index={3}>
              <PressableScale
                accessibilityLabel={`Found reports. ${foundWaiting ? `${foundWaiting} waiting` : 'None waiting'}`}
                onPress={() => router.push('/staff/found-reports')}
                style={s.foundRow}
              >
                <Icon name="heart" size={20} color={c.link} />
                <View style={s.flex}>
                  <Text style={s.foundTitle}>Found reports</Text>
                  <Text style={s.foundBody}>{foundWaiting ? `${foundWaiting} from customers` : 'None waiting'}</Text>
                </View>
                {foundWaiting ? (
                  <View style={s.badge}>
                    <Text style={s.badgeText}>{foundWaiting}</Text>
                  </View>
                ) : null}
                <Icon name="chevron" size={16} color={c.textTertiary} />
              </PressableScale>
            </FadeIn>

            <Eyebrow>In the box</Eyebrow>
            <Choices options={STATUSES} value={status} onChange={setStatus} label={nice} allLabel="All items" />
            <ErrorText message={error} />
            {items === null && loading ? <SkeletonList rows={4} /> : null}
          </View>
        }
        renderItem={({ item, index }) => (
          <FadeIn index={index}>
            <ItemCard
              item={item}
              onPress={() => router.push(`/staff/item/${item.id}`)}
              footer={<Pill text={item.overdue ? 'Overdue' : nice(item.status)} tone={item.overdue ? 'danger' : item.status === 'CLAIMED' ? 'highlight' : 'brand'} />}
            />
          </FadeIn>
        )}
        ListEmptyComponent={
          items === null ? undefined : (
            <EmptyState
              image={images.shelf}
              title="Nothing here"
              message={status ? `Nothing is ${nice(status).toLowerCase()} right now.` : 'Add the first found item.'}
            />
          )
        }
      />
    </View>
  );
}

function Tile({
  icon,
  title,
  body,
  onPress,
  bg,
  fg,
  badge = 0,
}: {
  icon: IconName;
  title: string;
  body: string;
  onPress: () => void;
  bg: string;
  fg: string;
  badge?: number;
}) {
  const s = useStyles();
  return (
    <PressableScale accessibilityLabel={`${title}. ${body}`} onPress={onPress} style={[s.tile, { backgroundColor: bg }]}>
      <View style={s.tileTop}>
        <Icon name={icon} size={22} color={fg} />
        {badge > 0 ? (
          <View style={s.badge}>
            <Text style={s.badgeText}>{badge}</Text>
          </View>
        ) : null}
      </View>
      <View>
        <Text style={[s.tileTitle, { color: fg }]}>{title}</Text>
        <Text style={[s.tileBody, { color: fg }]}>{body}</Text>
      </View>
    </PressableScale>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  screen: { flex: 1, backgroundColor: c.background },
  inside: { paddingHorizontal: space.lg },
  gap: { height: space.sm },
  header: { gap: space.lg, marginBottom: space.md },
  topRow: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between' },
  topRight: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  title: { ...type.largeTitle, color: c.text },
  add: { minHeight: 150, padding: space.xl, borderRadius: radius.tile, backgroundColor: brand.cyan, overflow: 'hidden', justifyContent: 'space-between', gap: space.lg },
  dots: { opacity: 0.35 },
  addIcon: { width: 44, height: 44, borderRadius: 22, backgroundColor: brand.onCyan, alignItems: 'center', justifyContent: 'center' },
  addTitle: { ...type.title2, color: brand.onCyan },
  addBody: { ...type.subhead, color: brand.onCyan },
  tiles: { flexDirection: 'row', gap: space.md },
  foundRow: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.tile, backgroundColor: c.card, borderWidth: 1, borderColor: c.border },
  foundTitle: { ...type.headline, color: c.text },
  foundBody: { ...type.footnote, color: c.textSecondary },
  tile: { flex: 1, minHeight: 124, padding: space.lg, borderRadius: radius.tile, justifyContent: 'space-between' },
  tileTop: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  badge: { minWidth: 24, height: 24, paddingHorizontal: 6, borderRadius: 12, backgroundColor: brand.pink, alignItems: 'center', justifyContent: 'center' },
  badgeText: { ...type.caption, fontFamily: type.headline.fontFamily, color: brand.onPink, fontVariant: ['tabular-nums'] },
  tileTitle: { ...type.title3 },
  tileBody: { ...type.footnote, opacity: 0.9 },
}));
