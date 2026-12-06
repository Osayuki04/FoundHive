// Lesson 15: one found item in a list. Used by the public box and by staff.

import { Image, StyleSheet, Text, View } from 'react-native';
import type { PublicItem } from '@/api/types';
import { formatDate, nice } from '@/lib/format';
import { Card, colours } from './ui';

type Props = {
  item: Pick<PublicItem, 'name' | 'category' | 'description' | 'dateFound' | 'building' | 'photoUrl'>;
  onPress?: () => void;
  /** Extra line underneath, like the status for staff. */
  footer?: React.ReactNode;
};

export function ItemCard({ item, onPress, footer }: Props) {
  return (
    <Card onPress={onPress}>
      <View style={styles.row}>
        {item.photoUrl ? (
          <Image source={{ uri: item.photoUrl }} style={styles.photo} accessibilityIgnoresInvertColors />
        ) : (
          <View style={[styles.photo, styles.noPhoto]}>
            <Text style={styles.noPhotoText}>{nice(item.category).slice(0, 2)}</Text>
          </View>
        )}
        <View style={styles.words}>
          <Text style={styles.name}>{item.name}</Text>
          <Text style={styles.meta}>
            {nice(item.category)} · found {formatDate(item.dateFound)}
            {item.building ? ` · ${item.building}` : ''}
          </Text>
          {item.description ? (
            <Text style={styles.description} numberOfLines={2}>
              {item.description}
            </Text>
          ) : null}
          {footer}
        </View>
      </View>
    </Card>
  );
}

const styles = StyleSheet.create({
  row: { flexDirection: 'row', gap: 12 },
  photo: { width: 64, height: 64, borderRadius: 8 },
  noPhoto: { backgroundColor: colours.background, alignItems: 'center', justifyContent: 'center' },
  noPhotoText: { color: colours.muted, fontWeight: '700' },
  words: { flex: 1, gap: 2 },
  name: { fontSize: 17, fontWeight: '600', color: colours.text },
  meta: { fontSize: 13, color: colours.muted },
  description: { fontSize: 14, color: colours.text },
});
