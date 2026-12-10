// First launch: three short pages, then straight into the app the way the person wants to start.

import { useRef, useState } from 'react';
import { FlatList, Text, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent } from 'react-native';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Halftone } from '@/components/Halftone';
import { Icon, type IconName } from '@/components/Icon';
import { Button } from '@/components/ui';
import { setOnboarded } from '@/lib/store';
import { radius, space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

type Page = { key: string; icon: IconName; title: string; body: string };

const pages: Page[] = [
  {
    key: 'welcome',
    icon: 'search',
    title: 'Lost something?\nFind it here.',
    body: 'FoundHive shows what has been handed in at libraries, gyms, hotels and campuses near you.',
  },
  {
    key: 'find',
    icon: 'scan',
    title: 'Scan, type or search',
    body: 'Scan the QR code on a lost property poster, type the code under it, or search for the place by name.',
  },
  {
    key: 'claim',
    icon: 'check',
    title: 'Claim it and collect it',
    body: 'Tell the desk something only the owner would know. Once they approve, show your pickup code and photo ID.',
  },
];

export default function Onboarding() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const list = useRef<FlatList<Page>>(null);
  const [index, setIndex] = useState(0);
  const last = index === pages.length - 1;

  // Which page is showing, as the person swipes.
  function onSwipeEnd(e: NativeSyntheticEvent<NativeScrollEvent>) {
    setIndex(Math.round(e.nativeEvent.contentOffset.x / width));
  }

  async function finish(next: '/' | '/scan' | '/institutions') {
    await setOnboarded(true);
    router.replace(next);
  }

  return (
    <View style={[s.screen, { paddingTop: insets.top, paddingBottom: insets.bottom + space.lg }]}>
      <View style={s.topBar}>
        {!last ? <Button label="Skip" kind="plain" onPress={() => finish('/')} /> : null}
      </View>

      <FlatList
        ref={list}
        data={pages}
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        onMomentumScrollEnd={onSwipeEnd}
        keyExtractor={(page) => page.key}
        renderItem={({ item }) => (
          <View style={[s.page, { width }]}>
            <View style={s.art}>
              <Halftone size={Math.min(width - space.xxl * 2, 280)} />
              <View style={s.badge}>
                <Icon name={item.icon} size={36} color={c.onPrimary} />
              </View>
            </View>
            <Text style={s.title} accessibilityRole="header">
              {item.title}
            </Text>
            <Text style={s.body}>{item.body}</Text>
          </View>
        )}
      />

      <View style={s.dots} accessibilityLabel={`Page ${index + 1} of ${pages.length}`} accessible>
        {pages.map((page, i) => (
          <View key={page.key} style={[s.dot, i === index && s.dotOn]} />
        ))}
      </View>

      <View style={s.actions}>
        {last ? (
          <>
            <Button label="Scan a QR code" icon="scan" onPress={() => finish('/scan')} />
            <Button label="Find a place by name" icon="search" kind="secondary" onPress={() => finish('/institutions')} />
          </>
        ) : (
          <Button label="Continue" onPress={() => {
              list.current?.scrollToIndex({ index: index + 1 });
              setIndex(index + 1);
            }} />
        )}
      </View>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  screen: { flex: 1, backgroundColor: c.background },
  topBar: { height: 48, alignItems: 'flex-end', paddingHorizontal: space.sm },
  page: { flex: 1, paddingHorizontal: space.xl, justifyContent: 'center', gap: space.lg },
  art: { alignItems: 'center', justifyContent: 'center', marginBottom: space.lg },
  badge: {
    position: 'absolute',
    width: 88,
    height: 88,
    borderRadius: radius.md,
    backgroundColor: c.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  title: { ...type.title1, color: c.text },
  body: { ...type.body, color: c.textSecondary },
  dots: { flexDirection: 'row', justifyContent: 'center', gap: space.sm, paddingVertical: space.lg },
  dot: { width: 8, height: 8, borderRadius: 4, backgroundColor: c.border },
  dotOn: { width: 24, backgroundColor: c.primary },
  actions: { gap: space.md, paddingHorizontal: space.xl },
}));
