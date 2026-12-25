// Someone hands something in. Staff take a photo, say what it is, done. Two requests, like the API:
// first the item, then its photo. Opened from a found report, the form starts filled in, and saving
// marks that report as logged.

import { useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { Image } from 'expo-image';
import * as ImagePicker from 'expo-image-picker';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type Desk, type StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { HiddenSwitch } from '@/components/HiddenSwitch';
import { Icon } from '@/components/Icon';
import { Button, Caption, Choices, ErrorText, Eyebrow, Field, PressableScale, Screen } from '@/components/ui';
import { nice, today } from '@/lib/format';
import { brand, radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function AddItemScreen() {
  return (
    <NeedsStaff>
      <AddItem />
    </NeedsStaff>
  );
}

function AddItem() {
  const s = useStyles();
  const c = useColours();
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  // Filled in when staff open this from a found report.
  const from = useLocalSearchParams<{ report?: string; category?: string; description?: string; where?: string; date?: string }>();
  const [category, setCategory] = useState<Category | null>(
    from.category && (CATEGORIES as readonly string[]).includes(from.category) ? (from.category as Category) : null,
  );
  const [name, setName] = useState('');
  const [description, setDescription] = useState(from.description ?? '');
  const [privateDetails, setPrivateDetails] = useState('');
  const [building, setBuilding] = useState(from.where ?? '');
  const [room, setRoom] = useState('');
  const [dateFound, setDateFound] = useState(from.date ?? today());
  const [hidden, setHidden] = useState(false);
  const [desks, setDesks] = useState<Desk[]>([]);
  const [deskId, setDeskId] = useState<string | null>(null);
  const [storedAt, setStoredAt] = useState('');

  // The desks, to say where it's kept. With only one desk, that's where it goes.
  useEffect(() => {
    api<Desk[]>(`/api/v1/institutions/${slug}/desks`).then(
      (found) => {
        setDesks(found);
        if (found.length === 1) setDeskId(found[0].id);
      },
      () => setDesks([]),
    );
  }, [slug]);
  const [photo, setPhoto] = useState<ImagePicker.ImagePickerAsset | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  async function takePhoto(fromCamera: boolean) {
    const permission = fromCamera
      ? await ImagePicker.requestCameraPermissionsAsync()
      : await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      setError('FoundHive needs permission to add a photo.');
      return;
    }
    // quality 0.7 and a crop keep the upload well under the server's 5 MB limit.
    const options: ImagePicker.ImagePickerOptions = { mediaTypes: ['images'], quality: 0.7, allowsEditing: true, aspect: [4, 3] };
    const result = fromCamera ? await ImagePicker.launchCameraAsync(options) : await ImagePicker.launchImageLibraryAsync(options);
    if (!result.canceled) {
      setPhoto(result.assets[0]);
    }
  }

  async function save() {
    setBusy(true);
    setError(null);
    setFieldErrors({});
    try {
      const item = await api<StaffItem>(`/api/v1/institutions/${slug}/items`, {
        method: 'POST',
        body: {
          category,
          name: name.trim(),
          description: description.trim() || null,
          privateDetails: privateDetails.trim() || null,
          building: building.trim() || null,
          room: room.trim() || null,
          dateFound,
          hidden: category === 'DOCUMENT' || hidden,
          deskId,
          storedAt: storedAt.trim() || null,
        },
      });
      if (from.report) {
        // The found report is done: its thing is in the box now. If this fails the item is still saved.
        await api(`/api/v1/institutions/${slug}/found-reports/${from.report}/close`, { method: 'POST', body: { outcome: 'LOGGED' } }).catch(() => undefined);
      }
      if (photo) {
        // A photo travels as "multipart/form-data", like an HTML <input type="file"> form.
        const form = new FormData();
        form.append('photo', { uri: photo.uri, name: 'photo.jpg', type: photo.mimeType ?? 'image/jpeg' } as unknown as Blob);
        await api(`/api/v1/institutions/${slug}/items/${item.id}/photo`, { method: 'POST', body: form });
      }
      router.replace(`/staff/item/${item.id}`);
    } catch (e) {
      if (e instanceof ApiError) {
        setError(e.message);
        setFieldErrors(e.fieldErrors);
      }
    } finally {
      setBusy(false);
    }
  }

  return (
    <Screen footer={<Button label="Save item" icon="check" onPress={save} busy={busy} />}>
      {photo ? (
        <View>
          <Image source={{ uri: photo.uri }} style={s.photo} contentFit="cover" accessibilityLabel="The photo you took" />
          <View style={s.photoActions}>
            <Button label="Retake" icon="camera" kind="soft" compact onPress={() => takePhoto(true)} />
            <Button label="Library" icon="photo" kind="soft" compact onPress={() => takePhoto(false)} />
          </View>
        </View>
      ) : (
        <View style={s.slots}>
          <PressableScale accessibilityLabel="Take a photo" onPress={() => takePhoto(true)} style={[s.slot, s.slotMain]}>
            <Icon name="camera" size={28} color={brand.onCyan} />
            <Text style={s.slotMainText}>Take a photo</Text>
          </PressableScale>
          <PressableScale accessibilityLabel="Choose from library" onPress={() => takePhoto(false)} style={s.slot}>
            <Icon name="photo" size={24} color={c.selected} />
            <Text style={s.slotText}>Library</Text>
          </PressableScale>
        </View>
      )}

      <View style={s.group}>
        <Eyebrow>What is it</Eyebrow>
        <Choices options={CATEGORIES} value={category} onChange={setCategory} label={nice} icon={(cat) => cat} />
        {fieldErrors.category ? <Caption danger>{fieldErrors.category}</Caption> : null}
        <Field label="Name" value={name} onChangeText={setName} placeholder="Black umbrella" error={fieldErrors.name} />
        <Field label="Description" hint="The public see this." optional value={description} onChangeText={setDescription} multiline error={fieldErrors.description} />
      </View>

      <View style={s.private}>
        <View style={s.privateHead}>
          <Icon name="lock" size={16} color={c.selected} />
          <Text style={s.privateTitle}>Only staff see this</Text>
        </View>
        <Field
          label="Private details"
          hint="Compare these with what claimants say."
          value={privateDetails}
          onChangeText={setPrivateDetails}
          multiline
          placeholder="What’s inside, marks, serial number…"
          error={fieldErrors.privateDetails}
        />
        <HiddenSwitch value={hidden} onChange={setHidden} locked={category === 'DOCUMENT'} />
      </View>

      <View style={s.group}>
        <Eyebrow>Where and when</Eyebrow>
        <View style={s.pair}>
          <View style={s.flex}>
            <Field label="Building" value={building} onChangeText={setBuilding} error={fieldErrors.building} />
          </View>
          <View style={s.flex}>
            <Field label="Room" value={room} onChangeText={setRoom} error={fieldErrors.room} />
          </View>
        </View>
        <Field label="Date found" hint="Year-month-day, like 2026-12-01" value={dateFound} onChangeText={setDateFound} error={fieldErrors.dateFound} />
      </View>

      <View style={s.group}>
        <Eyebrow>Where it&apos;s kept</Eyebrow>
        {desks.length > 1 ? (
          <Choices options={desks.map((d) => d.id)} value={deskId} onChange={setDeskId} label={(id) => desks.find((d) => d.id === id)?.name ?? ''} />
        ) : null}
        <Field label="Spot" optional value={storedAt} onChangeText={setStoredAt} placeholder="Drawer 2" error={fieldErrors.storedAt} />
      </View>
      <ErrorText message={error} />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  flex: { flex: 1 },
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: radius.tile },
  photoActions: { position: 'absolute', right: space.md, bottom: space.md, flexDirection: 'row', gap: space.sm },
  slots: { flexDirection: 'row', gap: space.md, height: 150 },
  slot: { flex: 1, borderRadius: radius.tile, backgroundColor: c.field, alignItems: 'center', justifyContent: 'center', gap: space.sm },
  slotMain: { flex: 2, backgroundColor: brand.cyan },
  slotMainText: { ...type.headline, color: brand.onCyan },
  slotText: { ...type.subhead, fontFamily: type.headline.fontFamily, color: c.text },
  group: { gap: space.lg },
  private: { gap: space.md, padding: space.lg, borderRadius: radius.tile, borderWidth: 1.5, borderColor: c.selected, borderStyle: 'dashed' },
  privateHead: { flexDirection: 'row', alignItems: 'center', gap: space.sm },
  privateTitle: { ...type.headline, color: c.selected },
  pair: { flexDirection: 'row', gap: space.md },
}));
