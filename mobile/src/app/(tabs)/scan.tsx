// Point the camera at a poster. expo-camera reads QR codes by itself.
// The camera only runs while this tab is on screen, to save battery and free the camera.

import { useCallback, useEffect, useRef, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { router, useFocusEffect } from 'expo-router';
import Animated, { Easing, ReduceMotion, useAnimatedStyle, useSharedValue, withRepeat, withTiming } from 'react-native-reanimated';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button, EmptyState, ErrorText, Loading, Screen } from '@/components/ui';
import { boxCodeFrom } from '@/lib/boxCode';
import { images } from '@/lib/images';
import { brand, radius, space, type, useTabBarSpace } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

const FRAME = 252;

export default function Scan() {
  const s = useStyles();
  const insets = useSafeAreaInsets();
  const tabSpace = useTabBarSpace();
  // Phones ask "Allow FoundHive to use the camera?" once. `permission` is the answer so far.
  const [permission, requestPermission] = useCameraPermissions();
  const [focused, setFocused] = useState(false);
  const [error, setError] = useState<string | null>(null);
  // The camera reports the same QR code many times a second. Only act on the first one.
  const done = useRef(false);

  useFocusEffect(
    useCallback(() => {
      done.current = false;
      setFocused(true);
      return () => setFocused(false);
    }, []),
  );

  if (!permission) {
    return <Loading />;
  }
  if (!permission.granted) {
    return (
      <Screen topInset tab>
        <EmptyState
          image={images.poster}
          title="Scan the poster"
          message="Camera only reads the code."
          action={
            <>
              <Button label="Allow camera" icon="camera" onPress={requestPermission} />
              <Button label="Enter code" kind="secondary" onPress={() => router.push('/enter-code')} />
            </>
          }
        />
      </Screen>
    );
  }

  return (
    <View style={s.full}>
      {focused ? (
        <CameraView
          style={s.full}
          facing="back"
          barcodeScannerSettings={{ barcodeTypes: ['qr'] }}
          onBarcodeScanned={({ data }) => {
            if (done.current) {
              return;
            }
            const code = boxCodeFrom(data);
            if (!code) {
              setError('That QR code isn’t a FoundHive poster.');
              return;
            }
            done.current = true;
            setError(null);
            router.push(`/box/${code}`);
          }}
        />
      ) : null}

      <View style={[s.overlay, { paddingTop: insets.top + space.lg }]} pointerEvents="box-none">
        <View style={s.heading}>
          <Text style={s.title} accessibilityRole="header">
            Scan the poster
          </Text>
        </View>
        <Viewfinder />
        <View style={[s.bottom, { bottom: tabSpace }]}>
          <ErrorText message={error} />
          <Button label="Enter code" icon="keyboard" kind="soft" onPress={() => router.push('/enter-code')} />
        </View>
      </View>
    </View>
  );
}

/** Four cyan corners and a line that sweeps slowly down, so it's clear the camera is looking. */
function Viewfinder() {
  const s = useStyles();
  const y = useSharedValue(0);
  useEffect(() => {
    y.set(
      withRepeat(
        withTiming(FRAME - 24, { duration: 1800, easing: Easing.inOut(Easing.quad) }),
        -1,
        true,
        undefined,
        ReduceMotion.System,
      ),
    );
  }, [y]);
  const line = useAnimatedStyle(() => ({ transform: [{ translateY: y.get() }] }));
  return (
    <View style={s.frame} accessibilityElementsHidden importantForAccessibility="no-hide-descendants">
      <View style={[s.corner, s.tl]} />
      <View style={[s.corner, s.tr]} />
      <View style={[s.corner, s.bl]} />
      <View style={[s.corner, s.br]} />
      <Animated.View style={[s.line, line]} />
    </View>
  );
}

const useStyles = makeStyles(() => ({
  full: { flex: 1, backgroundColor: '#000000' },
  overlay: { ...StyleSheet.absoluteFill, alignItems: 'center', paddingHorizontal: space.xl },
  heading: {
    alignItems: 'center',
    gap: space.xs,
    paddingHorizontal: space.lg,
    paddingVertical: space.md,
    borderRadius: radius.tile,
    backgroundColor: 'rgba(8, 9, 12, 0.55)',
  },
  title: { ...type.title2, color: '#FFFFFF' },
  frame: { width: FRAME, height: FRAME, marginTop: space.xxxl },
  corner: { position: 'absolute', width: 44, height: 44, borderColor: brand.cyan },
  tl: { top: 0, left: 0, borderTopWidth: 5, borderLeftWidth: 5, borderTopLeftRadius: radius.tile },
  tr: { top: 0, right: 0, borderTopWidth: 5, borderRightWidth: 5, borderTopRightRadius: radius.tile },
  bl: { bottom: 0, left: 0, borderBottomWidth: 5, borderLeftWidth: 5, borderBottomLeftRadius: radius.tile },
  br: { bottom: 0, right: 0, borderBottomWidth: 5, borderRightWidth: 5, borderBottomRightRadius: radius.tile },
  line: { position: 'absolute', left: 16, right: 16, top: 12, height: 2, borderRadius: 1, backgroundColor: brand.cyan, opacity: 0.85 },
  bottom: { position: 'absolute', left: space.lg, right: space.lg, gap: space.md },
}));
