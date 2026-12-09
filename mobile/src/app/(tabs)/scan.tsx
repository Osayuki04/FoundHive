// Lesson 15: point the camera at a poster. expo-camera reads QR codes by itself.
// The camera only runs while this tab is on screen, to save battery and free the camera.

import { useCallback, useRef, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { router, useFocusEffect } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Button, EmptyState, ErrorText, Loading, Screen } from '@/components/ui';
import { boxCodeFrom } from '@/lib/boxCode';
import { radius, space, type } from '@/theme';
import { makeStyles } from '@/theme/makeStyles';

export default function Scan() {
  const s = useStyles();
  const insets = useSafeAreaInsets();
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
      <Screen grouped topInset>
        <EmptyState
          icon="camera"
          title="Scan the poster's QR code"
          message="FoundHive uses the camera only to read the code. Nothing is recorded or saved."
          action={
            <View style={s.actions}>
              <Button label="Allow the camera" icon="camera" onPress={requestPermission} />
              <Button label="Type the code instead" kind="secondary" onPress={() => router.push('/enter-code')} />
            </View>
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
              setError("That QR code isn't a FoundHive poster.");
              return;
            }
            done.current = true;
            setError(null);
            router.push(`/box/${code}`);
          }}
        />
      ) : null}

      <View style={[s.overlay, { paddingTop: insets.top + space.lg }]} pointerEvents="box-none">
        <Text style={s.title} accessibilityRole="header">
          Scan a QR code
        </Text>
        <Text style={s.hint}>Point the camera at the code on a FoundHive poster.</Text>
        <View style={s.frame} accessibilityElementsHidden />
        <View style={s.bottom}>
          <ErrorText message={error} />
          <Button label="Enter the code instead" icon="keyboard" kind="secondary" onPress={() => router.push('/enter-code')} />
        </View>
      </View>
    </View>
  );
}

const useStyles = makeStyles((c) => ({
  full: { flex: 1, backgroundColor: '#000000' },
  actions: { alignSelf: 'stretch', gap: space.md },
  overlay: { ...StyleSheet.absoluteFill, alignItems: 'center', paddingHorizontal: space.xl, gap: space.sm },
  title: { ...type.title2, color: '#FFFFFF' },
  hint: { ...type.subhead, color: '#FFFFFF', textAlign: 'center', opacity: 0.9 },
  frame: {
    width: 248,
    height: 248,
    marginTop: space.xxl,
    borderRadius: radius.md,
    borderWidth: 4,
    borderColor: c.accent,
  },
  bottom: { position: 'absolute', left: space.lg, right: space.lg, bottom: space.xl, gap: space.md },
}));
