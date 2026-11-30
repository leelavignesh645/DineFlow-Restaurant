import { NavLink, Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';
import { useTheme } from '../context/ThemeContext';
import NotificationBell from './NotificationBell';

const ACCENTS = { orange: '#e4572e', green: '#2a9d5c', purple: '#7c3aed', blue: '#2563eb' };

export default function Navbar() {
  const { user, logout } = useAuth();
  const { count } = useShop();
  const { theme, toggle, accent, setAccent } = useTheme();
  const nav = useNavigate();
  const isStaff = user && user.role !== 'CUSTOMER';

  return (
    <header className="nav">
      <div className="nav-inner">
        <Link to="/" className="logo">Dine<span>Flow</span></Link>
        <nav className="nav-links">
          <NavLink to="/">Home</NavLink>
          <NavLink to="/menu">Menu</NavLink>
          {user && !isStaff && <NavLink to="/favourites">Favourites</NavLink>}
          {user && !isStaff && <NavLink to="/orders">My Orders</NavLink>}
          {isStaff && <NavLink to="/admin">Admin Dashboard</NavLink>}
        </nav>
        <div className="nav-right">
          <div className="dots" title="Accent colour">
            {Object.entries(ACCENTS).map(([name, color]) => (
              <span key={name} className="dot" style={{ background: color, outlineColor: accent === name ? color : undefined }} onClick={() => setAccent(name)} />
            ))}
          </div>
          <button className="icon-btn" onClick={toggle} aria-label="Toggle dark mode">{theme === 'light' ? '🌙' : '☀️'}</button>
          <NotificationBell />
          {user && !isStaff && (
            <Link to="/cart" className="icon-btn">🛒{count > 0 && <span className="badge">{count}</span>}</Link>
          )}
          {user ? (
            <>
              <Link to="/profile" className="muted">👤 {user.name.split(' ')[0]}</Link>
              <button className="btn ghost small" onClick={() => { logout(); nav('/'); }}>Logout</button>
            </>
          ) : (
            <Link to="/login" className="btn small">Login</Link>
          )}
        </div>
      </div>
    </header>
  );
}
