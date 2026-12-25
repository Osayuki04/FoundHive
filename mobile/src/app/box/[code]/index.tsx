// Inside one institution's box, after Tabby's product results: back and search along the top, the
// place's name, category chips, then a two-column grid of photos. Not here? Report it lost.

import { useCallback, useEffect, useRef, useState } from 'react';
import { FlatList, Pressable, RefreshControl, Text, View, useWindowDimensions } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type Page, type PublicBox, type PublicItem } from '@/api/types';
import { ItemTile } from '@/components/ItemCard';
import { Icon } from '@/components/Icon';
import { Button, Choices, EmptyState, ErrorText, FadeIn, PressableScale, SearchBar, SkeletonGrid } from '@/components/ui';
import { daysBefore, nice, today } from '@/lib/format';
import { images } from '@/lib/images';
import { goBack } from '@/lib/nav';
import { rememberBox } from '@/lib/store';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const PAGE_SIZE = 20;

type When = 'today' | 'week' | 'month';
const WHEN: When[] = ['today', 'week', 'month'];
const WHEN_LABEL: Record<When, string> = { today: 'Today', week: 'This week', month: 'This month' };
const fromDate = (when: When) => (when === 'today' ? today() : daysBefore(when === 'week' ? 7 : 30));

export default function Box() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const tileWidth = (width - space.lg * 2 - space.md) / 2;
  // The [code] in the file name arrives here, like $_GET['code'] in PHP.
  const { code } = useLocalSearchParams<{ code: string }>();
  const base = `/api/v1/public/boxes/${code}`;

  const [box, setBox] = useState<PublicBox | null>(null);
  const [items, setItems] = useState<PublicItem[]>([]);
  const [page, setPage] = useState(0);
  const [lastPage, setLastPage] = useState(true);
  const [words, setWords] = useState('');
  const [category, setCategory] = useState<Category | null>(null);
  const [when, setWhen] = useState<When | null>(null);
  const [place, setPlace] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const latest = useRef(0);

  const load = useCallback(
    async (pageNumber: number) => {
      const ticket = ++latest.current;
      setLoading(true);
      setError(null);
      try {
        const query = new URLSearchParams({ page: String(pageNumber), size: String(PAGE_SIZE) });
        if (words.trim()) query.set('q', words.trim());
        if (category) query.set('category', category);
        if (when) query.set('from', fromDate(when));
        if (place) query.set('place', place);
        const result = await api<Page<PublicItem>>(`${base}/items?${query}`, { auth: false });
        if (ticket !== latest.current) return;
        // Page 0 replaces the list; later pages are added to the end.
        setItems((before) => (pageNumber === 0 ? result.content : [...before, ...result.content]));
        setPage(pageNumber);
        setLastPage(pageNumber + 1 >= result.totalPages);
      } catch (e) {
        if (ticket === latest.current) setError(e instanceof ApiError ? e.message : 'Something went wrong.');
      } finally {
        if (ticket === latest.current) setLoading(false);
      }
    },
    [base, words, category, when, place],
  );

  useEffect(() => {
    api<PublicBox>(base, { auth: false })
      .then((found) => {
        setBox(found);
        rememberBox({ code, name: found.institutionName });
      })
      .catch((e: ApiError) => setError(e.status === 404 ? 'No box has this code.' : e.message));
  }, [base, code]);

  // Search again shortly after typing stops, and at once when the category changes.
  useEffect(() => {
    const timer = setTimeout(() => load(0), 300);
    return () => clearTimeout(timer);
  }, [load]);

  const filtered = Boolean(words.trim() || category || when || place);
  const report = () => router.push(`/box/${code}/report`);
  const found = () => router.push(`/box/${code}/found`);

  return (
    <View style={[s.screen, { paddingTop: insets.top }]}>
      <View style={s.searchRow}>
        <Pressable accessibilityRole="button" accessibilityLabel="Back" hitSlop={10} onPress={goBack} style={s.back}>
          <Icon name="back" size={20} color={c.text} />
        </Pressable>
        <View style={s.flex}>
          <SearchBar value={words} onChangeText={setWords} placeholder="Search this box" />
        </View>
      </View>
      <FlatList
        style={s.flex}
        contentContainerStyle={[s.inside, { paddingBottom: insets.bottom + space.xxl }]}
        keyboardDismissMode="on-drag"
        keyboardShouldPersistTaps="handled"
        data={items}
        numColumns={2}
        columnWrapperStyle={s.columns}
        keyExtractor={(item) => item.id}
        refreshControl={<RefreshControl refreshing={loading && page === 0 && items.length > 0} onRefresh={() => load(0)} tintColor={c.accent} />}
        onEndReached={() => !loading && !lastPage && load(page + 1)}
        onEndReachedThreshold={0.5}
        ListHeaderComponent={
          <View style={s.pad}>
            <FadeIn>
              <Text style={s.title} accessibilityRole="header" numberOfLines={2}>
                {box?.institutionName ?? ' '}
              </Text>
              <Text style={s.count}>{box ? `${box.itemsInTheBox} items` : ' '}</Text>
            </FadeIn>
            <Choices
              options={CATEGORIES}
              value={category}
              onChange={setCategory}
              label={nice}
              allLabel="All"
              leading={
                <PressableScale accessibilityLabel="Report something lost" onPress={report} scaleTo={0.9} style={s.filterButton}>
                  <Icon name="bell" size={16} color={c.text} />
                </PressableScale>
              }
            />
            <Choices options={WHEN} value={when} onChange={setWhen} label={(w) => WHEN_LABEL[w]} allLabel="Any time" />
            {box && box.places.length > 1 ? (
              <Choices options={box.places} value={place} onChange={setPlace} label={(p) => p} allLabel="Anywhere" />
            ) : null}
            {box && box.privateItems > 0 ? (
              <PressableScale accessibilityLabel={`${box.privateItems} private items. Describe yours to check.`} onPress={report} style={s.private}>
                <View style={s.privateIcon}>
                  <Icon name="lock" size={16} color={c.onPrimary} />
                </View>
                <View style={s.flex}>
                  <Text style={s.privateTitle}>
                    {box.privateItems} private {box.privateItems === 1 ? 'item' : 'items'}
                  </Text>
                  <Text style={s.privateBody}>Wallets, cards, IDs. Describe yours.</Text>
                </View>
                <Icon name="chevron" size={16} color={c.textTertiary} />
              </PressableScale>
            ) : null}
            <ErrorText message={error} />
            {loading && items.length === 0 ? <SkeletonGrid tiles={4} /> : null}
          </View>
        }
        renderItem={({ item, index }) => (
          <FadeIn index={index % PAGE_SIZE} style={{ width: tileWidth }}>
            <ItemTile item={item} onPress={() => router.push(`/box/${code}/item/${item.id}`)} />
          </FadeIn>
        )}
        ListEmptyComponent={
          loading || error ? undefined : (
            <View style={s.pad}>
              <EmptyState
                image={images.desk}
                title={filtered ? 'Nothing matches' : 'Empty box'}
                message="Lost something here?"
                action={
                  <View style={s.actions}>
                    <Button label="Report it lost" icon="bell" onPress={report} />
                    <Button label="I found something" kind="plain" icon="handover" onPress={found} />
                  </View>
                }
              />
            </View>
          )
        }
        ListFooterComponent={
          items.length > 0 ? (
            <View style={[s.pad, s.footer]}>
              {loading ? <SkeletonGrid tiles={2} /> : null}
              <Button label="Not here? Report it lost" kind="secondary" icon="bell" onPress={report} />
              <Button label="I found something" kind="plain" icon="handover" onPress={found} />
            </View>
          ) : undefined
        }
      />
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  screen: { flex: 1, backgroundColor: c.background },
  searchRow: { flexDirection: 'row', alignItems: 'center', gap: space.sm, paddingHorizontal: space.lg, paddingVertical: space.sm, borderBottomWidth: 1, borderBottomColor: c.border },
  back: { width: 32, height: 40, justifyContent: 'center' },
  inside: { gap: space.lg },
  columns: { gap: space.md, paddingHorizontal: space.lg },
  pad: { paddingHorizontal: space.lg, gap: space.md, paddingTop: space.lg },
  title: { ...type.title1, color: c.text },
  count: { ...type.subhead, color: c.textSecondary, marginTop: 2 },
  filterButton: { width: 38, height: 38, borderRadius: 19, backgroundColor: c.field, alignItems: 'center', justifyContent: 'center' },
  footer: { marginTop: space.md },
  actions: { gap: space.sm, alignSelf: 'stretch' },
  private: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.md, borderRadius: radius.card, backgroundColor: c.card, borderWidth: 1, borderColor: c.border },
  privateIcon: { width: 32, height: 32, borderRadius: 16, backgroundColor: c.primary, alignItems: 'center', justifyContent: 'center' },
  privateTitle: { ...type.headline, color: c.text },
  privateBody: { ...type.footnote, color: c.textSecondary },
}));
