export const fmt = {
  usd: (v: number | null | undefined): string => {
    if (v == null) return '—';
    return '$' + Number(v).toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  },
  pct: (v: number | null | undefined): string => {
    if (v == null) return '—';
    const n = Number(v);
    return (n > 0 ? '+' : '') + n.toFixed(2) + '%';
  },
  big: (v: number | null | undefined): string => {
    if (v == null) return '—';
    const n = Number(v);
    if (Math.abs(n) >= 1e12) return '$' + (n / 1e12).toFixed(2) + 'T';
    if (Math.abs(n) >= 1e9)  return '$' + (n / 1e9).toFixed(2) + 'B';
    if (Math.abs(n) >= 1e6)  return '$' + (n / 1e6).toFixed(2) + 'M';
    return '$' + n.toLocaleString();
  },
  num:  (v: number | null | undefined): string => (v == null ? '—' : Number(v).toFixed(2)),
  x:    (v: number | null | undefined): string => (v == null ? '—' : Number(v).toFixed(1) + 'x'),
  int:  (v: number | null | undefined): string => (v == null ? '—' : Number(v).toLocaleString()),
};

export const pctClass = (v: number | null | undefined): string => {
  if (v == null) return '';
  return Number(v) >= 0 ? 'positive' : 'negative';
};

export const scoreColor = (score: number | null | undefined): string => {
  const s = Number(score) || 0;
  if (s >= 7) return 'var(--green)';
  if (s >= 4) return 'var(--gold)';
  return 'var(--red)';
};
