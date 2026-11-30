import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import GoogleButton from '../components/GoogleButton';

export default function Login() {
  const { login } = useAuth();
  const nav = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const done = (u) => nav(u.role === 'CUSTOMER' ? '/menu' : '/admin');

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      done(await login(email, password));
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="card auth-box" onSubmit={submit}>
      <h2>Welcome back</h2>
      <div className="field"><label htmlFor="email">Email</label><input id="email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} /></div>
      <div className="field"><label htmlFor="password">Password</label><input id="password" type="password" required value={password} onChange={(e) => setPassword(e.target.value)} /></div>
      {error && <div className="error" role="alert">{error}</div>}
      <button className="btn" style={{ width: '100%' }} disabled={busy}>{busy ? 'Signing in…' : 'Login'}</button>
      <GoogleButton onDone={done} onError={setError} />
      <p className="muted"><Link to="/forgot-password" style={{ color: 'var(--accent)' }}>Forgot password?</Link></p>
      <p className="muted">New here? <Link to="/register" style={{ color: 'var(--accent)' }}>Create an account</Link></p>
    </form>
  );
}
