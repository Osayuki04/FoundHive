// Find: every institution that uses FoundHive, A to Z. Type to search by name, scroll to load more.

import { useCallback, useEffect, useRef, useState } from 'react';
import { FlatList, RefreshControl, View } from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import type { Page, PublicInstitution } from '@/api/types';
import { Button, EmptyState, ErrorText, LargeTitle, Row, SearchBar, Section, SkeletonList } from '@/components/ui';
import { radius, space, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const PAGE_SIZE = 20;

export default function Institutions() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const [words, setWords] = useState('');
  const [items, setItems] = useState<PublicInstitution[]>([]);
  const [page, setPage] = useState(0);
  const [lastPage, setLastPage] = useState(true);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  // Only the newest search may fill the list, even if an older one answers later.
  const latest = useRef(0);

  const load = useCallback(async (search: string, pageNumber: number) => {
    const ticket = ++latest.current;
    setLoading(true);
    setError(null);
    try {
      const query = new URLSearchParams({ page: String(pageNumber), size: String(PAGE_SIZE) });
      if (search.trim()) query.set('q', search.trim());
      const result = await api<Page<PublicInstitution>>(`/api/v1/public/institutions?${query}`, { auth: false });
      if (ticket !== latest.current) return;
      setItems((before) => (pageNumber === 0 ? result.content : [...before, ...result.content]));
      setPage(pageNumber);
      setLastPage(pageNumber + 1 >= result.totalPages);
    } catch (e) {
      if (ticket === latest.current) setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      if (ticket === latest.current) setLoading(false);
    }
  }, []);

  // Search a moment after the person stops typing, not on every letter.
  useEffect(() => {
    const timer = setTimeout(() => load(words, 0), words ? 300 : 0);
    return () => clearTimeout(timer);
  }, [words, load]);

  return (
    <FlatList
      style={s.list}
      contentContainerStyle={[s.inside, { paddingTop: insets.top + space.sm }]}
      data={items}
      keyExtractor={(item) => item.publicCode}
      keyboardDismissMode="on-drag"
      keyboardShouldPersistTaps="handled"
      refreshControl={<RefreshControl refreshing={loading && page === 0 && items.length > 0} onRefresh={() => load(words, 0)} tintColor={c.accent} />}
      onEndReached={() => !loading && !lastPage && load(words, page + 1)}
      onEndReachedThreshold={0.5}
      ListHeaderComponent={
        <View style={s.header}>
          <LargeTitle title="Find" subtitle="Places that use FoundHive" />
          <SearchBar value={words} onChangeText={setWords} placeholder="Search by name" />
          <Section>
            <Row icon="keyboard" title="I have a box code" subtitle="Type the code under the QR code" onPress={() => router.push('/enter-code')} />
          </Section>
          <ErrorText message={error} />
          {loading && items.length === 0 ? <SkeletonList rows={5} /> : null}
        </View>
      }
      renderItem={({ item, index }) => (
        <View style={[s.rowWrap, index === 0 && s.first, index === items.length - 1 && s.last]}>
          {index > 0 ? <View style={s.separator} /> : null}
          <Row
            icon="building"
            title={item.name}
            subtitle={item.itemsInTheBox === 1 ? '1 item waiting' : `${item.itemsInTheBox} items waiting`}
            onPress={() => router.push(`/box/${item.publicCode}`)}
          />
        </View>
      )}
      ListEmptyComponent={
        loading ? undefined : (
          <EmptyState
            icon="building"
            title={words ? 'No matches' : 'No places yet'}
            message={words ? `Nothing called "${words.trim()}". Try part of the name, or scan the poster.` : 'When places sign up, they appear here.'}
            action={<Button label="Scan a QR code" icon="scan" kind="secondary" onPress={() => router.push('/scan')} />}
          />
        )
      }
      ListFooterComponent={loading && items.length > 0 ? <SkeletonList rows={2} /> : undefined}
    />
  );
}

const useStyles = makeStyles((c) => ({
  list: { flex: 1, backgroundColor: c.grouped },
  inside: { paddingHorizontal: space.lg, paddingBottom: space.xxl * 2 },
  header: { gap: space.md, marginBottom: space.md },
  rowWrap: { backgroundColor: c.card, borderLeftWidth: 1, borderRightWidth: 1, borderColor: c.border },
  first: { borderTopWidth: 1, borderTopLeftRadius: radius.md, borderTopRightRadius: radius.md, overflow: 'hidden' },
  last: { borderBottomWidth: 1, borderBottomLeftRadius: radius.md, borderBottomRightRadius: radius.md, overflow: 'hidden' },
  separator: { height: 1, backgroundColor: c.border, marginLeft: space.lg },
}));
