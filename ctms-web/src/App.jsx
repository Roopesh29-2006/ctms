import { useEffect, useState } from 'react';
import {
  fetchActiveRoutes,
  fetchActiveTrips,
  fetchRouteStops,
  login,
  logout,
} from './api/ctmsApi';
import './App.css';

export default function App() {
  const [session, setSession] = useState(null);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [authError, setAuthError] = useState('');
  const [routes, setRoutes] = useState([]);
  const [selectedRoute, setSelectedRoute] = useState(null);
  const [stops, setStops] = useState([]);
  const [activeTrips, setActiveTrips] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!session) return undefined;

    let isMounted = true;
    fetchActiveRoutes(session, setSession)
      .then((routesData) => {
        if (isMounted) setRoutes(routesData);
      })
      .catch((err) => {
        if (!isMounted) return;
        if (err.status === 401) {
          setAuthError(err.message);
          setSession(null);
        } else {
          setError(err.message);
        }
      })
      .finally(() => {
        if (isMounted) setLoading(false);
      });

    return () => {
      isMounted = false;
    };
  }, [session]);

  useEffect(() => {
    if (!session || !selectedRoute) return undefined;

    let isMounted = true;
    const loadRouteDetails = async () => {
      try {
        const [stopsData, tripsData] = await Promise.all([
          fetchRouteStops(selectedRoute.id, session, setSession),
          fetchActiveTrips(selectedRoute.id, session, setSession),
        ]);
        if (isMounted) {
          setStops(stopsData);
          setActiveTrips(tripsData);
        }
      } catch (err) {
        if (!isMounted) return;
        if (err.status === 401) {
          setAuthError(err.message);
          setSession(null);
        } else {
          setError(err.message);
        }
      } finally {
        if (isMounted) setLoading(false);
      }
    };

    loadRouteDetails();
    const interval = setInterval(loadRouteDetails, 10000);

    return () => {
      isMounted = false;
      clearInterval(interval);
    };
  }, [selectedRoute, session]);

  const handleLogin = async (event) => {
    event.preventDefault();
    setAuthError('');
    setError('');
    setLoading(true);
    try {
      setSession(await login(email, password));
      setPassword('');
    } catch (err) {
      setAuthError(err.message);
      setLoading(false);
    }
  };

  const handleLogout = async () => {
    if (!session) return;
    try {
      await logout(session);
    } catch (err) {
      setAuthError(err.message);
    } finally {
      setSession(null);
      setSelectedRoute(null);
      setRoutes([]);
      setStops([]);
      setActiveTrips([]);
      setLoading(false);
    }
  };

  if (!session) {
    return (
      <main className="container">
        <header className="header">
          <h1>CTMS Live Transit</h1>
        </header>
        <section className="auth-panel">
          <h2>Sign in</h2>
          <p>Use your CTMS account to view route and live-trip information.</p>
          <form className="auth-form" onSubmit={handleLogin}>
            <label htmlFor="email">Email</label>
            <input
              id="email"
              type="email"
              autoComplete="username"
              required
              value={email}
              onChange={(event) => setEmail(event.target.value)}
            />
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(event) => setPassword(event.target.value)}
            />
            {authError && <p className="error" role="alert">{authError}</p>}
            <button type="submit" disabled={loading}>
              {loading ? 'Signing in...' : 'Sign in'}
            </button>
          </form>
        </section>
      </main>
    );
  }

  if (error) {
    return (
      <main className="container">
        <header className="header">
          <h1>CTMS Live Transit</h1>
          <button className="back-btn" onClick={handleLogout}>Sign out</button>
        </header>
        <p className="error" role="alert">Error: {error}</p>
      </main>
    );
  }

  return (
    <main className="container">
      <header className="header">
        <h1>CTMS Live Transit</h1>
        <div className="account-actions">
          <span>{session.user?.email}</span>
          {selectedRoute && (
            <button
              className="back-btn"
              onClick={() => {
                setSelectedRoute(null);
                setStops([]);
                setActiveTrips([]);
              }}
            >
              Change Route
            </button>
          )}
          <button className="back-btn" onClick={handleLogout}>Sign out</button>
        </div>
      </header>

      {!selectedRoute ? (
        <section>
          <h2>Select Your Route</h2>
          {loading ? (
            <p>Loading routes...</p>
          ) : routes.length === 0 ? (
            <p>No active routes available right now.</p>
          ) : (
            <div className="route-grid">
              {routes.map((route) => (
                <button
                  key={route.id}
                  className="route-card"
                  onClick={() => {
                    setLoading(true);
                    setSelectedRoute(route);
                  }}
                >
                  <span className="route-badge">Route {route.routeCode}</span>
                  <h3>{route.routeName}</h3>
                </button>
              ))}
            </div>
          )}
        </section>
      ) : (
        <section className="details-layout">
          <div className="route-banner">
            <span className="route-badge">Route {selectedRoute.routeCode}</span>
            <h2>{selectedRoute.routeName}</h2>
          </div>

          {loading ? (
            <p>Loading schedule & live bus details...</p>
          ) : (
            <div className="split-grid">
              <div className="panel">
                <h3>Scheduled Stops (Chronological)</h3>
                <ul className="timeline">
                  {stops.map((stop) => (
                    <li key={stop.id} className="timeline-item">
                      <div className="time-pill">{stop.scheduledTime.slice(0, 5)}</div>
                      <div className="stop-info">
                        <strong>{stop.stopName}</strong>
                        <small>
                          Stop #{stop.stopOrder} • ({stop.latitude.toFixed(4)}, {stop.longitude.toFixed(4)})
                        </small>
                      </div>
                    </li>
                  ))}
                </ul>
              </div>

              <div className="panel">
                <h3>Active Bus & Driver Details</h3>
                {activeTrips.length === 0 ? (
                  <p className="empty-state">No active bus currently running on this route.</p>
                ) : (
                  activeTrips.map((trip) => (
                    <div key={trip.tripId} className="trip-card">
                      <div className="status-row">
                        <span className="status-active">{trip.status}</span>
                        <span className={trip.gpsEnabled ? 'gps-on' : 'gps-off'}>
                          {trip.gpsEnabled ? 'GPS Tracking ON' : 'GPS OFF'}
                        </span>
                      </div>
                      <p><strong>Bus Number:</strong> {trip.busNumber} ({trip.registrationPlate})</p>
                      <p><strong>Capacity:</strong> {trip.capacity} seats</p>
                      <p><strong>Driver:</strong> {trip.driverName}</p>
                      <p><strong>Contact:</strong> <a href={`tel:${trip.driverPhone}`}>{trip.driverPhone}</a></p>
                      <p className="timestamp">
                        Started at: {new Date(trip.startedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </p>
                    </div>
                  ))
                )}
              </div>
            </div>
          )}
        </section>
      )}
    </main>
  );
}
