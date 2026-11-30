import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api';

export default function ResetPassword() {
  const [params] = useSearchParams();
  const [password, setPassword] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      setMsg((await api('/auth/reset-password', { method: 'POST', body: { token: params.get('token'), password } })).message);
    } catch (err) { setError(err.message); }
  };

  return (
    <form className="card auth-box" onSubmit={submit}>
      <h2>Choose a new password</h2>
      <div className="field"><input type="password" required minLength={6} placeholder="New password (min 6)" value={password} onChange={(e) => setPassword(e.target.value)} /></div>
      {msg && <div className="success">{msg} <Link to="/login" style={{ color: 'var(--accent)' }}>Login</Link></div>}
      {error && <div className="error">{error}</div>}
      <button className="btn" style={{ width: '100%' }} disabled={!!msg}>Update password</button>
    </form>
  );
}
