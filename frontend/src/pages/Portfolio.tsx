import React, { useEffect, useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { portfolioApi } from '../api';
import { ApiError } from '../api';
import { fmt, pctClass } from '../utils/format';
import { useToast } from '../contexts/ToastContext';
import Spinner from '../components/ui/Spinner';
import type { Portfolio as PortfolioType } from '../types';

export default function Portfolio() {
  const { id } = useParams<{ id?: string }>();
  return id ? <PortfolioDetail id={id} /> : <PortfolioList />;
}

/* ── Portfolio List ───────────────────────────────────────────── */
function PortfolioList() {
  const navigate = useNavigate();
  const { toast } = useToast();
  const [portfolios, setPortfolios] = useState<PortfolioType[] | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [newName, setNewName] = useState('');
  const [createErr, setCreateErr] = useState('');

  const load = async () => {
    try { setPortfolios(await portfolioApi.list()); }
    catch { setPortfolios([]); }
  };

  useEffect(() => { void load(); }, []);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setCreateErr('');
    if (!newName.trim()) { setCreateErr('Name is required.'); return; }
    try {
      await portfolioApi.create(newName.trim());
      toast('Portfolio created!', 'success');
      setShowCreate(false);
      setNewName('');
      void load();
    } catch (err) {
      if (err instanceof ApiError && err.status === 402) setCreateErr('Free tier: max 1 portfolio. Upgrade to PRO.');
      else setCreateErr(err instanceof Error ? err.message : 'Error creating portfolio.');
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Portfolio</h1>
        <p>Track your investment positions with live pricing</p>
      </div>

      <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 20 }}>
        <button className="btn btn-primary" onClick={() => setShowCreate(true)}>+ New Portfolio</button>
      </div>

      {portfolios === null ? (
        <Spinner />
      ) : portfolios.length === 0 ? (
        <div className="empty-state">
          <div className="empty-icon">🗂</div>
          <h3>No portfolios yet</h3>
          <p>Create your first portfolio to start tracking.</p>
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
                  placeholder="e.g. Tech Growth"
                  value={newName}
                  onChange={(e) => setNewName(e.target.value)}
                  autoFocus
                />
              </div>
              {createErr && <div className="form-error">{createErr}</div>}
              <button type="submit" className="btn btn-primary w-full">Create</button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

/* ── Portfolio Detail ─────────────────────────────────────────── */
interface HoldingForm {
  ticker: string;
  shares: string;
  purchasePrice: string;
}

function PortfolioDetail({ id }: { id: string }) {
  const navigate = useNavigate();
  const { toast } = useToast();
  const [data, setData] = useState<PortfolioType | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [showAdd, setShowAdd] = useState(false);
  const [holding, setHolding] = useState<HoldingForm>({ ticker: '', shares: '', purchasePrice: '' });
  const [addErr, setAddErr] = useState('');

  const load = async () => {
    setLoading(true);
    try { setData(await portfolioApi.get(id)); }
    catch (e) { setError(e instanceof Error ? e.message : 'Error loading portfolio.'); }
    finally { setLoading(false); }
  };

  useEffect(() => { void load(); }, [id]);  // eslint-disable-line react-hooks/exhaustive-deps

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    setAddErr('');
    const { ticker, shares, purchasePrice } = holding;
    if (!ticker) { setAddErr('Ticker is required.'); return; }
    if (!shares || isNaN(+shares) || +shares <= 0) { setAddErr('Shares must be a positive number.'); return; }
    if (!purchasePrice || isNaN(+purchasePrice) || +purchasePrice <= 0) { setAddErr('Purchase price must be positive.'); return; }
    try {
      await portfolioApi.addHolding(id, {
        ticker: ticker.toUpperCase(),
        shares: parseFloat(shares),
        purchasePrice: parseFloat(purchasePrice),
      });
      toast(`${ticker.toUpperCase()} added!`, 'success');
      setShowAdd(false);
      setHolding({ ticker: '', shares: '', purchasePrice: '' });
      void load();
    } catch (e) {
      setAddErr(e instanceof Error ? e.message : 'Error adding position.');
    }
  };

  if (loading) return <Spinner />;
  if (error) return <div className="card" style={{ color: 'var(--red)' }}>{error}</div>;

  const p = data!;

  return (
    <div>
      <div className="page-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: 14, flexWrap: 'wrap' }}>
          <button className="btn btn-ghost btn-sm" onClick={() => navigate('/portfolio')}>← All</button>
          <div>
            <h1>{p.name}</h1>
            <p>{(p.holdings ?? []).length} positions</p>
          </div>
        </div>
      </div>

      <div className="stat-cards">
        {([
          ['Total Value', fmt.big(p.totalCurrentValue), ''],
          ['Cost Basis',  fmt.big(p.totalCostBasis), ''],
          ['Gain / Loss', fmt.usd(p.totalGainLoss), pctClass(p.totalGainLoss)],
          ['Return',      fmt.pct(p.totalGainLossPercentage), pctClass(p.totalGainLossPercentage)],
        ] as [string, string, string][]).map(([label, value, cls]) => (
          <div key={label} className="stat-card">
            <div className="stat-card-label">{label}</div>
            <div className={`stat-card-value ${cls}`}>{value}</div>
          </div>
        ))}
      </div>

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 16 }}>
          <div className="card-title" style={{ margin: 0 }}>Holdings</div>
          <button className="btn btn-primary btn-sm" onClick={() => setShowAdd(true)}>+ Add Position</button>
        </div>

        {!p.holdings?.length ? (
          <div className="empty-state">
            <div className="empty-icon">📊</div>
            <h3>No positions yet</h3>
            <p>Add your first stock position.</p>
          </div>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Ticker</th><th>Shares</th><th>Avg Cost</th><th>Current</th>
                  <th>Value</th><th>Return %</th><th>Gain / Loss</th>
                </tr>
              </thead>
              <tbody>
                {p.holdings.map(h => (
                  <tr key={h.ticker}>
                    <td><b style={{ color: 'var(--cyan)' }}>{h.ticker}</b></td>
                    <td className="mono">{fmt.num(h.shares)}</td>
                    <td className="mono">{fmt.usd(h.purchasePrice)}</td>
                    <td className="mono">{fmt.usd(h.currentPrice)}</td>
                    <td className="mono">{fmt.usd(h.currentValue)}</td>
                    <td className={`mono ${pctClass(h.gainLossPercentage)}`}>{fmt.pct(h.gainLossPercentage)}</td>
                    <td className={`mono ${pctClass(h.gainLoss)}`}>{fmt.usd(h.gainLoss)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {showAdd && (
        <div className="modal-overlay" onClick={(e) => e.target === e.currentTarget && setShowAdd(false)}>
          <div className="modal">
            <button className="modal-close" onClick={() => setShowAdd(false)}>✕</button>
            <h3 style={{ marginBottom: 20, fontSize: 18, fontWeight: 800 }}>Add Position</h3>
            <form onSubmit={handleAdd}>
              <div className="form-row">
                <div className="form-group">
                  <label>Ticker</label>
                  <input
                    type="text"
                    placeholder="AAPL"
                    value={holding.ticker}
                    onChange={(e) => setHolding(h => ({ ...h, ticker: e.target.value.toUpperCase() }))}
                    autoFocus
                  />
                </div>
                <div className="form-group">
                  <label>Shares</label>
                  <input
                    type="number"
                    placeholder="10"
                    min="0.0001"
                    step="0.0001"
                    value={holding.shares}
                    onChange={(e) => setHolding(h => ({ ...h, shares: e.target.value }))}
                  />
                </div>
              </div>
              <div className="form-group">
                <label>Purchase Price per Share</label>
                <input
                  type="number"
                  placeholder="150.00"
                  min="0.01"
                  step="0.01"
                  value={holding.purchasePrice}
                  onChange={(e) => setHolding(h => ({ ...h, purchasePrice: e.target.value }))}
                />
              </div>
              {addErr && <div className="form-error">{addErr}</div>}
              <button type="submit" className="btn btn-primary w-full">Add Position</button>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
