// Lesson 18: kept apart from push.ts so it can be tested without a phone.

/** Which screen a tapped notification should open. The server puts this in `data` (PushListener.java). */
export function screenFor(data: Record<string, unknown> | undefined): string | null {
  switch (data?.screen) {
    case 'me':
      return '/me';
    case 'staff-claim':
      return typeof data.claimId === 'string' ? `/staff/claims/${data.claimId}` : '/staff/claims';
    case 'box': {
      const link = typeof data.boxLink === 'string' ? data.boxLink : '';
      const code = link.split('/b/')[1];
      return code ? `/box/${code}` : '/';
    }
    default:
      return null;
  }
}
