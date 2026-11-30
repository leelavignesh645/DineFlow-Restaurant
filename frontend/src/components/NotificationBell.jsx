import { useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';

// Polls the server every 15 seconds (simple and reliable; WebSocket/SSE can replace this later).
export default function NotificationBell() {
  const { user } = useAuth();
  const [list, setList] = useState([]);
  const [open, setOpen] = useState(false);

  useEffect(() => {
    if (!user) return;
    const load = () => api('/notifications').then(setList).catch(() => {});
    load();
    const t = setInterval(load, 15000);
    return () => clearInterval(t);
  }, [user]);

  if (!user) return null;
  const unread = list.filter((n) => !n.seen).length;

  const toggle = async () => {
    const next = !open;
    setOpen(next);
    if (next && unread > 0) {
      await api('/notifications/read-all', { method: 'PUT' }).catch(() => {});
      setTimeout(() => setList((l) => l.map((n) => ({ ...n, seen: true }))), 1500);
    }
  };

  return (
    <div className="bell">
      <button className="icon-btn" onClick={toggle} aria-label="Notifications">🔔{unread > 0 && <span className="badge">{unread}</span>}</button>
      {open && (
        <div className="bell-menu card">
          <b>Notifications</b>
          {list.length === 0 && <p className="muted">Nothing yet.</p>}
          {list.map((n) => (
            <div key={n.id} className={`note ${n.seen ? '' : 'unseen'}`}>
              <b>{n.title}</b>
              <div className="muted">{n.message}</div>
              <small className="muted">{new Date(n.createdAt).toLocaleString()}</small>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
