// Lesson 15: one item, bigger. The only button is "This is mine".

import { useEffect, useState } from 'react';
import { Image, StyleSheet } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { PublicItem } from '@/api/types';
import { Body, Button, ErrorText, Loading, Screen, Title } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';

export default function Item() {
  const { code, id } = useLocalSearchParams<{ code: string; id: string }>();
  const [item, setItem] = useState<PublicItem | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api<PublicItem>(`/api/v1/public/boxes/${code}/items/${id}`, { auth: false })
      .then(setItem)
      .catch((e: ApiError) => setError(e.message));
  }, [code, id]);

  if (error) {
    return (
      <Screen>
        <ErrorText message={error} />
      </Screen>
    );
  }
  if (!item) {
    return <Loading />;
  }
  return (
    <Screen>
      {item.photoUrl ? <Image source={{ uri: item.photoUrl }} style={styles.photo} /> : null}
      <Title>{item.name}</Title>
      <Body muted>
        {nice(item.category)} · found {formatDate(item.dateFound)}
        {item.building ? ` · ${item.building}` : ''}
      </Body>
      {item.description ? <Body>{item.description}</Body> : null}
      <Body muted>
        To prove it's yours, you'll describe it in your own words. Staff compare that with details they
        haven't shown here.
      </Body>
      <Button label="This is mine" onPress={() => router.push(`/box/${code}/claim/${item.id}`)} />
    </Screen>
  );
}

const styles = StyleSheet.create({
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: 12 },
});
