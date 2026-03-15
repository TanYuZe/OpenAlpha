import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { useToast } from '../contexts/ToastContext';
import { portfolioApi } from '../api';
import { ApiError } from '../api';
import { fmt, pctClass } from '../utils/format';
import Spinner from '../components/ui/Spinner';
import type { Portfolio } from '../types';

const RECENT_KEY = 'oa_recent';
const getRecent = (): string[] => {
  try { return JSON.parse(localStorage.getItem(RECENT_KEY) || '[]'); }
  catch { return []; }
};

export default function Dashboard() {
  const { user } = useAuth();
  const { toast } = useToast();
  const navigate = useNavigate();

  const [portfolios, setPortfolios] = useState<Portfolio[] | null>(null);
  const [recent] = useState<string[]>(getRecent);
  const [search, setSearch] = useState('');
  const [showCreate, setShowCreate] = useState(false);
  const [newName, setNewName] = useState('');
  const [createErr, setCreateErr] = useState('');

  useEffect(() => {
    portfolioApi.list()
      .then(setPortfolios)
      .catch(() => setPortfolios([]));
  }, []);

  const handleSearch = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Enter' && search.trim()) {
      navigate(`/stocks/${search.trim().toUpperCase()}`);
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setCreateErr('');
    if (!newName.trim()) { setCreateErr('Portfolio name is required.'); return; }
    try {
      await portfolioApi.create(newName.trim());
      toast('Portfolio created!', 'success');
      setShowCreate(false);
      setNewName('');
      const updated = await portfolioApi.list();
      setPortfolios(updated);
    } catch (err) {
      if (err instanceof ApiError && err.status === 402) setCreateErr('Free tier allows only 1 portfolio. Upgrade to PRO.');
      else setCreateErr(err instanceof Error ? err.message : 'Error creating portfolio.');
    }
  };

  const username = user?.email?.split('@')[0] ?? 'Investor';

  return (
    <div>
      <div className="page-header">
        <h1>Welcome back, <span className="gradient-text">{username}</span>!</h1>
        <p>Your investment research dashboard</p>
      </div>

      <div className="stat-cards">
        <div className="stat-card">
          <div className="stat-card-label">Platform Status</div>
          <div className="stat-card-value gradient-text">Live</div>
          <div className="stat-card-sub">Markets &amp; data active</div>
        </div>
        <div className="stat-card">
          <div className="stat-card-label">Your Tier</div>
          <div className="stat-card-value" style={{ color: 'var(--gold)' }}>{user?.tier ?? 'FREE'}</div>
          <div className="stat-card-sub">
            {user?.tier === 'FREE'
              ? <span style={{ color: 'var(--cyan)' }}>Upgrade for AI &amp; DCF →</span>
              : 'Full access'}
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-card-label">Portfolios</div>
          <div className="stat-card-value">{portfolios === null ? '—' : portfolios.length}</div>
          <div className="stat-card-sub">Tracked portfolios</div>
        </div>
      </div>

      {/* Quick search */}
      <div className="card" style={{ marginBottom: 24 }}>
        <div className="card-title">Quick Stock Research</div>
        <div style={{ display: 'flex', gap: 10 }}>
          <input
            type="text"
            placeholder="Enter ticker (e.g. AAPL, TSLA, MSFT)…"
            value={search}
            onChange={(e) => setSearch(e.target.value.toUpperCase())}
            onKeyDown={handleSearch}
            style={{ flex: 1 }}
          />
          <button className="btn btn-primary" onClick={() => search.trim() && navigate(`/stocks/${search.trim()}`)}>
            Research
          </button>
        </div>
      </div>

      {/* Portfolios */}
      <div className="card" style={{ marginBottom: 24 }}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 16 }}>
          <div className="card-title" style={{ margin: 0 }}>Your Portfolios</div>
          <button className="btn btn-primary btn-sm" onClick={() => setShowCreate(true)}>
            + New Portfolio
          </button>
        </div>

        {portfolios === null ? (
          <Spinner text="Loading portfolios…" />
        ) : portfolios.length === 0 ? (
          <div className="empty-state">
            <div className="empty-icon">🗂</div>
            <h3>No portfolios yet</h3>
            <p>Create your first portfolio to start tracking investments.</p>
            <button className="btn btn-primary" onClick={() => setShowCreate(true)}>Create Portfolio</button>
          </div>
        ) : (
          <div className="portfolio-grid">
            {portfolios.map(p => (
              <div key={p.id} className="portfolio-card" onClick={() => navigate(`/portfolio/${p.id}`)}>
                <div className="portfolio-card-name">{p.name}</div>
                <div className="portfolio-card-count">{(p.holdings ?? []).length} holdings</div>
                <div className="portfolio-card-value">{fmt.big(p.totalCurrentValue)}</div>
                <div className={`portfolio-card-pnl ${pctClass(p.totalGainLossPercentage)}`}>
                  {fmt.pct(p.totalGainLossPercentage)} overall
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Recent tickers */}
      <div className="card">
        <div className="card-title">Recently Researched</div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, marginTop: 4 }}>
          {recent.length > 0
            ? recent.map(t => (
                <button
                  key={t}
                  className="badge badge-neutral"
                  style={{ cursor: 'pointer' }}
                  onClick={() => navigate(`/stocks/${t}`)}
                >
                  {t}
                </button>
              ))
            : <span className="muted" style={{ fontSize: 13 }}>No recent searches yet</span>
          }
        </div>
      </div>

      {/* Create portfolio modal */}
      {showCreate && (
        <div className="modal-overlay" onClick={(e) => e.target === e.currentTarget && setShowCreate(false)}>
          <div className="modal">
            <button className="modal-close" onClick={() => setShowCreate(false)}>✕</button>
            <h3 style={{ marginBottom: 20, fontSize: 18, fontWeight: 800 }}>New Portfolio</h3>
            <form onSubmit={handleCreate}>
              <div className="form-group">
                <label>Portfolio Name</label>
                <input
                  type="text"
                  placeholder="e.g. Growth Picks"
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                  autoFocus
                />
              </div>
              {createErr && <div className="form-error">{createErr}</div>}
              <button type="submit" className="btn btn-primary w-full">Create Portfolio</button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
