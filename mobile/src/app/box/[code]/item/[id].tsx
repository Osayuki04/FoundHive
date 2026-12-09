// Lesson 15: one item, bigger. The only button is "This is mine".

import { useEffect, useState } from 'react';
import { Image, View } from 'react-native';
import { router, useLocalSearchParams } from 'expo-router';
import { api, ApiError } from '@/api/client';
import type { PublicItem } from '@/api/types';
import { Icon } from '@/components/Icon';
import { Body, Button, Card, EmptyState, Heading, Loading, Row, Screen, Section, Title } from '@/components/ui';
import { formatDate, nice } from '@/lib/format';
import { radius, space, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Item() {
  const s = useStyles();
  const c = useColours();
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
      <Screen grouped>
        <EmptyState icon="error" title="This item isn't available" message={error} />
      </Screen>
    );
  }
  if (!item) {
    return <Loading />;
  }
  return (
    <Screen grouped>
      {item.photoUrl ? (
        <Image source={{ uri: item.photoUrl }} style={s.photo} accessibilityLabel={`Photo of ${item.name}`} />
      ) : (
        <View style={[s.photo, s.noPhoto]}>
          <Icon name={item.category} size={56} color={c.accent} />
        </View>
      )}
      <Title>{item.name}</Title>
      {item.description ? <Body>{item.description}</Body> : null}

      <Section>
        <Row icon={item.category} title="Category" value={nice(item.category)} />
        <Row icon="calendar" title="Found" value={formatDate(item.dateFound)} />
        {item.building ? <Row icon="location" title="Where" value={item.building} /> : null}
      </Section>

      <Card>
        <Heading>How claiming works</Heading>
        <Body muted>
          You’ll describe it in your own words. The desk compares that with details they haven’t shown here, then
          tells you when to collect it.
        </Body>
      </Card>

      <Button label="This is mine" icon="check" onPress={() => router.push(`/box/${code}/claim/${item.id}`)} />
    </Screen>
  );
}

const useStyles = makeStyles((c) => ({
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: radius.md },
  noPhoto: { backgroundColor: c.accentSoft, alignItems: 'center', justifyContent: 'center', marginBottom: space.xs },
}));
