// "I found something here" reports from customers. Each one becomes an item in the box ("Add to box"
// opens the add form filled in, and saving marks the report logged) or is dismissed.

import { useCallback, useState } from 'react';
import { Alert, FlatList, RefreshControl, Text, View } from 'react-native';
import { router, useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { FoundReport, Page } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Icon } from '@/components/Icon';
import { Button, Card, EmptyState, ErrorText, Pill, SkeletonList } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { images } from '@/lib/images';
import { space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function FoundReportsScreen() {
  return (
    <NeedsStaff>
      <FoundReports />
    </NeedsStaff>
  );
}

function FoundReports() {
  const s = useStyles();
  const c = useColours();
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const base = `/api/v1/institutions/${slug}/found-reports`;
  const [reports, setReports] = useState<FoundReport[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setReports((await api<Page<FoundReport>>(`${base}?size=100`)).content);
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setLoading(false);
    }
  }, [base]);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  const addToBox = (r: FoundReport) =>
    router.push({
      pathname: '/staff/add-item',
      params: { report: r.id, category: r.category, description: r.description, where: r.whereFound ?? '', date: r.dateFound },
    });

  const dismiss = (r: FoundReport) =>
    Alert.alert('Dismiss this report?', 'Use this for duplicates, or if the thing never turned up.', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Dismiss',
        style: 'destructive',
        onPress: async () => {
          setBusy(r.id);
          try {
            await api(`${base}/${r.id}/close`, { method: 'POST', body: { outcome: 'DISMISSED' } });
            await load();
          } catch (e) {
            setError(e instanceof ApiError ? e.message : 'Something went wrong.');
          } finally {
            setBusy(null);
          }
        },
      },
    ]);

  return (
    <FlatList
      style={s.screen}
      contentContainerStyle={s.inside}
      data={reports ?? []}
      keyExtractor={(r) => r.id}
      refreshControl={<RefreshControl refreshing={loading && reports !== null} onRefresh={load} tintColor={c.accent} />}
      ListHeaderComponent={
        <View style={s.header}>
          <ErrorText message={error} />
          {reports === null && loading ? <SkeletonList rows={3} /> : null}
        </View>
      }
      ItemSeparatorComponent={() => <View style={s.gap} />}
      renderItem={({ item: r }) => (
        <Card>
          <View style={s.card}>
            <View style={s.top}>
              <View style={s.icon}>
                <Icon name={r.category} size={18} color={c.link} />
              </View>
              <Text style={s.category}>{nice(r.category)}</Text>
              <Pill text={r.handedIn ? 'Handed in' : 'Finder has it'} tone={r.handedIn ? 'good' : 'highlight'} />
            </View>
            <Text style={s.description}>{r.description}</Text>
            <Text style={s.meta}>
              {formatDate(r.dateFound)}
              {r.whereFound ? ` · ${r.whereFound}` : ''}
            </Text>
            {r.email ? <Text style={s.meta}>{r.email}</Text> : null}
            <View style={s.actions}>
              <Button label="Add to box" icon="add" compact onPress={() => addToBox(r)} />
              <Button label="Dismiss" kind="plain" compact busy={busy === r.id} onPress={() => dismiss(r)} />
            </View>
          </View>
        </Card>
      )}
      ListEmptyComponent={
        reports === null ? undefined : <EmptyState image={images.shelf} title="No found reports" message="Customers can tell you about things they find." />
      }
    />
  );
}

const useStyles = makeStyles((c) => ({
  screen: { flex: 1, backgroundColor: c.background },
  inside: { padding: space.lg, paddingBottom: space.xxl },
  header: { gap: space.md },
  gap: { height: space.md },
  card: { gap: space.sm },
  top: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  icon: { width: 32, height: 32, borderRadius: 16, backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center' },
  category: { ...type.headline, color: c.text, flex: 1 },
  description: { ...type.body, color: c.text },
  meta: { ...type.footnote, color: c.textSecondary },
  actions: { flexDirection: 'row', gap: space.sm, marginTop: space.sm },
}));
