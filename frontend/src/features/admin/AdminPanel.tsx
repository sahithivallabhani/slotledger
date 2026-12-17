import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { createResource, listResources } from '../../api/resources';
import { generateTimeSlots, listTimeSlots } from '../../api/timeSlots';
import { ErrorBanner } from '../../components/ErrorBanner';
import type { ResourceResponse, TimeSlotResponse } from '../../types/domain';

export function AdminPanel() {
  const [resources, setResources] = useState<ResourceResponse[]>([]);
  const [slots, setSlots] = useState<TimeSlotResponse[]>([]);
  const [error, setError] = useState<unknown>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const [code, setCode] = useState('');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [defaultCapacity, setDefaultCapacity] = useState(2);

  const [slotResourceId, setSlotResourceId] = useState<number | ''>('');
  const [from, setFrom] = useState('');
  const [to, setTo] = useState('');
  const [durationMinutes, setDurationMinutes] = useState(60);

  const refresh = useCallback(async () => {
    try {
      const [resPage, slotPage] = await Promise.all([
        listResources({ size: 50 }),
        listTimeSlots({ size: 20 }),
      ]);
      setResources(resPage.content);
      setSlots(slotPage.content);
      if (resPage.content.length > 0 && slotResourceId === '') {
        setSlotResourceId(resPage.content[0].id);
      }
    } catch (err) {
      setError(err);
    }
  }, [slotResourceId]);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  async function handleCreateResource(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSuccess(null);
    try {
      const created = await createResource({
        code,
        name,
        description: description || undefined,
        defaultCapacity,
      });
      setSuccess(`Created resource ${created.code} (#${created.id}).`);
      setCode('');
      setName('');
      setDescription('');
      await refresh();
    } catch (err) {
      setError(err);
    }
  }

  async function handleGenerateSlots(e: FormEvent) {
    e.preventDefault();
    if (slotResourceId === '') return;
    setError(null);
    setSuccess(null);
    try {
      const created = await generateTimeSlots(slotResourceId, {
        from: new Date(from).toISOString(),
        to: new Date(to).toISOString(),
        slotDurationMinutes: durationMinutes,
      });
      setSuccess(`Generated ${created.length} time slot(s).`);
      await refresh();
    } catch (err) {
      setError(err);
    }
  }

  return (
    <div className="stack">
      <ErrorBanner error={error} onDismiss={() => setError(null)} />
      {success && <div className="success-banner">{success}</div>}

      <div className="grid-2">
        <section className="card">
          <h2>Create Resource</h2>
          <form className="stack" onSubmit={handleCreateResource}>
            <label className="field">
              <span>Code</span>
              <input required maxLength={64} value={code} onChange={(e) => setCode(e.target.value)} placeholder="GPU-H100-01" />
            </label>
            <label className="field">
              <span>Name</span>
              <input required maxLength={150} value={name} onChange={(e) => setName(e.target.value)} placeholder="H100 Compute Node" />
            </label>
            <label className="field">
              <span>Description</span>
              <input maxLength={500} value={description} onChange={(e) => setDescription(e.target.value)} placeholder="Optional description" />
            </label>
            <label className="field">
              <span>Default Capacity</span>
              <input type="number" min={1} required value={defaultCapacity} onChange={(e) => setDefaultCapacity(Number(e.target.value))} />
            </label>
            <button type="submit" className="btn-primary">Create Resource</button>
          </form>
        </section>

        <section className="card">
          <h2>Generate Time Slots</h2>
          <form className="stack" onSubmit={handleGenerateSlots}>
            <label className="field">
              <span>Resource</span>
              <select
                required
                value={slotResourceId}
                onChange={(e) => setSlotResourceId(Number(e.target.value))}
              >
                {resources.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.code} — {r.name}
                  </option>
                ))}
              </select>
            </label>
            <label className="field">
              <span>From</span>
              <input type="datetime-local" required value={from} onChange={(e) => setFrom(e.target.value)} />
            </label>
            <label className="field">
              <span>To</span>
              <input type="datetime-local" required value={to} onChange={(e) => setTo(e.target.value)} />
            </label>
            <label className="field">
              <span>Slot Duration (minutes)</span>
              <input type="number" min={5} max={1440} required value={durationMinutes} onChange={(e) => setDurationMinutes(Number(e.target.value))} />
            </label>
            <button type="submit" className="btn-primary" disabled={resources.length === 0}>
              Generate Slots
            </button>
          </form>
        </section>
      </div>

      <section className="card">
        <h2>Recent Time Slots Overview</h2>
        {slots.length === 0 ? (
          <p className="muted">No time slots configured yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Resource</th>
                  <th>Window</th>
                  <th>Booked / Cap</th>
                </tr>
              </thead>
              <tbody>
                {slots.map((s) => (
                  <tr key={s.id}>
                    <td>#{s.id}</td>
                    <td><code>{s.resourceCode}</code></td>
                    <td>{new Date(s.startAt).toLocaleString()} – {new Date(s.endAt).toLocaleTimeString()}</td>
                    <td>{s.bookedCount} / {s.capacity}</td>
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
