const BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

export async function fetchActiveRoutes() {
  const res = await fetch(`${BASE_URL}/routes`);
  if (!res.ok) throw new Error('Failed to load routes');
  return res.json();
}

export async function fetchRouteStops(routeId) {
  const res = await fetch(`${BASE_URL}/routes/${routeId}/stops`);
  if (!res.ok) throw new Error('Failed to load stops');
  return res.json();
}

export async function fetchActiveTrips(routeId) {
  const res = await fetch(`${BASE_URL}/routes/${routeId}/trips/active`);
  if (!res.ok) throw new Error('Failed to load active trip details');
  return res.json();
}