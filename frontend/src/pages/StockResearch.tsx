import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { stocksApi } from '../api';
import { fmt, pctClass } from '../utils/format';
import Spinner from '../components/ui/Spinner';
import type { StockData, FinancialsData, YearlyFinancial, NewsItem, NewsPage } from '../types';

const RECENT_KEY = 'oa_recent';
function addRecent(ticker: string): void {
  const prev: string[] = JSON.parse(localStorage.getItem(RECENT_KEY) || '[]');
  const next = [ticker, ...prev.filter(t => t !== ticker)].slice(0, 8);
  localStorage.setItem(RECENT_KEY, JSON.stringify(next));
}

export default function StockResearch() {
  const { ticker: routeTicker } = useParams<{ ticker?: string }>();
  const navigate = useNavigate();
  const [input, setInput] = useState(routeTicker ?? '');
  const [data, setData] = useState<StockData | null>(null);
  const [financials, setFinancials] = useState<FinancialsData | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (routeTicker) {
      setInput(routeTicker.toUpperCase());
      load(routeTicker.toUpperCase());
    }
  }, [routeTicker]);  // eslint-disable-line react-hooks/exhaustive-deps

  const load = async (ticker: string) => {
    setLoading(true);
    setError('');
    setData(null);
    setFinancials(null);
    try {
      const [quote, fin] = await Promise.allSettled([
        stocksApi.quote(ticker),
        stocksApi.financials(ticker),
      ]);
      if (quote.status === 'fulfilled') {
        setData(quote.value);
        addRecent(ticker);
      } else {
        setError((quote.reason as Error).message);
      }
      if (fin.status === 'fulfilled') setFinancials(fin.value);
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = () => {
    const t = input.trim().toUpperCase();
    if (t) navigate(`/stocks/${t}`);
  };

  return (
    <div>
      <div className="page-header">
        <h1>Stock Research</h1>
        <p>Real-time quotes and fundamental analysis</p>
      </div>

      <div className="card" style={{ marginBottom: 24 }}>
        <div style={{ display: 'flex', gap: 10 }}>
          <input
            type="text"
            placeholder="Ticker symbol (e.g. AAPL)"
            value={input}
            onChange={(e) => setInput(e.target.value.toUpperCase())}
            onKeyDown={(e) => e.key === 'Enter' && handleSearch()}
            style={{ flex: 1, fontSize: 16, fontWeight: 600 }}
          />
          <button className="btn btn-primary" onClick={handleSearch}>Research →</button>
        </div>
      </div>

      {loading && <Spinner />}
      {error  && <div className="card" style={{ color: 'var(--red)' }}>{error}</div>}

      {data && !loading && (
        <>
          <StockHeader data={data} />
          <MetricsGrid data={data} />
          {financials && <FinancialsTable fin={financials} />}
          <StockNews ticker={data.ticker} />
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap', marginTop: 8 }}>
            <button className="btn btn-ghost" onClick={() => navigate('/compare')}>Compare with others</button>
            <button className="btn btn-ghost" onClick={() => navigate(`/analysis?ticker=${data.ticker}`)}>⚡ AI Analysis</button>
            <button className="btn btn-ghost" onClick={() => navigate('/valuation')}>⚖ DCF Valuation</button>
          </div>
        </>
      )}
    </div>
  );
}

const NEWS_PAGE_SIZE = 5;

function StockNews({ ticker }: { ticker: string }) {
  const [newsPage, setNewsPage] = useState<NewsPage | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    setPage(0);
  }, [ticker]);

  useEffect(() => {
    setLoading(true);
    setError('');
    stocksApi.news(ticker, page, NEWS_PAGE_SIZE)
      .then(setNewsPage)
      .catch((e: Error) => setError(e.message))
      .finally(() => setLoading(false));
  }, [ticker, page]);

  const formatDate = (epoch?: number) => {
    if (!epoch) return '';
    return new Date(epoch * 1000).toLocaleDateString('en-US', {
      month: 'short', day: 'numeric', year: 'numeric',
    });
  };

  return (
    <div className="card" style={{ marginTop: 20 }}>
      <div className="card-title" style={{ marginBottom: 12 }}>Latest News</div>

      {loading && <Spinner />}
      {error && <div style={{ color: 'var(--red)', fontSize: 14 }}>{error}</div>}

      {!loading && newsPage && newsPage.content.length === 0 && (
        <div style={{ color: 'var(--text-2)', fontSize: 14 }}>No news available for {ticker}.</div>
      )}

      {!loading && newsPage && newsPage.content.length > 0 && (
        <>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            {newsPage.content.map((item: NewsItem, i: number) => (
              <a
                key={item.uuid ?? i}
                href={item.link}
                target="_blank"
                rel="noopener noreferrer"
                style={{ display: 'flex', gap: 12, textDecoration: 'none', color: 'inherit', borderBottom: '1px solid var(--border)', paddingBottom: 12 }}
              >
                {item.thumbnail && (
                  <img
                    src={item.thumbnail}
                    alt=""
                    style={{ width: 72, height: 72, objectFit: 'cover', borderRadius: 6, flexShrink: 0 }}
                    onError={(e) => { (e.currentTarget as HTMLImageElement).style.display = 'none'; }}
                  />
                )}
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontWeight: 600, fontSize: 14, lineHeight: 1.4, marginBottom: 4, color: 'var(--text-1)' }}>
                    {item.title}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-2)' }}>
                    {item.publisher && <span>{item.publisher}</span>}
                    {item.publisher && item.publishedAt && <span style={{ margin: '0 6px' }}>·</span>}
                    {item.publishedAt && <span>{formatDate(item.publishedAt)}</span>}
                  </div>
                </div>
              </a>
            ))}
          </div>

          {newsPage.totalPages > 1 && (
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginTop: 16 }}>
              <button
                className="btn btn-ghost"
                onClick={() => setPage(p => Math.max(0, p - 1))}
                disabled={page === 0}
              >
                ← Prev
              </button>
              <span style={{ fontSize: 13, color: 'var(--text-2)' }}>
                Page {page + 1} of {newsPage.totalPages}
              </span>
              <button
                className="btn btn-ghost"
                onClick={() => setPage(p => Math.min(newsPage.totalPages - 1, p + 1))}
                disabled={page >= newsPage.totalPages - 1}
              >
                Next →
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}

