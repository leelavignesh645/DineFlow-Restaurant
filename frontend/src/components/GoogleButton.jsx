import { useEffect, useRef } from 'react';
import { loadScript } from '../api';
import { useAuth } from '../context/AuthContext';

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;

// Shows "Sign in with Google" only when VITE_GOOGLE_CLIENT_ID is set (see frontend/.env.example).
export default function GoogleButton({ onDone, onError }) {
  const ref = useRef(null);
  const { googleLogin } = useAuth();

  useEffect(() => {
    if (!CLIENT_ID) return;
    loadScript('https://accounts.google.com/gsi/client')
      .then(() => {
        window.google.accounts.id.initialize({
          client_id: CLIENT_ID,
          callback: async (resp) => {
            try { onDone(await googleLogin(resp.credential)); } catch (e) { onError(e.message); }
          },
        });
        window.google.accounts.id.renderButton(ref.current, { theme: 'outline', size: 'large', width: 340 });
      })
      .catch(() => onError('Could not load Google sign-in'));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  if (!CLIENT_ID) return null;
  return <div ref={ref} style={{ display: 'flex', justifyContent: 'center', margin: '14px 0' }} />;
}
