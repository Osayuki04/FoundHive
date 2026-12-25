// One item, as staff see it: the private notebook, the room, and what can happen next.

import { useCallback, useState } from 'react';
import { Alert, Linking, Switch, Text, View } from 'react-native';
import { useFocusEffect, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Desk, ItemStatus, PossibleOwner, StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { HiddenSwitch } from '@/components/HiddenSwitch';
import { Icon, type IconName } from '@/components/Icon';
import { ItemPhoto } from '@/components/ItemCard';
import { Button, Choices, ErrorText, Eyebrow, FadeIn, Field, Loading, Pill, Screen } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function StaffItemScreen() {
  return (
    <NeedsStaff>
      <StaffItemDetail />
    </NeedsStaff>
  );
}

function StaffItemDetail() {
  const s = useStyles();
  const c = useColours();
  const { id } = useLocalSearchParams<{ id: string }>();
  const session = useSession();
  const base = `/api/v1/institutions/${session?.kind === 'staff' ? session.slug : ''}/items/${id}`;
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [item, setItem] = useState<StaffItem | null>(null);
  const [note, setNote] = useState('');
  const [desks, setDesks] = useState<Desk[]>([]);
  const [owners, setOwners] = useState<PossibleOwner[]>([]);
  const [storedAt, setStoredAt] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useFocusEffect(
    useCallback(() => {
      api<StaffItem>(base)
        .then((found) => {
          setItem(found);
          setStoredAt(found.storedAt ?? '');
        })
        .catch((e: ApiError) => setError(e.message));
      api<Desk[]>(`/api/v1/institutions/${slug}/desks`).then(setDesks, () => setDesks([]));
      api<PossibleOwner[]>(`${base}/possible-owners`).then(setOwners, () => setOwners([]));
    }, [base, slug]),
  );

  async function change(body: object, path = '') {
    setBusy(true);
    setError(null);
    try {
      // `version` is the "are you looking at the latest copy?" check. If someone else changed the
      // item a moment ago, the server answers 409 and we show its message.
      const updated = await api<StaffItem>(base + path, { method: path ? 'PUT' : 'PATCH', body: { version: item?.version, ...body } });
      setItem(updated);
      setStoredAt(updated.storedAt ?? '');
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
    <Screen
      footer={
        open ? (
          <>
            <Button label="Given back to the owner" icon="check" busy={busy} onPress={() => confirmClose('RETURNED', 'Given back to the owner?')} />
            {item.status !== 'CLAIMED' ? (
              <Button label="Handed to police" icon="shield" kind="soft" busy={busy} onPress={() => confirmClose('HANDED_TO_POLICE', 'Handed to the police?')} />
            ) : null}
            {item.status === 'OVERDUE' ? (
              <View style={s.pair}>
                <Button label="Donated" kind="secondary" busy={busy} onPress={() => confirmClose('DONATED', 'Mark as donated?')} style={s.flex} />
                <Button label="Thrown away" kind="danger" busy={busy} onPress={() => confirmClose('DISPOSED', 'Mark as thrown away?')} style={s.flex} />
              </View>
            ) : null}
          </>
        ) : undefined
      }
    >
      <ItemPhoto item={item} size={56} style={s.photo} />
      <FadeIn style={s.head}>
        <Pill text={item.overdue ? 'Overdue' : nice(item.status)} tone={item.overdue ? 'danger' : item.status === 'CLAIMED' ? 'highlight' : 'brand'} />
        <Text style={s.title} accessibilityRole="header">
          {item.name}
        </Text>
        {item.description ? <Text style={s.description}>{item.description}</Text> : null}
      </FadeIn>

      <FadeIn index={1} style={s.facts}>
        <Fact icon={item.category} label="Category" value={nice(item.category)} />
        <Fact icon="calendar" label="Found" value={formatDate(item.dateFound)} />
        <Fact icon="history" label="Keep until" value={formatDate(item.dueDate)} danger={item.overdue} />
        <Fact icon="location" label="Where" value={[item.building, item.room].filter(Boolean).join(', ') || 'Not written down'} />
        <Fact
          icon="building"
          label="Kept at"
          value={[desks.find((d) => d.id === item.deskId)?.name, item.storedAt].filter(Boolean).join(', ') || 'Not written down'}
        />
      </FadeIn>

      <FadeIn index={2} style={s.private}>
        <View style={s.privateHead}>
          <Icon name="lock" size={16} color={c.selected} />
          <Text style={s.privateTitle}>Private details</Text>
        </View>
        <Text style={s.privateText}>{item.privateDetails || 'None written down.'}</Text>
        <Text style={s.privateHint}>Never shown to the public. Compare them with what claimants say.</Text>
      </FadeIn>

      {item.photoUrl ? (
        <View style={s.toggle}>
          <View style={s.flex}>
            <Text style={s.toggleTitle}>Show the photo to the public</Text>
            <Text style={s.toggleBody}>{item.photoPublic ? 'Visitors can see it in the box.' : 'Only staff can see it.'}</Text>
          </View>
          <Switch
            value={item.photoPublic}
            disabled={busy}
            onValueChange={() => change({ photoPublic: !item.photoPublic })}
            trackColor={{ true: c.selected, false: c.border }}
            accessibilityLabel="Show the photo to the public"
          />
        </View>
      ) : null}

      {open ? (
        <View style={s.toggle}>
          <View style={s.flex}>
            <HiddenSwitch value={item.hidden} locked={item.category === 'DOCUMENT'} disabled={busy} onChange={(hidden) => change({ hidden })} />
          </View>
        </View>
      ) : null}

      {open ? (
        <View style={s.kept}>
          <Eyebrow>Where it&apos;s kept</Eyebrow>
          {desks.length > 0 ? (
            <Choices options={desks.map((d) => d.id)} value={item.deskId} onChange={(deskId) => (deskId ? change({ deskId }) : undefined)} label={(deskId) => desks.find((d) => d.id === deskId)?.name ?? ''} />
          ) : null}
          <Field label="Spot" optional value={storedAt} onChangeText={setStoredAt} placeholder="Drawer 2" />
          {storedAt.trim() !== (item.storedAt ?? '') ? <Button label="Save spot" kind="secondary" busy={busy} onPress={() => change({ storedAt: storedAt.trim() })} /> : null}
        </View>
      ) : null}

      {open && owners.length > 0 ? (
        <View style={s.kept}>
          <Eyebrow>{owners.length === 1 ? 'Possible owner' : `${owners.length} possible owners`}</Eyebrow>
          {owners.map((owner) => (
            <View key={owner.id} style={s.owner}>
              <Text style={s.ownerText}>{owner.description}</Text>
              <Text style={s.ownerMeta}>
                Lost {formatDate(owner.dateLost)}
                {owner.whereLost ? ` · ${owner.whereLost}` : ''}
              </Text>
              {owner.email ? (
                <Button label={owner.email} icon="mail" kind="plain" compact onPress={() => Linking.openURL(`mailto:${owner.email}?subject=${encodeURIComponent(item.name)}`)} />
              ) : null}
            </View>
          ))}
        </View>
      ) : null}

      {item.statusNote ? <Text style={s.statusNote}>Note: {item.statusNote}</Text> : null}
      {open ? <Field label="Note" optional value={note} onChangeText={setNote} placeholder="Given back to its owner at the desk" /> : null}
      <ErrorText message={error} />
    </Screen>
  );
}

function Fact({ icon, label, value, danger }: { icon: IconName; label: string; value: string; danger?: boolean }) {
  const s = useStyles();
  const c = useColours();
  return (
    <View style={s.fact} accessible accessibilityLabel={`${label}: ${value}`}>
      <Icon name={icon} size={16} color={danger ? c.danger : c.selected} />
      <Text style={s.factLabel}>{label}</Text>
      <Text style={[s.factValue, danger && { color: c.danger }]} numberOfLines={2}>
        {value}
      </Text>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  pair: { flexDirection: 'row', gap: space.sm },
  kept: { gap: space.md },
  owner: { gap: 4, padding: space.lg, borderRadius: radius.md, backgroundColor: c.card, borderWidth: 1, borderColor: c.border, alignItems: 'flex-start' },
  ownerText: { ...type.body, color: c.text },
  ownerMeta: { ...type.footnote, color: c.textSecondary },
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: radius.tile },
  head: { gap: space.sm },
  title: { ...type.title1, color: c.text },
  description: { ...type.body, color: c.textSecondary },
  facts: { flexDirection: 'row', flexWrap: 'wrap', gap: space.sm },
  fact: { width: '48.5%', padding: space.md, gap: 2, borderRadius: radius.card, backgroundColor: c.field },
  factLabel: { ...type.footnote, color: c.textSecondary, marginTop: space.xs },
  factValue: { ...type.headline, fontSize: 15, color: c.text },
  private: { gap: space.sm, padding: space.lg, borderRadius: radius.tile, borderWidth: 1.5, borderColor: c.selected, borderStyle: 'dashed' },
  privateHead: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  privateTitle: { ...type.headline, color: c.selected },
  privateText: { ...type.body, color: c.text },
  privateHint: { ...type.footnote, color: c.textSecondary },
  toggle: { flexDirection: 'row', alignItems: 'center', gap: space.md, padding: space.lg, borderRadius: radius.md, borderWidth: 1, borderColor: c.border },
  toggleTitle: { ...type.headline, fontSize: 15, color: c.text },
  toggleBody: { ...type.footnote, color: c.textSecondary },
  statusNote: { ...type.subhead, color: c.textSecondary },
}));
