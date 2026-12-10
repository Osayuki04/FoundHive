// Lesson 17: one item, as staff see it: the private notebook, the room, and what can happen next.

import { useCallback, useState } from 'react';
import { Alert, Image, StyleSheet } from 'react-native';
import { useFocusEffect, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ItemStatus, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Body, Button, Card, ErrorText, Field, Heading, Loading, Pill, Row, Screen, Section, Title } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';

export default function StaffItemScreen() {
  return (
    <NeedsStaff>
      <StaffItemDetail />
    </NeedsStaff>
  );
}

function StaffItemDetail() {
  const { id } = useLocalSearchParams<{ id: string }>();
  const session = useSession();
  const base = `/api/v1/institutions/${session?.kind === 'staff' ? session.slug : ''}/items/${id}`;
  const [item, setItem] = useState<StaffItem | null>(null);
  const [note, setNote] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useFocusEffect(
    useCallback(() => {
      api<StaffItem>(base).then(setItem).catch((e: ApiError) => setError(e.message));
    }, [base]),
  );

  async function change(body: object, path = '') {
    setBusy(true);
    setError(null);
    try {
      // `version` is lesson 8's "are you looking at the latest copy?" check. If someone else changed
      // the item a moment ago, the server answers 409 and we show its message.
      setItem(await api<StaffItem>(base + path, { method: path ? 'PUT' : 'PATCH', body: { version: item?.version, ...body } }));
      setNote('');
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Something went wrong.');
    } finally {
      setBusy(false);
    }
  }

  const close = (status: ItemStatus) => change({ status, note: note.trim() || null }, '/status');

  // Closing an item can't be undone, so ask first.
  function confirmClose(status: ItemStatus, title: string) {
    Alert.alert(title, 'The item leaves the box and the public can no longer see it.', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Confirm', style: status === 'DISPOSED' ? 'destructive' : 'default', onPress: () => close(status) },
    ]);
  }

  if (!item) {
    return error ? (
      <Screen grouped>
        <ErrorText message={error} />
      </Screen>
    ) : (
      <Loading />
    );
  }
  const open = item.status === 'HELD' || item.status === 'OVERDUE' || item.status === 'CLAIMED';
  return (
    <Screen grouped>
      {item.photoUrl ? <Image source={{ uri: item.photoUrl }} style={styles.photo} /> : null}
      <Title>{item.name}</Title>
      <Pill text={nice(item.status)} tone={item.overdue ? 'danger' : 'brand'} />
      {item.description ? <Body>{item.description}</Body> : null}
      <Section>
        <Row icon={item.category} title="Category" value={nice(item.category)} />
        <Row icon="calendar" title="Found" value={formatDate(item.dateFound)} />
        <Row icon="history" title="Keep until" value={formatDate(item.dueDate)} />
        <Row icon="location" title="Where" value={[item.building, item.room].filter(Boolean).join(', ') || 'Not written down'} />
      </Section>
      <Card>
        <Heading>Private details</Heading>
        <Body muted>Never shown to the public. Compare them with what claimants say.</Body>
        <Body>{item.privateDetails || 'None written down.'}</Body>
      </Card>
      {item.statusNote ? <Body muted>Note: {item.statusNote}</Body> : null}

      {item.photoUrl ? (
        <Button
          label={item.photoPublic ? 'Hide the photo from the public' : 'Show the photo to the public'}
          kind="secondary"
          busy={busy}
          onPress={() => change({ photoPublic: !item.photoPublic })}
        />
      ) : null}

      {open ? (
        <>
          <Field label="Note (optional)" value={note} onChangeText={setNote} placeholder="Given back to its owner at the desk" />
          <Button label="Given back to the owner" icon="check" busy={busy} onPress={() => confirmClose('RETURNED', 'Given back to the owner?')} />
          {item.status === 'OVERDUE' ? (
            <>
              <Button label="Donated" kind="secondary" busy={busy} onPress={() => confirmClose('DONATED', 'Mark as donated?')} />
              <Button label="Thrown away" kind="danger" busy={busy} onPress={() => confirmClose('DISPOSED', 'Mark as thrown away?')} />
            </>
          ) : null}
        </>
      ) : null}
      <ErrorText message={error} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: 21 },
});
