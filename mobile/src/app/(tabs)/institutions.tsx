// Find: every institution that uses FoundHive, A to Z. Type to search by name, scroll to load more.

import { useCallback, useEffect, useRef, useState } from 'react';
import { FlatList, RefreshControl, Text, View } from 'react-native';
import { Image } from 'expo-image';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { api, ApiError } from '@/api/client';
import type { Page, PublicInstitution } from '@/api/types';
import { Icon } from '@/components/Icon';
import { Button, EmptyState, ErrorText, Eyebrow, FadeIn, LargeTitle, PressableScale, SearchBar, SkeletonList } from '@/components/ui';
import { images, placePhoto } from '@/lib/images';
import { radius, space, useTabBarSpace, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const PAGE_SIZE = 20;

export default function Institutions() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const tabSpace = useTabBarSpace();
  const [words, setWords] = useState('');
  const [items, setItems] = useState<PublicInstitution[]>([]);
  const [page, setPage] = useState(0);
  const [lastPage, setLastPage] = useState(true);
  const [total, setTotal] = useState<number | null>(null);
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
      setTotal(result.totalElements);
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
      contentContainerStyle={[s.inside, { paddingTop: insets.top + space.md, paddingBottom: tabSpace }]}
      data={items}
      keyExtractor={(item) => item.publicCode}
      keyboardDismissMode="on-drag"
      keyboardShouldPersistTaps="handled"
      refreshControl={<RefreshControl refreshing={loading && page === 0 && items.length > 0} onRefresh={() => load(words, 0)} tintColor={c.accent} />}
      onEndReached={() => !loading && !lastPage && load(words, page + 1)}
      onEndReachedThreshold={0.5}
      ItemSeparatorComponent={() => <View style={s.gap} />}
      ListHeaderComponent={
        <View style={s.header}>
          <LargeTitle title="Search" />
          <SearchBar value={words} onChangeText={setWords} placeholder="Library, gym, hotel…" />
          <ErrorText message={error} />
          {total !== null && items.length > 0 ? (
            <Eyebrow>{words.trim() ? `${total} match${total === 1 ? '' : 'es'}` : `${total} place${total === 1 ? '' : 's'}`}</Eyebrow>
          ) : null}
          {loading && items.length === 0 ? <SkeletonList rows={5} /> : null}
        </View>
      }
      renderItem={({ item, index }) => (
        <FadeIn index={index % PAGE_SIZE}>
          <PressableScale
            accessibilityLabel={`${item.name}. ${item.itemsInTheBox} items waiting`}
            onPress={() => router.push(`/box/${item.publicCode}`)}
            scaleTo={0.985}
            style={s.place}
          >
            <Image source={placePhoto(item.name)} style={s.placePhoto} contentFit="cover" accessible={false} />
            <View style={s.flex}>
              <Text style={s.placeName} numberOfLines={2}>
                {item.name}
              </Text>
              <Text style={s.placeCount}>
                <Text style={s.placeNumber}>{item.itemsInTheBox}</Text> {item.itemsInTheBox === 1 ? 'item' : 'items'}
              </Text>
            </View>
            <Icon name="chevron" size={13} color={c.textTertiary} />
          </PressableScale>
        </FadeIn>
      )}
      ListEmptyComponent={
        loading ? undefined : (
          <EmptyState
            image={images.poster}
            title={words ? 'No matches' : 'No places yet'}
            message={words ? 'Try part of the name.' : undefined}
            action={<Button label="Scan the poster" icon="scan" kind="secondary" onPress={() => router.push('/scan')} />}
          />
        )
      }
      ListFooterComponent={loading && items.length > 0 ? <View style={s.more}><SkeletonList rows={2} /></View> : undefined}
    />
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  list: { flex: 1, backgroundColor: c.background },
  inside: { paddingHorizontal: space.lg },
  header: { gap: space.lg, marginBottom: space.md },
  gap: { height: space.sm },
  more: { marginTop: space.lg },
  place: { flexDirection: 'row', alignItems: 'center', gap: space.md, paddingVertical: space.xs },
  placePhoto: { width: 72, height: 72, borderRadius: radius.card, backgroundColor: c.field },
  placeName: { ...type.headline, color: c.text },
  placeCount: { ...type.subhead, color: c.textSecondary, marginTop: 2 },
  placeNumber: { fontFamily: type.headline.fontFamily, color: c.selected, fontVariant: ['tabular-nums'] },
}));
