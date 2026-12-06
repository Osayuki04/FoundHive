// Lesson 15: tests for the code that reads QR codes. No phone needed: it's plain TypeScript.
import { boxCodeFrom } from '@/lib/boxCode';

describe('boxCodeFrom', () => {
  it('reads the code from the end of a poster link', () => {
    expect(boxCodeFrom('http://192.168.1.50:8080/b/k7Qm2xT9pa')).toBe('k7Qm2xT9pa');
    expect(boxCodeFrom('https://foundhive.example/b/k7Qm2xT9pa/')).toBe('k7Qm2xT9pa');
  });

  it('accepts a code typed by hand, with spaces around it', () => {
    expect(boxCodeFrom('  k7Qm2xT9pa ')).toBe('k7Qm2xT9pa');
  });

  it('says no to anything else', () => {
    expect(boxCodeFrom('https://example.com/some/page')).toBeNull();
    expect(boxCodeFrom('k7Qm2xT9')).toBeNull(); // too short
    expect(boxCodeFrom('k7Qm2xT9p0')).toBeNull(); // 0 is never used
    expect(boxCodeFrom('')).toBeNull();
  });
});
