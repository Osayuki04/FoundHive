// Lesson 15: point the camera at a poster. expo-camera reads QR codes by itself.

import { useRef, useState } from 'react';
import { StyleSheet, View } from 'react-native';
import { CameraView, useCameraPermissions } from 'expo-camera';
import { router } from 'expo-router';
import { Body, Button, ErrorText, Loading, Screen } from '@/components/ui';
import { boxCodeFrom } from '@/lib/boxCode';

export default function Scan() {
  // Phones ask "Allow FoundHive to use the camera?" once. `permission` is the answer so far.
  const [permission, requestPermission] = useCameraPermissions();
  const [error, setError] = useState<string | null>(null);
  // The camera reports the same QR code many times a second. Only act on the first one.
  const done = useRef(false);

  if (!permission) {
    return <Loading />;
  }
  if (!permission.granted) {
    return (
      <Screen>
        <Body>FoundHive needs the camera to read the QR code on the poster. Nothing is recorded.</Body>
        <Button label="Allow the camera" onPress={requestPermission} />
        <Button label="Type the code instead" kind="secondary" onPress={() => router.back()} />
      </Screen>
    );
  }

  return (
    <View style={styles.full}>
      <CameraView
        style={styles.full}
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
          router.replace(`/box/${code}`);
        }}
      />
      <View style={styles.message}>
        <ErrorText message={error} />
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  full: { flex: 1 },
  message: { position: 'absolute', left: 16, right: 16, bottom: 32 },
});
