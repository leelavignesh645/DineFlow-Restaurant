import { createContext, useContext, useEffect, useState } from 'react';
import { api } from '../api';

const Ctx = createContext(null);
export const useAuth = () => useContext(Ctx);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(!!localStorage.getItem('df_token'));

  useEffect(() => {
    if (!localStorage.getItem('df_token')) return;
    api('/auth/me')
      .then(setUser)
      .catch(() => localStorage.removeItem('df_token'))
      .finally(() => setLoading(false));
  }, []);

  const finish = (res) => {
    localStorage.setItem('df_token', res.token);
    setUser(res.user);
    return res.user;
  };
  const login = async (email, password) =>
    finish(await api('/auth/login', { method: 'POST', body: { email, password } }));
  const register = async (name, email, password) =>
    finish(await api('/auth/register', { method: 'POST', body: { name, email, password } }));
  const googleLogin = async (idToken) =>
    finish(await api('/auth/google', { method: 'POST', body: { idToken } }));
  const refreshUser = async () => setUser(await api('/auth/me'));
  const logout = () => {
    localStorage.removeItem('df_token');
    setUser(null);
  };

  return (
    <Ctx.Provider value={{ user, setUser, loading, login, register, googleLogin, refreshUser, logout }}>
      {children}
    </Ctx.Provider>
  );
}
