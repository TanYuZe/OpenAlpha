import { useState, useEffect, useRef } from 'react';
import AuthModal from '../components/layout/AuthModal';

type Tab = 'login' | 'register';

const PHRASES = ['a Professional', 'an Analyst', 'a Fund Manager', 'an Alpha Seeker'];

interface TypewriterState {
  pi: number;
  ci: number;
  deleting: boolean;
}

function useTypewriter(phrases: string[]): string {
  const [text, setText] = useState('');
  const state = useRef<TypewriterState>({ pi: 0, ci: 0, deleting: false });

  useEffect(() => {
    let timer: ReturnType<typeof setTimeout>;
    function tick() {
      const { pi, ci, deleting } = state.current;
      const phrase = phrases[pi % phrases.length];
      if (!deleting) {
        const next = ci + 1;
        setText(phrase.slice(0, next));
        if (next === phrase.length) {
          state.current.deleting = true;
          timer = setTimeout(tick, 2000);
          return;
        }
        state.current.ci = next;
        timer = setTimeout(tick, 90);
      } else {
        const next = ci - 1;
        setText(phrase.slice(0, next));
        if (next === 0) {
          state.current = { pi: pi + 1, ci: 0, deleting: false };
          timer = setTimeout(tick, 300);
          return;
        }
        state.current.ci = next;
        timer = setTimeout(tick, 45);
      }
    }
    timer = setTimeout(tick, 500);
    return () => clearTimeout(timer);
  }, []);  // eslint-disable-line react-hooks/exhaustive-deps

  return text;
}

