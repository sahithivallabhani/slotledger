import { useCallback, useEffect, useState } from 'react';
import { createBooking } from '../../api/bookings';
import { listResources } from '../../api/resources';
import { listTimeSlots } from '../../api/timeSlots';
import { joinWaitlist } from '../../api/waitlist';
import { ErrorBanner } from '../../components/ErrorBanner';
import type { PageResponse, ResourceResponse, TimeSlotResponse } from '../../types/domain';

export function ResourceSlotExplorer() {
  const [resources, setResources] = useState<PageResponse<ResourceResponse> | null>(null);
  const [selectedResourceId, setSelectedResourceId] = useState<number | undefined>(undefined);
  const [resourceQuery, setResourceQuery] = useState('');
  const [resourcePage, setResourcePage] = useState(0);

  const [slots, setSlots] = useState<PageResponse<TimeSlotResponse> | null>(null);
  const [availableOnly, setAvailableOnly] = useState(false);
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [slotPage, setSlotPage] = useState(0);

  const [loading, setLoading] = useState(false);
  const [actionMessage, setActionMessage] = useState<string | null>(null);
  const [error, setError] = useState<unknown>(null);

  const fetchResources = useCallback(async () => {
    try {
      const data = await listResources({
        active: true,
        query: resourceQuery || undefined,
        page: resourcePage,
        size: 10,
      });
      setResources(data);
    } catch (err) {
      setError(err);
    }
  }, [resourceQuery, resourcePage]);

  const fetchSlots = useCallback(async () => {
    setLoading(true);
    try {
      const data = await listTimeSlots({
        resourceId: selectedResourceId,
        from: fromDate ? new Date(fromDate).toISOString() : undefined,
        to: toDate ? new Date(toDate).toISOString() : undefined,
        availableOnly,
        page: slotPage,
        size: 10,
      });
      setSlots(data);
    } catch (err) {
      setError(err);
    } finally {
      setLoading(false);
    }
  }, [selectedResourceId, fromDate, toDate, availableOnly, slotPage]);

  useEffect(() => {
    void fetchResources();
  }, [fetchResources]);

  useEffect(() => {
    void fetchSlots();
  }, [fetchSlots]);

  async function handleBook(slotId: number) {
    setError(null);
    setActionMessage(null);
    try {
      const idempotencyKey = crypto.randomUUID();
      const booking = await createBooking(slotId, idempotencyKey);
      setActionMessage(`Booked slot #${slotId} (Booking #${booking.id}).`);
      await fetchSlots();
    } catch (err) {
      setError(err);
    }
  }

  async function handleJoinWaitlist(slotId: number) {
    setError(null);
    setActionMessage(null);
    try {
      const entry = await joinWaitlist(slotId);
      setActionMessage(`Joined waitlist for slot #${slotId} (Position #${entry.position ?? '-'}).`);
      await fetchSlots();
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
          <h2>Resources</h2>
          <div className="row-inline">
            <input
              type="search"
              placeholder="Search code or name..."
              value={resourceQuery}
              onChange={(e) => {
                setResourceQuery(e.target.value);
                setResourcePage(0);
              }}
            />
            {selectedResourceId !== undefined && (
              <button
                type="button"
                className="btn-secondary"
                onClick={() => {
                  setSelectedResourceId(undefined);
                  setSlotPage(0);
                }}
              >
                All Resources
              </button>
            )}
          </div>
        </div>

        {!resources || resources.content.length === 0 ? (
          <p className="muted">No active resources found.</p>
        ) : (
          <div className="pill-grid">
            {resources.content.map((res) => (
              <button
                key={res.id}
                type="button"
                className={selectedResourceId === res.id ? 'resource-pill selected' : 'resource-pill'}
                onClick={() => {
                  setSelectedResourceId(res.id);
                  setSlotPage(0);
                }}
              >
                <strong>{res.code}</strong>
                <span>{res.name}</span>
                <small>Cap: {res.defaultCapacity}</small>
              </button>
            ))}
          </div>
        )}
      </section>

      <section className="card">
        <div className="section-head">
          <h2>Time Slots</h2>
          <div className="row-inline wrap">
            <label className="checkbox-label">
              <input
                type="checkbox"
                checked={availableOnly}
                onChange={(e) => {
                  setAvailableOnly(e.target.checked);
                  setSlotPage(0);
                }}
              />
              Available only
            </label>
            <input
              type="datetime-local"
              aria-label="From"
              value={fromDate}
              onChange={(e) => {
                setFromDate(e.target.value);
                setSlotPage(0);
              }}
            />
            <input
              type="datetime-local"
              aria-label="To"
              value={toDate}
              onChange={(e) => {
                setToDate(e.target.value);
                setSlotPage(0);
              }}
            />
          </div>
        </div>

        {loading ? (
          <p className="muted">Loading time slots...</p>
        ) : !slots || slots.content.length === 0 ? (
          <p className="muted">No time slots match the current filters.</p>
        ) : (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Resource</th>
                    <th>Start</th>
                    <th>End</th>
                    <th>Capacity</th>
                    <th>Remaining</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {slots.content.map((slot) => (
                    <tr key={slot.id}>
                      <td><code>{slot.resourceCode}</code></td>
                      <td>{new Date(slot.startAt).toLocaleString()}</td>
                      <td>{new Date(slot.endAt).toLocaleString()}</td>
                      <td>{slot.bookedCount} / {slot.capacity}</td>
                      <td>{slot.availableSpots}</td>
                      <td>
                        {slot.availableSpots > 0 ? (
                          <button
                            type="button"
                            className="btn-primary btn-sm"
                            onClick={() => void handleBook(slot.id)}
                          >
                            Book Slot
                          </button>
                        ) : (
                          <button
                            type="button"
                            className="btn-secondary btn-sm"
                            onClick={() => void handleJoinWaitlist(slot.id)}
                          >
                            Join Waitlist
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="pagination">
              <button
                type="button"
                className="btn-secondary btn-sm"
                disabled={slots.number === 0}
                onClick={() => setSlotPage((p) => Math.max(0, p - 1))}
              >
                Previous
              </button>
              <span>
                Page {slots.number + 1} of {Math.max(1, slots.totalPages)}
              </span>
              <button
                type="button"
                className="btn-secondary btn-sm"
                disabled={slots.number + 1 >= slots.totalPages}
                onClick={() => setSlotPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          </>
        )}
      </section>
    </div>
  );
}
