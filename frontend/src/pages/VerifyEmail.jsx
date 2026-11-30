import { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';

export default function VerifyEmail() {
  const [params] = useSearchParams();
  const { user, refreshUser } = useAuth();
  const [state, setState] = useState({ loading: true, msg: '', error: '' });

  useEffect(() => {
    api(`/auth/verify-email?token=${encodeURIComponent(params.get('token') || '')}`)
      .then((r) => { setState({ loading: false, msg: r.message, error: '' }); if (user) refreshUser(); })
      .catch((e) => setState({ loading: false, msg: '', error: e.message }));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <div className="card auth-box">
      <h2>Email verification</h2>
      {state.loading && <p className="muted">Checking your link…</p>}
      {state.msg && <p className="success">✅ {state.msg}</p>}
      {state.error && <p className="error">{state.error}</p>}
      <Link to="/menu" className="btn">Go to the menu</Link>
    </div>
  );
}
