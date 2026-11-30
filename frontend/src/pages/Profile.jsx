import { useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';

export default function Profile() {
  const { user, setUser } = useAuth();
  const [name, setName] = useState(user.name);
  const [pw, setPw] = useState({ currentPassword: '', newPassword: '' });
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const run = async (fn) => {
    setMsg(''); setError('');
    try { await fn(); } catch (e) { setError(e.message); }
  };

  const saveName = (e) => { e.preventDefault(); run(async () => { setUser(await api('/auth/profile', { method: 'PUT', body: { name } })); setMsg('Profile updated'); }); };
  const changePw = (e) => { e.preventDefault(); run(async () => { await api('/auth/change-password', { method: 'POST', body: pw }); setPw({ currentPassword: '', newPassword: '' }); setMsg('Password changed'); }); };
  const resend = () => run(async () => { setMsg((await api('/auth/resend-verification', { method: 'POST' })).message); });

  return (
    <div style={{ maxWidth: 480, margin: '0 auto' }}>
      <h1>My account</h1>
      {msg && <div className="success">{msg}</div>}
      {error && <div className="error">{error}</div>}
      <form className="card" onSubmit={saveName} style={{ marginBottom: 16 }}>
        <h3>Profile</h3>
        <p className="muted">{user.email} · {user.emailVerified ? '✅ verified' : '⚠️ not verified'}
          {!user.emailVerified && <> <button type="button" className="btn ghost small" onClick={resend}>Resend link</button></>}
        </p>
        <div className="field"><label>Name</label><input required value={name} onChange={(e) => setName(e.target.value)} /></div>
        <button className="btn small">Save</button>
      </form>
      <form className="card" onSubmit={changePw}>
        <h3>Change password</h3>
        <div className="field"><label>Current password</label><input type="password" required value={pw.currentPassword} onChange={(e) => setPw({ ...pw, currentPassword: e.target.value })} /></div>
        <div className="field"><label>New password (min 6)</label><input type="password" required minLength={6} value={pw.newPassword} onChange={(e) => setPw({ ...pw, newPassword: e.target.value })} /></div>
        <button className="btn small">Change password</button>
      </form>
    </div>
  );
}
