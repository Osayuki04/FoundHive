// The QR poster a business prints and puts on the counter. The server draws it (PosterMaker.java);
// here we fetch it with the staff member's token and hand it to the phone's share sheet, which
// offers Print, Save to Files, AirDrop, email and so on.

import { Platform } from 'react-native';
import { File, Paths } from 'expo-file-system';
import * as Sharing from 'expo-sharing';
import { API_URL } from '@/api/client';
import { getSession } from '@/auth/session';

/** The address of the poster (or with qr = true, just the QR code) for this institution. */
export function posterUrl(slug: string, qr = false): string {
  return `${API_URL}/api/v1/institutions/${slug}/${qr ? 'qr' : 'poster'}.png`;
}

/** Headers that let the image load: the poster is only for signed-in staff. */
export function authHeaders(): Record<string, string> {
  const token = getSession()?.accessToken;
  return token ? { Authorization: `Bearer ${token}` } : {};
}

/** Download the poster and open the share sheet. Throws with a message people can read. */
export async function sharePoster(slug: string): Promise<void> {
  if (Platform.OS === 'web') {
    // No share sheet for local files on the web: download it instead.
    const response = await fetch(posterUrl(slug), { headers: authHeaders() });
    if (!response.ok) throw new Error('Could not get the poster. Sign in again and retry.');
    const link = document.createElement('a');
    link.href = URL.createObjectURL(await response.blob());
    link.download = `${slug}-poster.png`;
    link.click();
    return;
  }
  const destination = new File(Paths.cache, `${slug}-poster.png`);
  if (destination.exists) destination.delete();
  const task = File.createDownloadTask(posterUrl(slug), destination, { headers: authHeaders() });
  const file = await task.downloadAsync();
  if (!file) throw new Error('The download stopped. Try again.');
  if (!(await Sharing.isAvailableAsync())) throw new Error('Sharing is not available on this phone.');
  await Sharing.shareAsync(file.uri, { mimeType: 'image/png', UTI: 'public.png', dialogTitle: 'Print or save your poster' });
}
