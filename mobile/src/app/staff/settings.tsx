// Settings for the business: the QR poster to print, the business name, the team and the desks.
// Everyone on the team can see this screen; only owners can change things (the server checks too).

import { useCallback, useState } from 'react';
import { Alert, Text, View } from 'react-native';
import { Image } from 'expo-image';
import { useFocusEffect } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { Desk, Invitation, Me, StaffMember } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { getSession, setSession } from '@/auth/session';
import { Button, ErrorText, Field, Loading, Pill, Row, Screen, Section, Segmented } from '@/components/ui';
import { authHeaders, posterUrl, sharePoster } from '@/lib/poster';
import { radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Role = 'OWNER' | 'STAFF';
const ROLES: Role[] = ['STAFF', 'OWNER'];
const roleLabel = (role: Role) => (role === 'OWNER' ? 'Owner' : 'Staff');

export default function SettingsScreen() {
  return (
    <NeedsStaff>
      <Settings />
    </NeedsStaff>
  );
}

function message(e: unknown): string {
  return e instanceof ApiError ? e.message : e instanceof Error ? e.message : 'Something went wrong.';
}

function Settings() {
  const s = useStyles();
  const [me, setMe] = useState<Me | null>(null);
  const [staff, setStaff] = useState<StaffMember[]>([]);
  const [invites, setInvites] = useState<Invitation[]>([]);
  const [desks, setDesks] = useState<Desk[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState<string | null>(null);

  const [name, setName] = useState('');
  const [inviteEmail, setInviteEmail] = useState('');
  const [inviteRole, setInviteRole] = useState<Role>('STAFF');
  const [deskName, setDeskName] = useState('');
  const [deskHours, setDeskHours] = useState('');
  // Field errors belong to the form that was sent: the name and desk forms both have a "name".
  const [errors, setErrors] = useState<{ form: string; fields: Record<string, string> }>({ form: '', fields: {} });
  const fieldError = (form: string, field: string) => (errors.form === form ? errors.fields[field] : undefined);

  const load = useCallback(async () => {
    setError(null);
    try {
      // /auth/me first: it also swaps an old token for a new one, so the poster image loads.
      const who = await api<Me>('/api/v1/auth/me');
      setMe(who);
      setName(who.institution.name);
      const base = `/api/v1/institutions/${who.institution.slug}`;
      const [team, places] = await Promise.all([api<StaffMember[]>(`${base}/staff`), api<Desk[]>(`${base}/desks`)]);
      setStaff(team);
      setDesks(places);
      setInvites(who.role === 'OWNER' ? (await api<Invitation[]>(`${base}/invitations`)).filter((i) => i.pending) : []);
    } catch (e) {
      setError(message(e));
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load]),
  );

  if (!me) {
    return error ? (
      <Screen>
        <ErrorText message={error} />
        <Button label="Try again" onPress={load} />
      </Screen>
    ) : (
      <Loading />
    );
  }

  const owner = me.role === 'OWNER';
  const base = `/api/v1/institutions/${me.institution.slug}`;

  /** Run one change, show its error, then reload everything. */
  async function run(key: string, change: () => Promise<unknown>) {
    setBusy(key);
    setError(null);
    setErrors({ form: '', fields: {} });
    try {
      await change();
      await load();
      return true;
    } catch (e) {
      if (e instanceof ApiError && Object.keys(e.fieldErrors).length) setErrors({ form: key, fields: e.fieldErrors });
      else setError(message(e));
      return false;
    } finally {
      setBusy(null);
    }
  }

  const rename = () =>
    run('name', async () => {
      const updated = await api<Me['institution']>(base, { method: 'PATCH', body: { name: name.trim() } });
      const session = getSession();
      if (session?.kind === 'staff') await setSession({ ...session, institutionName: updated.name });
    });

  const invite = async () => {
    if (await run('invite', () => api(`${base}/invitations`, { method: 'POST', body: { email: inviteEmail.trim(), role: inviteRole } }))) {
      setInviteEmail('');
    }
  };

  const addDesk = async () => {
    const ok = await run('desk', () =>
      api(`${base}/desks`, { method: 'POST', body: { name: deskName.trim(), openingHours: deskHours.trim() || null } }),
    );
    if (ok) {
      setDeskName('');
      setDeskHours('');
    }
  };

  const manage = (person: StaffMember) => {
    const other: Role = person.role === 'OWNER' ? 'STAFF' : 'OWNER';
    Alert.alert(person.displayName, person.email, [
      { text: `Make ${roleLabel(other).toLowerCase()}`, onPress: () => run(person.id, () => api(`${base}/staff/${person.id}/role`, { method: 'PUT', body: { role: other } })) },
      {
        text: 'Remove from team',
        style: 'destructive',
        onPress: () => run(person.id, () => api(`${base}/staff/${person.id}`, { method: 'DELETE' })),
      },
      { text: 'Cancel', style: 'cancel' },
    ]);
  };

  const newCode = () =>
    Alert.alert('Make a new QR code?', 'The old poster stops working. Print the new one straight away.', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Make new code', style: 'destructive', onPress: () => run('code', () => api(`${base}/public-code`, { method: 'POST' })) },
    ]);

  return (
    <Screen grouped>
      <ErrorText message={error} />

      <Section title="Your QR poster" footer="Put it where people ask about lost things. Scanning it opens your box in the app.">
        <View style={s.poster}>
          <Image
            key={me.institution.publicCode}
            source={{ uri: posterUrl(me.institution.slug), headers: authHeaders() }}
            style={s.posterImage}
            contentFit="contain"
            accessibilityLabel={`QR poster for ${me.institution.name}`}
          />
          <Text style={s.code}>Box code {me.institution.publicCode}</Text>
          <Button label="Print or share" icon="share" busy={busy === 'poster'} onPress={() => run('poster', () => sharePoster(me.institution.slug))} />
          {owner ? <Button label="Make a new code" kind="plain" busy={busy === 'code'} onPress={newCode} /> : null}
        </View>
      </Section>

      <Section title="Business">
        {owner ? (
          <View style={s.form}>
            <Field label="Name" value={name} onChangeText={setName} error={fieldError('name', 'name')} />
            <Button label="Save name" kind="secondary" busy={busy === 'name'} disabled={!name.trim() || name.trim() === me.institution.name} onPress={rename} />
          </View>
        ) : (
          <Row title={me.institution.name} subtitle="Only an owner can change the name" icon="building" noChevron />
        )}
      </Section>

      <Section title="Team">
        {staff.map((person) => (
          <Row
            key={person.id}
            title={person.id === me.id ? `${person.displayName} (you)` : person.displayName}
            subtitle={person.email}
            icon="person"
            right={<Pill text={roleLabel(person.role)} tone={person.role === 'OWNER' ? 'brand' : 'muted'} />}
            onPress={owner && person.id !== me.id ? () => manage(person) : undefined}
            noChevron={!owner || person.id === me.id}
          />
        ))}
        {invites.map((i) => (
          <Row key={i.id} title={i.email} subtitle="Invited, not joined yet" icon="mail" right={<Pill text={roleLabel(i.role)} />} noChevron />
        ))}
      </Section>

      {owner ? (
        <Section title="Invite someone" footer="They get an email with a code to paste in the app.">
          <View style={s.form}>
            <Field label="Their email" value={inviteEmail} onChangeText={setInviteEmail} keyboardType="email-address" autoCapitalize="none" error={fieldError('invite', 'email')} />
            <Segmented options={ROLES} value={inviteRole} onChange={setInviteRole} label={roleLabel} />
            <Button label="Send invite" icon="mail" busy={busy === 'invite'} disabled={!inviteEmail.trim()} onPress={invite} />
          </View>
        </Section>
      ) : null}

      <Section title="Desks" footer="Where people pick up their things.">
        {desks.map((desk) => (
          <Row key={desk.id} title={desk.name} subtitle={desk.openingHours ?? undefined} icon="location" noChevron />
        ))}
        {owner ? (
          <View style={s.form}>
            <Field label="Desk name" value={deskName} onChangeText={setDeskName} placeholder="Front counter" error={fieldError('desk', 'name')} />
            <Field label="Opening hours" optional value={deskHours} onChangeText={setDeskHours} placeholder="Mon–Sat 8am–6pm" error={fieldError('desk', 'openingHours')} />
            <Button label="Add desk" kind="secondary" busy={busy === 'desk'} disabled={!deskName.trim()} onPress={addDesk} />
          </View>
        ) : desks.length === 0 ? (
          <Row title="No desks yet" icon="location" noChevron />
        ) : null}
      </Section>
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  poster: { padding: space.lg, gap: space.md, alignItems: 'stretch' },
  posterImage: { width: '100%', aspectRatio: 0.71, borderRadius: radius.card, backgroundColor: c.field },
  code: { ...type.subhead, color: c.textSecondary, textAlign: 'center', fontVariant: ['tabular-nums'] },
  form: { padding: space.lg, gap: space.md },
}));
