// Lesson 17: the desk's home screen: the items in the box, newest first, plus the desk's jobs.

import { useCallback, useState } from 'react';
import { FlatList, RefreshControl, StyleSheet, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ItemStatus, Page, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { signOut } from '@/auth/signOut';
import { ItemCard } from '@/components/ItemCard';
import { Body, Button, Choices, ErrorText, Pill, Title } from '@/components/ui';
import { nice } from '@/lib/format';

const STATUSES: ItemStatus[] = ['HELD', 'OVERDUE', 'CLAIMED', 'RETURNED', 'DONATED', 'DISPOSED'];

export default function StaffHomeScreen() {
  return (
    <NeedsStaff>
      <StaffHome />
    </NeedsStaff>
  );
}

function StaffHome() {
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [status, setStatus] = useState<ItemStatus | null>(null);
  const [items, setItems] = useState<StaffItem[]>([]);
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
  }, [slug, status]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  return (
    <FlatList
      style={styles.list}
      contentContainerStyle={styles.inside}
      data={items}
      keyExtractor={(item) => item.id}
      refreshControl={<RefreshControl refreshing={loading} onRefresh={load} />}
      ListHeaderComponent={
        <View style={styles.header}>
          <Title>{session?.kind === 'staff' ? session.institutionName : ''}</Title>
          <Button label="Add a found item" onPress={() => router.push('/staff/add-item')} />
          <View style={styles.row}>
            <View style={styles.half}>
              <Button label="Claims" kind="secondary" onPress={() => router.push('/staff/claims')} />
            </View>
            <View style={styles.half}>
              <Button label="Hand over" kind="secondary" onPress={() => router.push('/staff/pickup')} />
            </View>
          </View>
          <Choices options={STATUSES} value={status} onChange={setStatus} label={nice} />
          <ErrorText message={error} />
        </View>
      }
      renderItem={({ item }) => (
        <ItemCard
          item={item}
          onPress={() => router.push(`/staff/item/${item.id}`)}
          footer={<Pill text={nice(item.status)} tone={item.overdue ? 'danger' : 'brand'} />}
        />
      )}
      ListEmptyComponent={loading ? undefined : <Body muted>No items here.</Body>}
      ListFooterComponent={
        <Button
          label="Sign out"
          kind="secondary"
          onPress={async () => {
            await signOut();
            router.replace('/');
          }}
        />
      }
    />
  );
}

const styles = StyleSheet.create({
  list: { flex: 1, backgroundColor: '#F6F8FA' },
  inside: { padding: 16, gap: 12, paddingBottom: 48 },
  header: { gap: 12 },
  row: { flexDirection: 'row', gap: 12 },
  half: { flex: 1 },
});
