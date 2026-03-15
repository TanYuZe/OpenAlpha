import { NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';
import { useToast } from '../../contexts/ToastContext';

interface NavItem {
  to: string;
  icon: string;
  label: string;
}

const NAV: NavItem[] = [
  { to: '/dashboard', icon: '⊞', label: 'Dashboard' },
  { to: '/stocks',    icon: '📈', label: 'Stock Research' },
  { to: '/compare',  icon: '⇄',  label: 'Compare' },
  { to: '/portfolio', icon: '🗂', label: 'Portfolio' },
];

const PRO_NAV: NavItem[] = [
  { to: '/analysis',  icon: '⚡', label: 'AI Analysis' },
  { to: '/valuation', icon: '⚖', label: 'DCF Valuation' },
];

interface SidebarProps {
  open: boolean;
  onClose: () => void;
}

export default function Sidebar({ open, onClose }: SidebarProps) {
  const { user, logout } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    toast('Signed out.', 'info');
    navigate('/');
  };

  return (
    <aside className={`sidebar${open ? ' open' : ''}`} onClick={onClose}>
      <div onClick={(e) => e.stopPropagation()}>
        <div className="sidebar-header">
          <NavLink to="/dashboard" className="logo">
            <span className="logo-mark">α</span>
            <span className="logo-text">OpenAlpha</span>
          </NavLink>
        </div>

        <nav className="sidebar-nav">
          {NAV.map(({ to, icon, label }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) => `nav-item${isActive ? ' active' : ''}`}
              onClick={onClose}
            >
              <span className="nav-icon">{icon}</span>
              {label}
            </NavLink>
          ))}

          <div className="nav-section-label">PRO Features</div>

          {PRO_NAV.map(({ to, icon, label }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) => `nav-item pro-item${isActive ? ' active' : ''}`}
              onClick={onClose}
            >
              <span className="nav-icon">{icon}</span>
              {label}
              <span className="pro-badge">PRO</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="user-info">
            <div className="user-avatar">{user?.email?.[0]?.toUpperCase() ?? 'U'}</div>
            <div className="user-meta">
              <div className="user-email">{user?.email}</div>
              <div className="user-tier">{user?.tier}</div>
            </div>
          </div>
          <button className="btn-icon logout-btn" title="Sign Out" onClick={handleLogout}>
            ⏻
          </button>
        </div>
      </div>
    </aside>
  );
}