function StockHeader({ data }: { data: StockData }) {
  const chg = Number(data.priceChangePercent ?? 0);
  return (
    <div className="stock-header">
      <div className="stock-header-left">
        <div className="stock-ticker">{data.ticker}</div>
        <div className="stock-name">{data.companyName ?? data.ticker}</div>
        <div>
          <span className="stock-price">{fmt.usd(data.currentPrice)}</span>
          <span className={`stock-change ${chg >= 0 ? 'positive' : 'negative'}`}>
            {chg >= 0 ? '+' : ''}{fmt.num(data.priceChange)} ({chg >= 0 ? '+' : ''}{fmt.num(data.priceChangePercent)}%)
          </span>
        </div>
      </div>
      <div className="stock-header-metrics">
        {([
          ['52W High',   fmt.usd(data.fiftyTwoWeekHigh)],
          ['52W Low',    fmt.usd(data.fiftyTwoWeekLow)],
          ['PEG Ratio',  fmt.num(data.pegRatio)],
          ['Market Cap', fmt.big(data.marketCap)],
          ['Volume',     data.volume != null ? Number(data.volume).toLocaleString() : '—'],
          ['Sector',     data.sector ?? '—'],
        ] as [string, string][]).map(([label, value]) => (
          <div key={label} className="stock-meta-item">
            <label>{label}</label>
            <span>{value}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

function MetricsGrid({ data }: { data: StockData }) {
  const metrics: [string, string][] = [
    ['P/E Ratio',      fmt.x(data.peRatio)],
    ['EPS (TTM)',      fmt.usd(data.eps)],
    ['Dividend Yield', data.dividendYield != null ? `${Number(data.dividendYield).toFixed(2)}%` : '—'],
    ['PEG Ratio',      fmt.num(data.pegRatio)],
    ['Price/Book',     fmt.x(data.priceToBook)],
    ['Profit Margin',  data.profitMargin != null ? `${(data.profitMargin * 100).toFixed(1)}%` : '—'],
    ['Revenue',        fmt.big(data.revenue)],
    ['Gross Profit',   fmt.big(data.grossProfit)],
    ['Free Cash Flow', fmt.big(data.freeCashFlow)],
    ['Beta',           fmt.num(data.beta)],
    ['Analyst Target', fmt.usd(data.targetMeanPrice)],
    ['Employees',      data.fullTimeEmployees != null ? Number(data.fullTimeEmployees).toLocaleString() : '—'],
  ];
  return (
    <div className="metrics-grid">
      {metrics.map(([label, value]) => (
        <div key={label} className="metric-card">
          <div className="metric-label">{label}</div>
          <div className="metric-value">{value}</div>
        </div>
      ))}
    </div>
  );
}

interface FinRow {
  label: string;
  key: keyof YearlyFinancial;
  f: (v: number | null | undefined) => string;
}

function FinancialsTable({ fin }: { fin: FinancialsData }) {
  const years = fin.yearlyFinancials ?? [];
  if (!years.length) return null;

  const rows: FinRow[] = [
    { label: 'Revenue',          key: 'totalRevenue',      f: fmt.big },
    { label: 'Gross Profit',     key: 'grossProfit',       f: fmt.big },
    { label: 'Operating Income', key: 'operatingIncome',   f: fmt.big },
    { label: 'Net Income',       key: 'netIncome',         f: fmt.big },
    { label: 'Operating CF',     key: 'operatingCashFlow', f: fmt.big },
    { label: 'Free Cash Flow',   key: 'freeCashFlow',      f: fmt.big },
  ];

  return (
    <div className="card" style={{ marginTop: 20 }}>
      <div className="card-title">Financial History</div>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Metric</th>
              {years.map(y => <th key={y.year} style={{ textAlign: 'right' }}>{y.year}</th>)}
            </tr>
          </thead>
          <tbody>
            {rows.map(({ label, key, f }) => (
              <tr key={label}>
                <td style={{ fontWeight: 600, color: 'var(--text-2)' }}>{label}</td>
                {years.map(y => {
                  const v = y[key] as number | undefined;
                  return (
                    <td key={y.year} style={{ textAlign: 'right' }} className={typeof v === 'number' ? pctClass(v) : ''}>
                      {f(v)}
                    </td>
                  );
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
