// First launch: four photo tiles you swipe through, each with a few words, and the two doors (Sign up,
// Log in) always at the bottom. The tiles move on by themselves until you touch them. The X lets
// people look around first.

import { useEffect, useRef, useState } from 'react';
import { ScrollView, Text, View, useWindowDimensions, type NativeScrollEvent, type NativeSyntheticEvent, type ScrollViewInstance } from 'react-native';
import { Image } from 'expo-image';
import { router } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button, IconButton } from '@/components/ui';
import { images, type AppImage } from '@/lib/images';
import { setOnboarded } from '@/lib/store';
import { space, type, useColours } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const tiles: { image: AppImage; title: string }[] = [
  { image: images.flatlay, title: 'Lost it?\nFind it on FoundHive' },
  { image: images.poster, title: 'Scan the poster\nwhere you lost it' },
  { image: images.shelf, title: 'See the whole box,\nin photos' },
  { image: images.desk, title: 'Say it’s yours.\nPick it up.' },
];

const AUTO_ADVANCE_MS = 3800;

export default function Onboarding() {
  const s = useStyles();
  const c = useColours();
  const insets = useSafeAreaInsets();
  const { width, height } = useWindowDimensions();
  const pager = useRef<ScrollViewInstance>(null);
  const [page, setPage] = useState(0);
  const [touched, setTouched] = useState(false);

  // Move on by itself, until the person swipes.
  useEffect(() => {
    if (touched) return;
    const timer = setTimeout(() => {
      const next = (page + 1) % tiles.length;
      pager.current?.scrollTo({ x: next * width, animated: true });
      setPage(next);
    }, AUTO_ADVANCE_MS);
    return () => clearTimeout(timer);
  }, [page, touched, width]);

  function onScrollEnd(event: NativeSyntheticEvent<NativeScrollEvent>) {
    setPage(Math.round(event.nativeEvent.contentOffset.x / width));
  }

  async function go(next: '/' | '/sign-up' | '/sign-in') {
    await setOnboarded(true);
    router.replace('/');
    if (next !== '/') router.push(next);
  }

  return (
    <View style={s.screen}>
      <ScrollView
        ref={pager}
        horizontal
        pagingEnabled
        showsHorizontalScrollIndicator={false}
        onScrollBeginDrag={() => setTouched(true)}
        onMomentumScrollEnd={onScrollEnd}
        style={s.flex}
      >
        {tiles.map((tile, i) => (
          <View key={tile.title} style={{ width }} accessible accessibilityLabel={`${i + 1} of ${tiles.length}. ${tile.title.replace('\n', ' ')}`}>
            <Image source={tile.image} style={[s.photo, { height: Math.round(height * 0.56) }]} contentFit="cover" accessible={false} />
            <Text style={s.title} accessibilityRole="header">
              {tile.title}
            </Text>
          </View>
        ))}
      </ScrollView>

      <View style={[s.close, { top: insets.top + space.sm }]}>
        <IconButton icon="close" label="Look around first" tone="float" onPress={() => go('/')} />
      </View>

      <View style={[s.bottom, { paddingBottom: insets.bottom + space.lg }]}>
        <View style={s.dots} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
          {tiles.map((tile, i) => (
            <View key={tile.title} style={[s.dot, i === page && { width: 22, backgroundColor: c.primary }]} />
          ))}
        </View>
        <View style={s.actions}>
          <Button label="Sign up" onPress={() => go('/sign-up')} />
          <Button label="Log in" kind="plain" onPress={() => go('/sign-in')} />
        </View>
      </View>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  screen: { flex: 1, backgroundColor: c.background },
  flex: { flex: 1 },
  photo: { width: '100%', backgroundColor: c.field, borderBottomLeftRadius: 32, borderBottomRightRadius: 32 },
  title: { ...type.title1, color: c.text, textAlign: 'center', marginTop: space.xl, paddingHorizontal: space.xl },
  close: { position: 'absolute', left: space.lg },
  bottom: { paddingHorizontal: space.xl, gap: space.lg },
  dots: { flexDirection: 'row', justifyContent: 'center', gap: 6 },
  dot: { width: 7, height: 7, borderRadius: 4, backgroundColor: c.border },
  actions: { gap: space.xs },
}));
