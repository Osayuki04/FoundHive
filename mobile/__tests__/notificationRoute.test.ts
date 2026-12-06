// Lesson 18: tapping a notification opens the right screen.
import { screenFor } from '@/lib/notificationRoute';

describe('screenFor', () => {
  it('opens my claims', () => {
    expect(screenFor({ screen: 'me' })).toBe('/me');
  });

  it('opens the box from a possible match', () => {
    expect(screenFor({ screen: 'box', boxLink: 'http://localhost:8080/b/k7Qm2xT9pa' })).toBe('/box/k7Qm2xT9pa');
  });

  it('opens a claim for staff', () => {
    expect(screenFor({ screen: 'staff-claim', claimId: 'abc' })).toBe('/staff/claims/abc');
  });

  it('ignores anything it does not know', () => {
    expect(screenFor({ screen: 'party' })).toBeNull();
    expect(screenFor(undefined)).toBeNull();
  });
});
