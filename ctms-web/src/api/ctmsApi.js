const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';
let refreshInProgress = null;

function responseError(
  response,
  fallbackMessage,
  unauthorizedMessage = 'Your session has expired. Please sign in again.',
) {
  const message = response.status === 401
    ? unauthorizedMessage
    : response.status === 403
      ? 'You do not have permission to view this information.'
      : fallbackMessage;
  const error = new Error(message);
  error.status = response.status;
  return error;
}

export async function login(email, password) {
  const response = await fetch(`${BASE_URL}/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  });
  if (!response.ok) {
    const message = response.status === 401
      ? 'Invalid email or password.'
      : 'Unable to sign in. Please try again.';
    throw responseError(response, message, 'Invalid email or password.');
  }
  return response.json();
}

async function fetchAuthenticatedJson(path, session, onSessionChange, fallbackMessage) {
  const requestUrl = `${BASE_URL}${path}`;
  let response = await fetch(requestUrl, {
    headers: { Authorization: `Bearer ${session.accessToken}` },
  });

  if (response.status === 401 && session.refreshToken) {
    if (!refreshInProgress) {
      refreshInProgress = fetch(`${BASE_URL}/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: session.refreshToken }),
      })
        .then(async (refreshResponse) => {
          if (!refreshResponse.ok) {
            throw responseError(refreshResponse, 'Unable to refresh your session.');
          }
          return refreshResponse.json();
        })
        .finally(() => {
          refreshInProgress = null;
        });
    }

    session = await refreshInProgress;
    onSessionChange(session);
    response = await fetch(requestUrl, {
      headers: { Authorization: `Bearer ${session.accessToken}` },
    });
  }

  if (!response.ok) throw responseError(response, fallbackMessage);
  return response.json();
}

export async function logout(session) {
  const response = await fetch(`${BASE_URL}/auth/logout`, {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${session.accessToken}`,
      'Content-Type': 'application/json',
    },
    body: JSON.stringify({ refreshToken: session.refreshToken }),
  });
  if (!response.ok) throw responseError(response, 'Unable to sign out.');
}

export function fetchActiveRoutes(session, onSessionChange) {
  return fetchAuthenticatedJson('/routes', session, onSessionChange, 'Failed to load routes.');
}

export function fetchRouteStops(routeId, session, onSessionChange) {
  return fetchAuthenticatedJson(
    `/routes/${routeId}/stops`,
    session,
    onSessionChange,
    'Failed to load stops.',
  );
}

export function fetchActiveTrips(routeId, session, onSessionChange) {
  return fetchAuthenticatedJson(
    `/routes/${routeId}/trips/active`,
    session,
    onSessionChange,
    'Failed to load active trip details.',
  );
}