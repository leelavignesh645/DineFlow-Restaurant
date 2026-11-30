import { useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api';

export default function ForgotPassword() {
  const [email, setEmail] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      setMsg((await api('/auth/forgot-password', { method: 'POST', body: { email } })).message);
    } catch (err) { setError(err.message); }
  };

  return (
    <form className="card auth-box" onSubmit={submit}>
      <h2>Forgot password</h2>
      <p className="muted">Enter your email and we'll send you a reset link.</p>
      <div className="field"><input type="email" required placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} /></div>
      {msg && <div className="success">{msg}</div>}
      {error && <div className="error">{error}</div>}
      <button className="btn" style={{ width: '100%' }}>Send reset link</button>
      <p className="muted"><Link to="/login" style={{ color: 'var(--accent)' }}>Back to login</Link></p>
    </form>
  );
}