export default function Landing() {
  const [modal, setModal] = useState<Tab | null>(null);
  const typeText = useTypewriter(PHRASES);

  return (
    <>
      <div className="landing">
        {/* Nav */}
        <nav className="landing-nav">
          <div className="landing-nav-inner">
            <div className="logo">
              <span className="logo-mark">α</span>
              <span className="logo-text">OpenAlpha</span>
            </div>
            <div className="landing-nav-links">
              <a href="#features">Features</a>
              <a href="#pricing">Pricing</a>
              <button className="btn btn-ghost" onClick={() => setModal('login')}>Sign In</button>
              <button className="btn btn-primary" onClick={() => setModal('register')}>Get Started</button>
            </div>
          </div>
        </nav>

        {/* Hero */}
        <section className="hero">
          <div className="hero-glow" />
          <div className="hero-content">
            <div className="hero-badge">
              <span className="ai-dot" />
              Powered by AI &amp; Fundamental Analysis
            </div>
            <h1 className="hero-title">
              Research Stocks Like<br />
              <span className="gradient-text">{typeText || '\u00a0'}</span>
            </h1>
            <p className="hero-subtitle">
              Real-time market data, AI-powered analysis, DCF valuation models,
              and portfolio tracking — all in one platform built for serious investors.
            </p>
            <div className="hero-cta">
              <button className="btn btn-primary btn-lg" onClick={() => setModal('register')}>
                Start Free Today
              </button>
              <button className="btn btn-ghost btn-lg" onClick={() => setModal('login')}>
                Sign In →
              </button>
            </div>
            <p className="hero-note">No credit card required · Free plan available</p>
          </div>

          <div className="hero-visual">
            <div className="mock-card">
              <div className="mock-ticker">
                <span className="mock-symbol">AAPL</span>
                <span className="mock-price">$189.30</span>
                <span className="mock-change positive">+2.14%</span>
              </div>
              <div className="mock-metrics">
                {([['P/E', '29.4x'], ['EPS', '$6.43'], ['MktCap', '$2.9T'], ['Rev Growth', '+8.1%']] as [string, string][]).map(([k, v]) => (
                  <div key={k} className="mock-metric">
                    <span>{k}</span>
                    <b className={k === 'Rev Growth' ? 'positive' : ''}>{v}</b>
                  </div>
                ))}
              </div>
              <div className="mock-ai-badge">
                <span className="ai-dot" />
                AI Score: <b>8.2 / 10</b> · BUY
              </div>
            </div>
          </div>
        </section>

        {/* Features */}
        <section className="features" id="features">
          <div className="section-inner">
            <h2 className="section-title">Everything you need to invest smarter</h2>
            <p className="section-sub">From real-time data to intrinsic value calculations</p>
            <div className="features-grid">
              {([
                { icon: '📈', color: 'cyan', title: 'Real-Time Stock Data',     desc: 'Quotes, financial statements, and key fundamentals updated live.' },
                { icon: '⚡', color: 'gold', title: 'AI-Powered Analysis',      desc: 'Rule-based scoring across growth, profitability, and valuation.' },
                { icon: '⚖️', color: 'cyan', title: 'DCF Valuation Models',     desc: 'Calculate intrinsic value using discounted cash flow models.' },
                { icon: '🗂️', color: 'gold', title: 'Portfolio Tracking',       desc: 'Track holdings with live P&L and total portfolio performance.' },
                { icon: '🔀', color: 'cyan', title: 'Side-by-Side Comparison',  desc: 'Compare up to 5 stocks simultaneously on all key metrics.' },
                { icon: '🔒', color: 'gold', title: 'Subscription Tiers',       desc: 'Free for basics, PRO for AI and unlimited portfolios.' },
              ] as { icon: string; color: string; title: string; desc: string }[]).map(({ icon, color, title, desc }) => (
                <div key={title} className="feature-card">
                  <div className={`feature-icon ${color}`}>{icon}</div>
                  <h3>{title}</h3>
                  <p>{desc}</p>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* Pricing */}
        <section className="pricing-section" id="pricing">
          <div className="section-inner">
            <h2 className="section-title">Simple, transparent pricing</h2>
            <p className="section-sub">Upgrade when you need more power</p>
            <div className="pricing-grid">
              <PricingCard
                tier="FREE" price="$0"
                features={['Real-time stock quotes', 'Financial statements', 'Stock comparison', '1 portfolio']}
                locked={['AI Analysis', 'DCF Valuation']}
                onCta={() => setModal('register')}
                ctaLabel="Get Started Free"
              />
              <PricingCard
                tier="PRO" price="$29" featured
                features={['Everything in Free', 'AI-powered analysis', 'DCF valuation models', 'Unlimited portfolios', 'Priority support']}
                locked={['Enterprise API']}
                onCta={() => setModal('register')}
                ctaLabel="Start PRO Trial"
              />
              <PricingCard
                tier="ENTERPRISE" price="$99"
                features={['Everything in PRO', 'API access', 'Team accounts', 'Custom integrations', 'Dedicated support', 'SLA guarantees']}
                locked={[]}
                onCta={() => setModal('register')}
                ctaLabel="Contact Sales"
              />
            </div>
          </div>
        </section>

        <footer className="landing-footer">
          <div className="footer-inner">
            <div className="logo"><span className="logo-mark">α</span><span className="logo-text">OpenAlpha</span></div>
            <p className="footer-note">For educational and research purposes only. Not financial advice.</p>
          </div>
        </footer>
      </div>

      {modal && <AuthModal defaultTab={modal} onClose={() => setModal(null)} />}
    </>
  );
}

interface PricingCardProps {
  tier: string;
  price: string;
  featured?: boolean;
  features: string[];
  locked: string[];
  onCta: () => void;
  ctaLabel: string;
}

function PricingCard({ tier, price, featured, features, locked, onCta, ctaLabel }: PricingCardProps) {
  return (
    <div className={`pricing-card${featured ? ' featured' : ''}`}>
      {featured && <div className="pricing-badge">Most Popular</div>}
      <div className="pricing-tier">{tier}</div>
      <div className="pricing-price">{price}<span>/mo</span></div>
      <ul className="pricing-features">
        {features.map(f => <li key={f}>✓ {f}</li>)}
        {locked.map(f => <li key={f} className="dim">✗ {f}</li>)}
      </ul>
      <button className={`btn ${featured ? 'btn-primary' : 'btn-outline'} w-full`} onClick={onCta}>
        {ctaLabel}
      </button>
    </div>
  );
}
