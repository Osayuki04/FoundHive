// Lesson 15: inside one institution's box. Search, filter by category, and load more as you scroll.

import { useCallback, useEffect, useState } from 'react';
import { FlatList, RefreshControl, StyleSheet, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type Page, type PublicBox, type PublicItem } from '@/api/types';
import { ItemCard } from '@/components/ItemCard';
import { Body, Button, Choices, ErrorText, Field, Loading, Title } from '@/components/ui';
import { nice } from '@/lib/format';

export default function Box() {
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

  const load = useCallback(
    async (pageNumber: number) => {
      setLoading(true);
      setError(null);
      try {
        const query = new URLSearchParams({ page: String(pageNumber), size: '20' });
        if (words.trim()) query.set('q', words.trim());
        if (category) query.set('category', category);
        const result = await api<Page<PublicItem>>(`${base}/items?${query}`, { auth: false });
        // Page 0 replaces the list; later pages are added to the end.
        setItems((before) => (pageNumber === 0 ? result.content : [...before, ...result.content]));
        setPage(pageNumber);
        setLastPage(pageNumber + 1 >= result.totalPages);
      } catch (e) {
        setError(e instanceof ApiError ? e.message : 'Something went wrong.');
      } finally {
        setLoading(false);
      }
    },
    [base, words, category],
  );

  useEffect(() => {
    api<PublicBox>(base, { auth: false }).then(setBox).catch((e: ApiError) => setError(e.message));
  }, [base]);

  // Search again whenever the category changes (typing waits for the Search button).
  useEffect(() => {
    load(0);
  }, [category]); // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <FlatList
      style={styles.list}
      contentContainerStyle={styles.inside}
      data={items}
      keyExtractor={(item) => item.id}
      refreshControl={<RefreshControl refreshing={loading && page === 0} onRefresh={() => load(0)} />}
      onEndReached={() => !loading && !lastPage && load(page + 1)}
      onEndReachedThreshold={0.5}
      ListHeaderComponent={
        <View style={styles.header}>
          <Title>{box?.institutionName ?? ' '}</Title>
          {box ? <Body muted>{box.itemsInTheBox} item(s) waiting to be collected</Body> : null}
          <Field
            label="Search"
            value={words}
            onChangeText={setWords}
            placeholder="wallet, umbrella, keys..."
            returnKeyType="search"
            onSubmitEditing={() => load(0)}
          />
          <Choices options={CATEGORIES} value={category} onChange={setCategory} label={nice} />
          <ErrorText message={error} />
        </View>
      }
      renderItem={({ item }) => (
        <ItemCard item={item} onPress={() => router.push(`/box/${code}/item/${item.id}`)} />
      )}
      ListEmptyComponent={
        loading ? (
          <Loading />
        ) : (
          <View style={styles.header}>
            <Body muted>Nothing matches. If you lost something here, tell the desk and we'll let you know if it turns up.</Body>
            <Button label="Report something lost" onPress={() => router.push(`/box/${code}/report`)} />
          </View>
        )
      }
      ListFooterComponent={
        items.length > 0 ? (
          <Button label="Not here? Report it lost" kind="secondary" onPress={() => router.push(`/box/${code}/report`)} />
        ) : undefined
      }
    />
  );
}

const styles = StyleSheet.create({
  list: { flex: 1, backgroundColor: '#F6F8FA' },
  inside: { padding: 16, gap: 12, paddingBottom: 48 },
  header: { gap: 12 },
});
