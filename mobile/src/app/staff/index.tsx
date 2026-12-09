// Lesson 17: the desk's home screen: the desk's jobs, then the items in the box, newest first.

import { useCallback, useState } from 'react';
import { FlatList, RefreshControl, View } from 'react-native';
import { router, Stack, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ItemStatus, Page, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { ItemCard } from '@/components/ItemCard';
import { Choices, EmptyState, ErrorText, Pill, Row, Section, SkeletonList } from '@/components/ui';
import { nice } from '@/lib/format';
import { space, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const STATUSES: ItemStatus[] = ['HELD', 'OVERDUE', 'CLAIMED', 'RETURNED', 'DONATED', 'DISPOSED'];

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
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [status, setStatus] = useState<ItemStatus | null>(null);
  const [items, setItems] = useState<StaffItem[] | null>(null);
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
    <>
      <Stack.Screen options={{ title: session?.kind === 'staff' ? session.institutionName : 'Staff desk' }} />
      <FlatList
        style={s.list}
        contentContainerStyle={s.inside}
        contentInsetAdjustmentBehavior="automatic"
        data={items ?? []}
        keyExtractor={(item) => item.id}
        refreshControl={<RefreshControl refreshing={loading && items !== null} onRefresh={load} tintColor={c.accent} />}
        ListHeaderComponent={
          <View style={s.header}>
            <Section>
              <Row icon="add" title="Add a found item" subtitle="Photo, description, where it was found" onPress={() => router.push('/staff/add-item')} />
              <Row icon="claims" iconTint={c.primary} title="Claims" subtitle="Check who says it's theirs" onPress={() => router.push('/staff/claims')} />
              <Row icon="handover" iconTint={c.highlight} title="Hand over an item" subtitle="Check the pickup code and ID" onPress={() => router.push('/staff/pickup')} />
            </Section>
            <Choices options={STATUSES} value={status} onChange={setStatus} label={nice} allLabel="All items" />
            <ErrorText message={error} />
            {items === null && loading ? <SkeletonList rows={4} /> : null}
          </View>
        }
        renderItem={({ item }) => (
          <ItemCard
            item={item}
            onPress={() => router.push(`/staff/item/${item.id}`)}
            footer={<Pill text={item.overdue ? 'Overdue' : nice(item.status)} tone={item.overdue ? 'danger' : 'brand'} />}
          />
        )}
        ListEmptyComponent={
          items === null ? undefined : (
            <EmptyState icon="activity" title="No items here" message={status ? `Nothing is ${nice(status).toLowerCase()} right now.` : 'Add the first found item.'} />
          )
        }
      />
    </>
  );
}

const useStyles = makeStyles((c) => ({
  list: { flex: 1, backgroundColor: c.grouped },
  inside: { padding: space.lg, gap: space.md, paddingBottom: space.xxl * 2 },
  header: { gap: space.md },
}));
