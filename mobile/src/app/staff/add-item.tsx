// Lesson 17: someone hands something in. Staff type what it is, take a photo, done.
// Two requests, like the API in lesson 9: first the item, then its photo.

import { useState } from 'react';
import { Image, StyleSheet, View } from 'react-native';
import * as ImagePicker from 'expo-image-picker';
import { router } from 'expo-router';
import { api, ApiError } from '@/api/client';
import { CATEGORIES, type Category, type StaffItem } from '@/api/types';
import { NeedsStaff } from '@/auth/Guard';
import { useSession } from '@/auth/session';
import { Button, Caption, Choices, ErrorText, Field, Heading, Screen } from '@/components/ui';
import { nice, today } from '@/lib/format';

export default function AddItemScreen() {
  return (
    <NeedsStaff>
      <AddItem />
    </NeedsStaff>
  );
}

function AddItem() {
  const session = useSession();
  const slug = session?.kind === 'staff' ? session.slug : '';
  const [category, setCategory] = useState<Category | null>(null);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [privateDetails, setPrivateDetails] = useState('');
  const [building, setBuilding] = useState('');
  const [room, setRoom] = useState('');
  const [dateFound, setDateFound] = useState(today());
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
    // quality 0.7 and a crop keep the upload well under the server's 5 MB limit (lesson 9).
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
        },
      });
      if (photo) {
        // A photo travels as "multipart/form-data", like an HTML <input type="file"> form in PHP.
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
    <Screen grouped>
      <Heading>What kind of thing is it?</Heading>
      <Choices options={CATEGORIES} value={category} onChange={setCategory} label={nice} />
      {fieldErrors.category ? <Caption>{fieldErrors.category}</Caption> : null}
      <Field label="What is it?" value={name} onChangeText={setName} placeholder="Black umbrella" error={fieldErrors.name} />
      <Field label="Description (the public see this)" value={description} onChangeText={setDescription} multiline error={fieldErrors.description} />
      <Field
        label="Private details (only staff see this)"
        value={privateDetails}
        onChangeText={setPrivateDetails}
        multiline
        placeholder="What's inside, marks, serial number..."
        error={fieldErrors.privateDetails}
      />
      <Field label="Building" value={building} onChangeText={setBuilding} error={fieldErrors.building} />
      <Field label="Room" value={room} onChangeText={setRoom} error={fieldErrors.room} />
      <Field label="Date found" hint="Year-month-day, like 2026-12-01" value={dateFound} onChangeText={setDateFound} error={fieldErrors.dateFound} />

      {photo ? <Image source={{ uri: photo.uri }} style={styles.photo} /> : null}
      <View style={styles.row}>
        <View style={styles.half}>
          <Button label="Take photo" icon="camera" kind="secondary" onPress={() => takePhoto(true)} />
        </View>
        <View style={styles.half}>
          <Button label="Library" icon="photo" kind="secondary" onPress={() => takePhoto(false)} />
        </View>
      </View>

      <ErrorText message={error} />
      <Button label="Save item" icon="check" onPress={save} busy={busy} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: 21 },
  row: { flexDirection: 'row', gap: 12 },
  half: { flex: 1 },
});
