// Lesson 17: one item, as staff see it: the private notebook, the room, and what can happen next.

import { useCallback, useState } from 'react';
import { Image, StyleSheet } from 'react-native';
import { useFocusEffect, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { ItemStatus, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Body, Button, Card, ErrorText, Field, Loading, Pill, Screen, Title } from '@/components/ui';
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

  if (!item) {
    return error ? (
      <Screen>
        <ErrorText message={error} />
      </Screen>
    ) : (
      <Loading />
    );
  }
  const open = item.status === 'HELD' || item.status === 'OVERDUE' || item.status === 'CLAIMED';
  return (
    <Screen>
      {item.photoUrl ? <Image source={{ uri: item.photoUrl }} style={styles.photo} /> : null}
      <Title>{item.name}</Title>
      <Pill text={nice(item.status)} tone={item.overdue ? 'danger' : 'brand'} />
      <Body muted>
        {nice(item.category)} · found {formatDate(item.dateFound)} · keep until {formatDate(item.dueDate)}
      </Body>
      <Body>
        {[item.building, item.room].filter(Boolean).join(', ') || 'No location written down'}
      </Body>
      {item.description ? <Body>{item.description}</Body> : null}
      <Card>
        <Body muted>Private details (never shown to the public)</Body>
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
          <Button label="Given back to the owner" busy={busy} onPress={() => close('RETURNED')} />
          {item.status === 'OVERDUE' ? (
            <>
              <Button label="Donated" kind="secondary" busy={busy} onPress={() => close('DONATED')} />
              <Button label="Thrown away" kind="danger" busy={busy} onPress={() => close('DISPOSED')} />
            </>
          ) : null}
        </>
      ) : null}
      <ErrorText message={error} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: 12 },
});
