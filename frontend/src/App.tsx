import { useState } from 'react';
import { AdminPanel } from './features/admin/AdminPanel';
import { AuthPanel } from './features/auth/AuthPanel';
import { MyBookingsAndWaitlist } from './features/bookings/MyBookingsAndWaitlist';
import { ResourceSlotExplorer } from './features/explorer/ResourceSlotExplorer';
import { useAuth } from './hooks/useAuth';

type Tab = 'explorer' | 'my-bookings' | 'admin';

export function App() {
  const { user, isAuthenticated, isPrivileged, login, register, logout } = useAuth();
  const [activeTab, setActiveTab] = useState<Tab>('explorer');

  return (
    <div className="app-shell">
      <header className="topbar">
        <div>
          <span className="badge">SlotLedger</span>
          <span className="subtitle">Resource Reservation &amp; Fairness Queue</span>
        </div>

        {isAuthenticated && user && (
          <div className="user-bar">
            <span className="user-pill">
              {user.email} <strong className="role-tag">{user.role}</strong>
            </span>
            <button type="button" className="btn-secondary btn-sm" onClick={logout}>
              Sign Out
            </button>
          </div>
        )}
      </header>

      {!isAuthenticated ? (
        <AuthPanel onLogin={login} onRegister={register} />
      ) : (
        <>
          <nav className="nav-tabs" aria-label="Primary">
            <button
              type="button"
              className={activeTab === 'explorer' ? 'tab active' : 'tab'}
              onClick={() => setActiveTab('explorer')}
            >
              Explorer
            </button>
            <button
              type="button"
              className={activeTab === 'my-bookings' ? 'tab active' : 'tab'}
              onClick={() => setActiveTab('my-bookings')}
            >
              My Bookings &amp; Waitlist
            </button>
            {isPrivileged && (
              <button
                type="button"
                className={activeTab === 'admin' ? 'tab active' : 'tab'}
                onClick={() => setActiveTab('admin')}
              >
                Admin / Manager
              </button>
            )}
          </nav>

          <main>
            {activeTab === 'explorer' && <ResourceSlotExplorer />}
            {activeTab === 'my-bookings' && <MyBookingsAndWaitlist />}
            {activeTab === 'admin' && isPrivileged && <AdminPanel />}
          </main>
        </>
      )}
    </div>
  );
}

export default App;
