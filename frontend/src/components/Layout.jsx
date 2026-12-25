import { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import { Link2, LogOut, Menu, User } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';
import { initials } from '../utils/format';

export default function Layout() {
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const closeMenu = () => setMenuOpen(false);

  return (
    <div className="app-layout">
      <button type="button" className="mobile-menu-btn" aria-label="Menu" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>
        <Menu size={20} />
      </button>
      {menuOpen && <div className="sidebar-backdrop" onClick={closeMenu} />}

      <aside className={`sidebar ${menuOpen ? 'open' : ''}`}>
        <div className="sidebar-brand">SnapLink</div>
        <nav className="sidebar-nav" onClick={closeMenu}>
          <NavLink to="/dashboard" className="nav-link"><Link2 size={18} aria-hidden="true" /> Links</NavLink>
          <NavLink to="/profile" className="nav-link"><User size={18} aria-hidden="true" /> Profile</NavLink>
          <button type="button" className="nav-link" onClick={logout}><LogOut size={18} aria-hidden="true" /> Sign out</button>
        </nav>
        <div className="user-info">
          <div className="user-avatar" aria-hidden="true">{initials(user?.name)}</div>
          <div className="user-details">
            <div className="user-name">{user?.name}</div>
            <div className="user-email">{user?.email}</div>
          </div>
        </div>
      </aside>

      <main className="main-content">
        <Outlet />
      </main>
    </div>
  );
}
