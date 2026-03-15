import { useState, useEffect } from 'react';
import { useSearchParams } from 'react-router-dom';
import { analysisApi } from '../api';
import { useAuth } from '../contexts/AuthContext';
import { scoreColor } from '../utils/format';
import Spinner from '../components/ui/Spinner';
import ScoreBar from '../components/ui/ScoreBar';
import UpgradeGate from '../components/ui/UpgradeGate';
import type { AnalysisData } from '../types';

const REC_CLASS: Record<string, string> = {
  BUY:  'verdict-undervalued',
  SELL: 'verdict-overvalued',
  HOLD: 'verdict-fair',
};

export default function Analysis() {
  const { hasTier } = useAuth();
  const [searchParams] = useSearchParams();
  const [ticker, setTicker] = useState(searchParams.get('ticker') ?? '');
  const [data, setData] = useState<AnalysisData | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    const t = searchParams.get('ticker');
    if (t && hasTier('PRO')) { setTicker(t); void run(t); }
  }, []);  // eslint-disable-line react-hooks/exhaustive-deps

  const run = async (t = ticker) => {
    const sym = t.trim().toUpperCase();
    if (!sym) return;
    setLoading(true);
    setError('');
    setData(null);
    try {
      setData(await analysisApi.analyze(sym));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Error running analysis.');
    } finally {
      setLoading(false);
    }
  };

  if (!hasTier('PRO')) {
    return (
      <UpgradeGate
        feature="AI Analysis"
        description="Get buy/hold/sell signals with growth, profitability, and valuation scoring."
      />
    );
  }

  return (
    <div>
      <div className="page-header">
        <h1>AI Analysis</h1>
        <p>Rule-based scoring across growth, profitability, and valuation</p>
      </div>

      <div className="card" style={{ marginBottom: 24 }}>
        <div style={{ display: 'flex', gap: 10 }}>
          <input
            type="text"
            placeholder="Ticker symbol (e.g. AAPL)"
            value={ticker}
            onChange={(e) => setTicker(e.target.value.toUpperCase())}
            onKeyDown={(e) => e.key === 'Enter' && void run()}
            style={{ flex: 1 }}
          />
          <button className="btn btn-primary" onClick={() => void run()}>Analyze →</button>
        </div>
      </div>

      {loading && <Spinner />}
      {error   && <div className="card" style={{ color: 'var(--red)' }}>{error}</div>}

      {data && !loading && (
        <>
          {/* Recommendation */}
          <div className="rec-box card" style={{ marginBottom: 20 }}>
            <div className={`rec-verdict ${REC_CLASS[data.recommendation] ?? 'verdict-fair'}`}>
              {data.recommendation}
            </div>
            <div>
              <div style={{ fontSize: 18, fontWeight: 800, marginBottom: 4 }}>{ticker.toUpperCase()}</div>
              <div className="rec-summary">{data.summary}</div>
            </div>
          </div>

          {/* Score cards */}
          <div className="ai-scores-grid">
            <OverallRing score={data.overallScore} />
            {([
              { label: 'Growth',        score: data.growthScore },
              { label: 'Profitability', score: data.profitabilityScore },
              { label: 'Valuation',     score: data.valuationScore },
            ] as { label: string; score: number }[]).map(({ label, score }) => (
              <div key={label} className="ai-score-card">
                <div className="card-title">{label} Score</div>
                <ScoreBar label={label} score={score} />
                <div style={{ fontSize: 28, fontWeight: 900, marginTop: 10, color: scoreColor(score) }}>
                  {Number(score).toFixed(1)}
                </div>
              </div>
            ))}
          </div>

          {/* Strengths & Weaknesses */}
          <div className="sw-grid" style={{ marginTop: 8 }}>
            <div className="card">
              <div className="card-title" style={{ color: 'var(--green)' }}>Strengths</div>
              {data.strengths?.length ? (
                <ul className="sw-list">
                  {data.strengths.map((s, i) => (
                    <li key={i}><span style={{ color: 'var(--green)' }}>✓</span> {s}</li>
                  ))}
                </ul>
              ) : <p className="muted">None identified</p>}
            </div>
            <div className="card">
              <div className="card-title" style={{ color: 'var(--red)' }}>Weaknesses</div>
              {data.weaknesses?.length ? (
                <ul className="sw-list">
                  {data.weaknesses.map((w, i) => (
                    <li key={i}><span style={{ color: 'var(--red)' }}>✗</span> {w}</li>
                  ))}
                </ul>
              ) : <p className="muted">None identified</p>}
            </div>
          </div>
        </>
      )}
    </div>
  );
}

function OverallRing({ score }: { score: number }) {
  const s = Number(score) || 0;
  const color = scoreColor(s);
  const r = 46;
  const circ = 2 * Math.PI * r;
  const fill = circ * (s / 10);

  return (
    <div className="ai-score-card" style={{ borderColor: `${color}22`, background: 'var(--bg-card-2)' }}>
      <div className="card-title">Overall Score</div>
      <div className="overall-score-ring">
        <svg viewBox="0 0 100 100">
          <circle cx="50" cy="50" r={r} fill="none" stroke="rgba(255,255,255,.06)" strokeWidth="7" />
          <circle
            cx="50" cy="50" r={r}
            fill="none"
            stroke={color}
            strokeWidth="7"
            strokeDasharray={`${fill.toFixed(1)} ${circ.toFixed(1)}`}
            strokeLinecap="round"
            transform="rotate(-90 50 50)"
          />
        </svg>
        <div className="overall-score-num" style={{ color }}>{s.toFixed(1)}</div>
      </div>
      <div style={{ textAlign: 'center', fontSize: 12, color: 'var(--text-2)' }}>out of 10</div>
    </div>
  );
}
