// Lesson 15: inside one institution's box. Search, filter by category, and load more as you scroll.

import { useCallback, useEffect, useRef, useState } from 'react';
import { FlatList, RefreshControl, Text, View } from 'react-native';
import { router, Stack, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type Page, type PublicBox, type PublicItem } from '@/api/types';
import { Icon } from '@/components/Icon';
import { ItemCard } from '@/components/ItemCard';
import { Button, Choices, EmptyState, ErrorText, SearchBar, SkeletonList } from '@/components/ui';
import { nice } from '@/lib/format';
import { rememberBox } from '@/lib/store';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Box() {
  const s = useStyles();
  const c = useColours();
  // The [code] in the file name arrives here, like $_GET['code'] in PHP.
  const { code } = useLocalSearchParams<{ code: string }>();
  const base = `/api/v1/public/boxes/${code}`;

  const [box, setBox] = useState<PublicBox | null>(null);
  const [items, setItems] = useState<PublicItem[]>([]);
  const [page, setPage] = useState(0);
  const [lastPage, setLastPage] = useState(true);
  const [words, setWords] = useState('');
  const [category, setCategory] = useState<Category | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const latest = useRef(0);

  const load = useCallback(
    async (pageNumber: number) => {
      const ticket = ++latest.current;
      setLoading(true);
      setError(null);
      try {
        const query = new URLSearchParams({ page: String(pageNumber), size: '20' });
        if (words.trim()) query.set('q', words.trim());
        if (category) query.set('category', category);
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
    [base, words, category],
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

  const filtered = Boolean(words.trim() || category);

  return (
    <>
      <Stack.Screen options={{ title: box?.institutionName ?? 'Lost property' }} />
      <FlatList
        style={s.list}
        contentContainerStyle={s.inside}
        contentInsetAdjustmentBehavior="automatic"
        keyboardDismissMode="on-drag"
        keyboardShouldPersistTaps="handled"
        data={items}
        keyExtractor={(item) => item.id}
        refreshControl={<RefreshControl refreshing={loading && page === 0 && items.length > 0} onRefresh={() => load(0)} tintColor={c.accent} />}
        onEndReached={() => !loading && !lastPage && load(page + 1)}
        onEndReachedThreshold={0.5}
        ListHeaderComponent={
          <View style={s.header}>
            <View style={s.summary}>
              <View style={s.summaryIcon}>
                <Icon name="building" size={24} color={c.onPrimary} />
              </View>
              <View style={s.flex}>
                <Text style={s.summaryName} numberOfLines={2}>
                  {box?.institutionName ?? ' '}
                </Text>
                <Text style={s.summaryCount}>
                  {box ? `${box.itemsInTheBox} item${box.itemsInTheBox === 1 ? '' : 's'} waiting to be collected` : ' '}
                </Text>
              </View>
            </View>
            <SearchBar value={words} onChangeText={setWords} placeholder="Wallet, umbrella, keys…" />
            <Choices options={CATEGORIES} value={category} onChange={setCategory} label={nice} allLabel="All" />
            <ErrorText message={error} />
            {loading && items.length === 0 ? <SkeletonList rows={4} /> : null}
          </View>
        }
        renderItem={({ item }) => <ItemCard item={item} onPress={() => router.push(`/box/${code}/item/${item.id}`)} />}
        ListEmptyComponent={
          loading || error ? undefined : (
            <EmptyState
              icon="search"
              title={filtered ? 'Nothing matches' : 'The box is empty'}
              message="If you lost something here, report it. We'll let you know if it's handed in."
              action={<Button label="Report something lost" icon="bell" onPress={() => router.push(`/box/${code}/report`)} />}
            />
          )
        }
        ListFooterComponent={
          items.length > 0 ? (
            <View style={s.footer}>
              {loading ? <SkeletonList rows={1} /> : null}
              <Text style={s.footerText}>Not here?</Text>
              <Button label="Report it lost" icon="bell" kind="secondary" onPress={() => router.push(`/box/${code}/report`)} />
            </View>
          ) : undefined
        }
      />
    </>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  list: { flex: 1, backgroundColor: c.grouped },
  inside: { padding: space.lg, gap: space.md, paddingBottom: space.xxl * 2 },
  header: { gap: space.md },
  summary: { flexDirection: 'row', alignItems: 'center', gap: space.md },
  summaryIcon: {
    width: 52,
    height: 52,
    borderRadius: radius.sm,
    backgroundColor: c.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  summaryName: { ...type.title2, color: c.text },
  summaryCount: { ...type.subhead, color: c.textSecondary },
  footer: { gap: space.sm, marginTop: space.lg },
  footerText: { ...type.subhead, color: c.textSecondary, textAlign: 'center' },
}));
