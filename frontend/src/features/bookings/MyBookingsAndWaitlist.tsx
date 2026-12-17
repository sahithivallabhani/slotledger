import { useCallback, useEffect, useState } from 'react';
import { cancelBooking, listMyBookings } from '../../api/bookings';
import { cancelWaitlist, listMyWaitlist } from '../../api/waitlist';
import { ErrorBanner } from '../../components/ErrorBanner';
import type { BookingResponse, PageResponse, WaitlistEntryResponse } from '../../types/domain';

export function MyBookingsAndWaitlist() {
  const [bookings, setBookings] = useState<PageResponse<BookingResponse> | null>(null);
  const [waitlist, setWaitlist] = useState<PageResponse<WaitlistEntryResponse> | null>(null);
  const [loading, setLoading] = useState(false);
  const [actionMessage, setActionMessage] = useState<string | null>(null);
  const [error, setError] = useState<unknown>(null);

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [bData, wData] = await Promise.all([listMyBookings(), listMyWaitlist()]);
      setBookings(bData);
      setWaitlist(wData);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  async function handleCancelBooking(id: number) {
    setError(null);
    setActionMessage(null);
    try {
      await cancelBooking(id);
      setActionMessage(`Cancelled booking #${id}.`);
      await loadAll();
    } catch (err) {
      setError(err);
    }
  }

  async function handleLeaveWaitlist(id: number) {
    setError(null);
    setActionMessage(null);
    try {
      await cancelWaitlist(id);
      setActionMessage(`Left waitlist entry #${id}.`);
      await loadAll();
    } catch (err) {
      setError(err);
    }
  }

  return (
    <div className="stack">
      <ErrorBanner error={error} onDismiss={() => setError(null)} />
      {actionMessage && <div className="success-banner">{actionMessage}</div>}

      <section className="card">
        <div className="section-head">
          <h2>My Bookings</h2>
          <button type="button" className="btn-secondary btn-sm" onClick={() => void loadAll()}>
            Refresh
          </button>
        </div>

        {loading && !bookings ? (
          <p className="muted">Loading bookings...</p>
        ) : !bookings || bookings.content.length === 0 ? (
          <p className="muted">You have no bookings yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Resource</th>
                  <th>Window</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {bookings.content.map((b) => (
                  <tr key={b.id}>
                    <td>#{b.id}</td>
                    <td><code>{b.resourceCode}</code></td>
                    <td>
                      {new Date(b.slotStartAt).toLocaleString()} – {new Date(b.slotEndAt).toLocaleTimeString()}
                    </td>
                    <td><span className={`status-pill status-${b.status.toLowerCase()}`}>{b.status}</span></td>
                    <td>
                      {(b.status === 'BOOKED' || b.status === 'PROMOTED') && (
                        <button
                          type="button"
                          className="btn-danger btn-sm"
                          onClick={() => void handleCancelBooking(b.id)}
                        >
                          Cancel
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="card">
        <h2>My Waitlist Entries</h2>
        {loading && !waitlist ? (
          <p className="muted">Loading waitlist...</p>
        ) : !waitlist || waitlist.content.length === 0 ? (
          <p className="muted">You are not on any waitlists.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Resource</th>
                  <th>Window</th>
                  <th>Status</th>
                  <th>Position</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {waitlist.content.map((w) => (
                  <tr key={w.id}>
                    <td>#{w.id}</td>
                    <td><code>{w.resourceCode}</code></td>
                    <td>
                      {new Date(w.slotStartAt).toLocaleString()} – {new Date(w.slotEndAt).toLocaleTimeString()}
                    </td>
                    <td><span className={`status-pill status-${w.status.toLowerCase()}`}>{w.status}</span></td>
                    <td>{w.position !== null ? `#${w.position}` : '—'}</td>
                    <td>
                      {w.status === 'WAITLISTED' && (
                        <button
                          type="button"
                          className="btn-danger btn-sm"
                          onClick={() => void handleLeaveWaitlist(w.id)}
                        >
                          Leave
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}
