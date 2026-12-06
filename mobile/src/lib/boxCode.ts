// Lesson 15: a QR code holds a link like http://192.168.1.50:8080/b/k7Qm2xT9pa (lesson 10).
// We only want the code at the end. People may also type the code by hand.

/** The same letters as SecureTokens.newShortCode on the server: no 0, 1, O, o, I or l. */
const CODE = /^[2-9a-km-zA-HJ-NP-Z]{10}$/;

/** Returns the box code, or null if this isn't a FoundHive box. */
export function boxCodeFrom(scanned: string): string | null {
  const text = scanned.trim();
  if (CODE.test(text)) {
    return text;
  }
  const match = text.match(/\/b\/([^/?#\s]+)\/?(?:[?#].*)?$/);
  if (match && CODE.test(match[1])) {
    return match[1];
  }
  return null;
}
