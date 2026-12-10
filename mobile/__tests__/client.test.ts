// Lesson 15: the API client, with a pretend server. `fetch` is replaced by a jest "mock" that
// answers whatever we tell it to, so we can test 401s and errors without running Spring Boot.
import { api, ApiError } from '@/api/client';
import { getSession, setSession } from '@/auth/session';

jest.mock('expo-secure-store', () => ({
  setItemAsync: jest.fn(async () => undefined),
  deleteItemAsync: jest.fn(async () => undefined),
  getItemAsync: jest.fn(async () => null),
}));

function answer(status: number, body?: unknown) {
  return { ok: status < 400, status, text: async () => (body === undefined ? '' : JSON.stringify(body)) } as Response;
}

const fetchMock = jest.fn();
globalThis.fetch = fetchMock as unknown as typeof fetch;

beforeEach(async () => {
  fetchMock.mockReset();
  await setSession({ kind: 'claimant', email: 'sam@example.com', accessToken: 'old', refreshToken: 'r1' });
});

it('sends the token and reads the JSON', async () => {
  fetchMock.mockResolvedValueOnce(answer(200, { institutionName: 'City Gym', itemsInTheBox: 3 }));
  const box = await api<{ institutionName: string }>('/api/v1/public/me/claims');
  expect(box.institutionName).toBe('City Gym');
  expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer old');
});

it('turns Problem Details into an ApiError with the field messages', async () => {
  fetchMock.mockResolvedValueOnce(answer(400, { title: 'Bad Request', detail: 'Some fields are wrong', errors: { email: 'Enter your email address' } }));
  const error = (await api('/api/v1/public/login-code', { method: 'POST', body: {}, auth: false }).catch((e: unknown) => e)) as ApiError;
  expect(error).toBeInstanceOf(ApiError);
  expect(error.status).toBe(400);
  expect(error.fieldErrors.email).toBe('Enter your email address');
});

it('gets new tokens on a 401 and tries once more', async () => {
  fetchMock
    .mockResolvedValueOnce(answer(401, { title: 'Unauthorized' }))
    .mockResolvedValueOnce(answer(200, { accessToken: 'new', refreshToken: 'r2', expiresInSeconds: 900 }))
    .mockResolvedValueOnce(answer(200, []));
  await api('/api/v1/public/me/claims');
  expect(fetchMock.mock.calls[1][0]).toContain('/api/v1/auth/refresh');
  expect(fetchMock.mock.calls[2][1].headers.Authorization).toBe('Bearer new');
  expect(getSession()?.refreshToken).toBe('r2');
});

it('signs out when the refresh token is no good either', async () => {
  fetchMock
    .mockResolvedValueOnce(answer(401, { title: 'Unauthorized' }))
    .mockResolvedValueOnce(answer(401, { title: 'Unauthorized' }));
  await expect(api('/api/v1/public/me/claims')).rejects.toBeInstanceOf(ApiError);
  expect(getSession()).toBeNull();
});

it('explains when the server cannot be reached', async () => {
  fetchMock.mockRejectedValueOnce(new TypeError('Network request failed'));
  const error = (await api('/api/v1/public/me/claims').catch((e: unknown) => e)) as ApiError;
  expect(error.message).toContain('same Wi-Fi');
});
