import { useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';

export default function VerifyBanner() {
  const { user } = useAuth();
  const [msg, setMsg] = useState('');
  if (!user || user.role !== 'CUSTOMER' || user.emailVerified) return null;

  const resend = async () => {
    try { setMsg((await api('/auth/resend-verification', { method: 'POST' })).message); } catch (e) { setMsg(e.message); }
  };
  return (
    <div className="banner">
      📧 Please verify your email address. {msg || 'We sent you a link.'}{' '}
      <button className="btn ghost small" onClick={resend}>Resend link</button>
    </div>
  );
}
