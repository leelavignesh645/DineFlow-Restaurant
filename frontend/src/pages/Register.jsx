import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import GoogleButton from '../components/GoogleButton';

export default function Register() {
  const { register } = useAuth();
  const nav = useNavigate();
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await register(form.name, form.email, form.password);
      nav('/menu');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="card auth-box" onSubmit={submit}>
      <h2>Create your account</h2>
      <div className="field"><label>Full name</label><input required value={form.name} onChange={set('name')} /></div>
      <div className="field"><label>Email</label><input type="email" required value={form.email} onChange={set('email')} /></div>
      <div className="field"><label>Password (min 6 characters)</label><input type="password" required minLength={6} value={form.password} onChange={set('password')} /></div>
      {error && <div className="error">{error}</div>}
      <button className="btn" style={{ width: '100%' }} disabled={busy}>{busy ? 'Creating…' : 'Sign up'}</button>
      <GoogleButton onDone={() => nav('/menu')} onError={setError} />
      <p className="muted">We'll email you a link to verify your address.</p>
      <p className="muted">Already registered? <Link to="/login" style={{ color: 'var(--accent)' }}>Login</Link></p>
    </form>
  );
}
