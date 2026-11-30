import { useEffect, useState } from 'react';
import { fetchActiveRoutes, fetchRouteStops, fetchActiveTrips } from './api/ctmsApi';
import './App.css';

export default function App() {
  const [routes, setRoutes] = useState([]);
  const [selectedRoute, setSelectedRoute] = useState(null);
  const [stops, setStops] = useState([]);
  const [activeTrips, setActiveTrips] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // 1. Load active routes on startup
  useEffect(() => {
    fetchActiveRoutes()
      .then(setRoutes)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  // 2. Load stops & poll active trip details when a route is selected
  useEffect(() => {
    if (!selectedRoute) return;

    let isMounted = true;
    setLoading(true);
    setError('');

    const loadRouteDetails = async () => {
      try {
        const [stopsData, tripsData] = await Promise.all([
          fetchRouteStops(selectedRoute.id),
          fetchActiveTrips(selectedRoute.id),
        ]);
        if (isMounted) {
          setStops(stopsData);
          setActiveTrips(tripsData);
        }
      } catch (err) {
        if (isMounted) setError(err.message);
      } finally {
        if (isMounted) setLoading(false);
      }
    };

    loadRouteDetails();

    // Poll every 10 seconds to keep trip/GPS status synchronized
    const interval = setInterval(loadRouteDetails, 10000);

    return () => {
      isMounted = false;
      clearInterval(interval);
    };
  }, [selectedRoute]);

  if (error) {
    return (
      <div className="container">
        <p className="error">Error: {error}</p>
        <button onClick={() => window.location.reload()}>Retry</button>
      </div>
    );
  }

  return (
    <div className="container">
      <header className="header">
        <h1>CTMS Live Transit</h1>
        {selectedRoute && (
          <button className="back-btn" onClick={() => setSelectedRoute(null)}>
            ← Change Route
          </button>
        )}
      </header>

      {/* VIEW 1: Route Selection */}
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
                  onClick={() => setSelectedRoute(route)}
                >
                  <span className="route-badge">Route {route.routeCode}</span>
                  <h3>{route.routeName}</h3>
                </button>
              ))}
            </div>
          )}
        </section>
      ) : (
        /* VIEW 2: Chronological Stops & Active Bus/Driver Details */
        <section className="details-layout">
          <div className="route-banner">
            <span className="route-badge">Route {selectedRoute.routeCode}</span>
            <h2>{selectedRoute.routeName}</h2>
          </div>

          {loading ? (
            <p>Loading schedule & live bus details...</p>
          ) : (
            <div className="split-grid">
              {/* Left Column: Chronological Stops */}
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

              {/* Right Column: Driver, Bus & GPS Status */}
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
    </div>
  );
}