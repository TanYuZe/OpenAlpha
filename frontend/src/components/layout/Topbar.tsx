import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../contexts/AuthContext';

interface TopbarProps {
  onMenuToggle: () => void;
}

export default function Topbar({ onMenuToggle }: TopbarProps) {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [search, setSearch] = useState('');

  const handleSearch = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && search.trim()) {
      navigate(`/stocks/${search.trim().toUpperCase()}`);
      setSearch('');
    }
  };

  return (
    <header className="topbar">
      <div className="topbar-left">
        <button className="sidebar-toggle" onClick={onMenuToggle}>☰</button>
        <div className="search-wrapper">
          <span className="search-icon">⌕</span>
          <input
            type="text"
            className="global-search"
            placeholder="Search ticker (e.g. AAPL, TSLA)…"
            value={search}
            onChange={(e) => setSearch(e.target.value.toUpperCase())}
            onKeyDown={handleSearch}
          />
        </div>
      </div>
      <div className="topbar-right">
        <div className="tier-badge">{user?.tier ?? 'FREE'}</div>
        {user?.tier === 'FREE' && (
          <button className="btn btn-primary btn-sm" onClick={() => navigate('/dashboard')}>
            Upgrade
          </button>
        )}
      </div>
    </header>
  );
}
