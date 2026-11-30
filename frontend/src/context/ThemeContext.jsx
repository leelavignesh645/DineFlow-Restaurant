import { createContext, useContext, useEffect, useState } from 'react';

const Ctx = createContext(null);
export const useTheme = () => useContext(Ctx);

export function ThemeProvider({ children }) {
  const [theme, setTheme] = useState(localStorage.getItem('df_theme') || 'light');
  const [accent, setAccent] = useState(localStorage.getItem('df_accent') || 'orange');

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    document.documentElement.dataset.accent = accent;
    localStorage.setItem('df_theme', theme);
    localStorage.setItem('df_accent', accent);
  }, [theme, accent]);

  const toggle = () => setTheme((t) => (t === 'light' ? 'dark' : 'light'));
  return <Ctx.Provider value={{ theme, toggle, accent, setAccent }}>{children}</Ctx.Provider>;
}
