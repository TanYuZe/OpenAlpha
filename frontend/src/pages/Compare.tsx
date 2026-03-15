import React, { useState } from 'react';
import { compareApi } from '../api';
import { fmt, pctClass } from '../utils/format';
import Spinner from '../components/ui/Spinner';
import { useToast } from '../contexts/ToastContext';
import type { StockData } from '../types';

type FormatFn = (v: number | null | undefined) => React.ReactNode;

interface MetricDef {
  label: string;
  key: keyof StockData;
  f: FormatFn;
}

const METRICS: MetricDef[] = [
  { label: 'Price',          key: 'currentPrice',       f: fmt.usd },
  { label: 'Change %',       key: 'priceChangePercent', f: (v) => <span className={pctClass(v as number)}>{fmt.pct(v as number)}</span> },
  { label: 'Market Cap',     key: 'marketCap',          f: fmt.big },
  { label: 'P/E Ratio',      key: 'peRatio',            f: fmt.x   },
  { label: 'EPS',            key: 'eps',                f: fmt.usd },
  { label: 'PEG Ratio',      key: 'pegRatio',           f: fmt.num },
  { label: 'Revenue',        key: 'revenue',            f: fmt.big },
  { label: 'Gross Profit',   key: 'grossProfit',        f: fmt.big },
  { label: 'Free Cash Flow', key: 'freeCashFlow',       f: fmt.big },
  { label: 'Profit Margin',  key: 'profitMargin',       f: (v) => v != null ? `${((v as number) * 100).toFixed(1)}%` : '—' },
  { label: 'Dividend Yield', key: 'dividendYield',      f: (v) => v != null ? `${(v as number).toFixed(2)}%` : '—' },
  { label: 'Beta',           key: 'beta',               f: fmt.num },
  { label: '52W High',       key: 'fiftyTwoWeekHigh',   f: fmt.usd },
  { label: '52W Low',        key: 'fiftyTwoWeekLow',    f: fmt.usd },
];

export default function Compare() {
  const [tickers, setTickers] = useState(['', '', '', '', '']);
  const [results, setResults] = useState<StockData[] | null>(null);
  const [loading, setLoading] = useState(false);
  const { toast } = useToast();

  const update = (i: number, val: string) => {
    setTickers(prev => prev.map((t, idx) => idx === i ? val.toUpperCase() : t));
  };

  const run = async () => {
    const valid = tickers.map(t => t.trim()).filter(Boolean);
    if (valid.length < 2) { toast('Enter at least 2 tickers.', 'error'); return; }
    setLoading(true);
    setResults(null);
    try {
      const data = await compareApi.stocks(valid);
      setResults(data);
    } catch (e) {
      toast(e instanceof Error ? e.message : 'Error comparing stocks.', 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <h1>Stock Comparison</h1>
        <p>Compare up to 5 stocks side by side on key fundamentals</p>
      </div>

      <div className="card" style={{ marginBottom: 24 }}>
        <div className="compare-inputs">
          {tickers.map((t, i) => (
            <div key={i} className="compare-input-group">
              <label>Stock {i + 1}</label>
              <input
                type="text"
                placeholder={i < 2 ? (['AAPL', 'MSFT'] as string[])[i] : 'Optional'}
                value={t}
                onChange={(e) => update(i, e.target.value)}
                onKeyDown={(e) => e.key === 'Enter' && run()}
              />
            </div>
          ))}
          <div style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button className="btn btn-primary" onClick={run}>Compare →</button>
          </div>
        </div>
      </div>

      {loading && <Spinner />}

      {results && !loading && (
        <div className="card">
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Metric</th>
                  {results.map(d => (
                    <th key={d.ticker} style={{ textAlign: 'center' }}>
                      <div style={{ fontSize: 16, fontWeight: 800, color: 'var(--cyan)' }}>{d.ticker}</div>
                      <div style={{ fontSize: 11, fontWeight: 400, color: 'var(--text-2)', marginTop: 2 }}>
                        {d.companyName ?? ''}
                      </div>
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {METRICS.map(({ label, key, f }) => (
                  <tr key={label}>
                    <td style={{ fontWeight: 600, color: 'var(--text-2)', whiteSpace: 'nowrap' }}>{label}</td>
                    {results.map(d => (
                      <td key={d.ticker} style={{ textAlign: 'center' }}>{f(d[key] as number | null | undefined)}</td>
                    ))}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
