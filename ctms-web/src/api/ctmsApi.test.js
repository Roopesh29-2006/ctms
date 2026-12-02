import { afterEach, describe, expect, it, vi } from 'vitest';
import {
  fetchActiveRoutes,
  fetchActiveTrips,
  fetchRouteStops,
  login,
} from './ctmsApi';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
const session = { accessToken: 'access-token', refreshToken: 'refresh-token' };

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('CTMS API client', () => {
  it('sends login credentials to the auth endpoint', async () => {
    const auth = { accessToken: 'access-token', refreshToken: 'refresh-token' };
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
      ok: true,
      json: async () => auth,
    }));

    await expect(login('person@example.com', 'password')).resolves.toEqual(auth);
    expect(fetch).toHaveBeenCalledWith(`${API_BASE_URL}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email: 'person@example.com', password: 'password' }),
    });
  });

  it('reports invalid credentials instead of an expired session on login failure', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
      ok: false,
      status: 401,
    }));

    await expect(login('person@example.com', 'wrong-password')).rejects.toMatchObject({
      message: 'Invalid email or password.',
      status: 401,
    });
  });

  it('loads active routes with the bearer token', async () => {
    const routes = [{ id: 1, routeCode: 'R1' }];
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({
      ok: true,
      json: async () => routes,
    }));

    await expect(fetchActiveRoutes(session, vi.fn())).resolves.toEqual(routes);
    expect(fetch).toHaveBeenCalledWith(`${API_BASE_URL}/routes`, {
      headers: { Authorization: 'Bearer access-token' },
    });
  });

  it('loads stops and active trips for the selected route', async () => {
    const request = vi.fn().mockResolvedValue({
      ok: true,
      json: async () => [],
    });
    vi.stubGlobal('fetch', request);

    await fetchRouteStops(7, session, vi.fn());
    await fetchActiveTrips(7, session, vi.fn());

    expect(request).toHaveBeenNthCalledWith(1, `${API_BASE_URL}/routes/7/stops`, {
      headers: { Authorization: 'Bearer access-token' },
    });
    expect(request).toHaveBeenNthCalledWith(2, `${API_BASE_URL}/routes/7/trips/active`, {
      headers: { Authorization: 'Bearer access-token' },
    });
  });

  it('refreshes an expired access token before retrying the request', async () => {
    const refreshedSession = { accessToken: 'new-access-token', refreshToken: 'new-refresh-token' };
    const request = vi.fn()
      .mockResolvedValueOnce({ status: 401, ok: false })
      .mockResolvedValueOnce({ ok: true, json: async () => refreshedSession })
      .mockResolvedValueOnce({ ok: true, json: async () => [] });
    vi.stubGlobal('fetch', request);
    const onSessionChange = vi.fn();

    await expect(fetchActiveRoutes(session, onSessionChange)).resolves.toEqual([]);

    expect(request).toHaveBeenNthCalledWith(2, `${API_BASE_URL}/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken: 'refresh-token' }),
    });
    expect(request).toHaveBeenNthCalledWith(3, `${API_BASE_URL}/routes`, {
      headers: { Authorization: 'Bearer new-access-token' },
    });
    expect(onSessionChange).toHaveBeenCalledWith(refreshedSession);
  });

  it('shares one refresh request for concurrent expired requests', async () => {
    const refreshedSession = { accessToken: 'new-access-token', refreshToken: 'new-refresh-token' };
    let resolveRefreshResponse;
    let signalRefreshStarted;
    const refreshResponse = new Promise((resolve) => {
      resolveRefreshResponse = resolve;
    });
    const refreshStarted = new Promise((resolve) => {
      signalRefreshStarted = resolve;
    });
    const attempts = new Map();
    const request = vi.fn((url) => {
      if (url === `${API_BASE_URL}/auth/refresh`) {
        signalRefreshStarted();
        return refreshResponse;
      }

      const count = (attempts.get(url) || 0) + 1;
      attempts.set(url, count);
      return Promise.resolve(count === 1
        ? { status: 401, ok: false }
        : { ok: true, json: async () => [] });
    });
    vi.stubGlobal('fetch', request);

    const routesPromise = fetchActiveRoutes(session, vi.fn());
    const stopsPromise = fetchRouteStops(7, session, vi.fn());
    await refreshStarted;
    resolveRefreshResponse({ ok: true, json: async () => refreshedSession });
    await Promise.all([routesPromise, stopsPromise]);

    expect(request.mock.calls.filter(([url]) => url === `${API_BASE_URL}/auth/refresh`)).toHaveLength(1);
  });

  it('reports an error when the routes endpoint fails', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false }));

    await expect(fetchActiveRoutes(session, vi.fn())).rejects.toThrow('Failed to load routes.');
  });
});
