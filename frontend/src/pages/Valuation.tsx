import { useState } from 'react';
import { valuationApi } from '../api';
import { useAuth } from '../contexts/AuthContext';
import { fmt, pctClass } from '../utils/format';
import Spinner from '../components/ui/Spinner';
import UpgradeGate from '../components/ui/UpgradeGate';
import type { DcfResult } from '../types';

const VERDICT_CLASS: Record<string, string> = {
  UNDERVALUED:   'verdict-undervalued',
  OVERVALUED:    'verdict-overvalued',
  FAIRLY_VALUED: 'verdict-fair',
};

export default function Valuation() {
  const { hasTier } = useAuth();
  const [ticker, setTicker] = useState('');
  const [growthRate, setGrowthRate]   = useState(10);
  const [discountRate, setDiscount]   = useState(10);
  const [terminalRate, setTerminal]   = useState(3);
  const [years, setYears]             = useState(5);
  const [fcfOverride, setFcfOverride] = useState('');
  const [result, setResult]           = useState<DcfResult | null>(null);
  const [loading, setLoading]         = useState(false);
  const [error, setError]             = useState('');

  if (!hasTier('PRO')) {
    return (
      <UpgradeGate
        feature="DCF Valuation"
        description="Calculate the intrinsic value of any stock using discounted cash flow analysis."
      />
    );
  }

  const run = async () => {
    if (!ticker.trim()) { setError('Enter a ticker symbol.'); return; }
    setLoading(true);
    setError('');
    setResult(null);
    try {
      const body: Record<string, unknown> = {
        ticker: ticker.trim().toUpperCase(),
        revenueGrowthRate:   growthRate / 100,
        discountRate:        discountRate / 100,
        terminalGrowthRate:  terminalRate / 100,
        forecastYears:       years,
      };
      if (fcfOverride && !isNaN(parseFloat(fcfOverride))) {
        body.freeCashFlowOverride = parseFloat(fcfOverride);
      }
      setResult(await valuationApi.dcf(body));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Error running valuation.');
    } finally {
      setLoading(false);
    }
  };

  const mos = Number(result?.marginOfSafety ?? 0);
  const verdictKey = result?.verdict?.replace(' ', '_');

  return (
    <div>
      <div className="page-header">
        <h1>DCF Valuation</h1>
        <p>Discounted cash flow model to estimate intrinsic value</p>
      </div>

      <div style={{ display: 'grid', gridTemplateColumns: '340px 1fr', gap: 24, alignItems: 'start' }}
           className="dcf-layout">
        {/* Inputs */}
        <div className="card">
          <div className="card-title">Parameters</div>

          <div className="form-group">
            <label>Ticker Symbol</label>
            <input
              type="text"
              placeholder="AAPL"
              value={ticker}
              onChange={(e) => setTicker(e.target.value.toUpperCase())}
              onKeyDown={(e) => e.key === 'Enter' && void run()}
              style={{ fontSize: 16, fontWeight: 700 }}
            />
          </div>

          <SliderField
            label="Revenue Growth Rate"
            value={growthRate} min={0} max={50} step={0.5}
            display={`${growthRate}%`}
            onChange={setGrowthRate}
          />
          <SliderField
            label="Discount Rate (WACC)"
            value={discountRate} min={5} max={25} step={0.5}
            display={`${discountRate}%`}
            onChange={setDiscount}
          />
          <SliderField
            label="Terminal Growth Rate"
            value={terminalRate} min={0} max={8} step={0.5}
            display={`${terminalRate}%`}
            onChange={setTerminal}
          />
          <SliderField
            label="Forecast Years"
            value={years} min={3} max={10} step={1}
            display={`${years}`}
            onChange={setYears}
          />

          <div className="form-group" style={{ marginTop: 16 }}>
            <label>FCF Override <span className="hint">(leave blank to use reported)</span></label>
            <input
              type="number"
              placeholder="e.g. 100000000"
              value={fcfOverride}
              onChange={(e) => setFcfOverride(e.target.value)}
            />
          </div>

          {error && <div className="form-error">{error}</div>}
          <button className="btn btn-primary w-full" style={{ marginTop: 8 }} onClick={() => void run()}>
            Calculate Intrinsic Value →
          </button>
        </div>

        {/* Results */}
        <div>
          {loading && <Spinner />}

          {!loading && !result && (
            <div className="card" style={{ textAlign: 'center', padding: '50px 20px' }}>
              <div style={{ fontSize: 48, marginBottom: 16 }}>⚖️</div>
              <div style={{ fontSize: 16, color: 'var(--text-2)' }}>
                Enter parameters and click Calculate<br />to see the DCF results
              </div>
            </div>
          )}

          {result && !loading && (
            <>
              <div className="dcf-grid" style={{ marginBottom: 20 }}>
                <div className="dcf-result">
                  <div className="dcf-label">Intrinsic Value</div>
                  <div className="dcf-value gradient-text">{fmt.usd(result.intrinsicValuePerShare)}</div>
                  <div className={`dcf-verdict ${VERDICT_CLASS[verdictKey ?? ''] ?? 'verdict-fair'}`}>
                    {result.verdict?.replace('_', ' ')}
                  </div>
                </div>
                <div className="dcf-result">
                  <div className="dcf-label">Margin of Safety</div>
                  <div className={`dcf-value ${pctClass(mos)}`}>{mos.toFixed(1)}%</div>
                  <div style={{ fontSize: 13, color: 'var(--text-2)', marginTop: 10 }}>
                    Current: {fmt.usd(result.currentPrice)} · Intrinsic: {fmt.usd(result.intrinsicValuePerShare)}
                  </div>
                </div>
              </div>

              {(result.cashFlowProjections?.length ?? 0) > 0 && (
                <div className="card">
                  <div className="card-title">Cash Flow Projections</div>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr><th>Period</th><th>Projected FCF</th><th>Present Value</th></tr>
                      </thead>
                      <tbody>
                        {result.cashFlowProjections!.map((p, i) => (
                          <tr key={i}>
                            <td>Year {i + 1}</td>
                            <td className="mono">{fmt.big(p.projectedFCF)}</td>
                            <td className="mono">{fmt.big(p.presentValue)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      </div>
    </div>
  );
}

interface SliderFieldProps {
  label: string;
  value: number;
  min: number;
  max: number;
  step: number;
  display: string;
  onChange: (v: number) => void;
}

function SliderField({ label, value, min, max, step, display, onChange }: SliderFieldProps) {
  return (
    <div className="range-group">
      <div className="range-label">
        <span>{label}</span>
        <b>{display}</b>
      </div>
      <input
        type="range"
        min={min} max={max} step={step}
        value={value}
        onChange={(e) => onChange(parseFloat(e.target.value))}
      />
    </div>
  );
}
