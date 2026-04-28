import type { AuthResponse, Portfolio, StockData, FinancialsData, AnalysisData, DcfResult, NewsPage } from '../types';

// ── Custom error ────────────────────────────────────────────────
export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

// ── Token helpers ───────────────────────────────────────────────
export const tokenStore = {
  get: (): string | null => localStorage.getItem('oa_token'),
  set: (t: string): void => { localStorage.setItem('oa_token', t); },
  clear: (): void => { localStorage.removeItem('oa_token'); },
};

export const userStore = {
  get: () => {
    try { return JSON.parse(localStorage.getItem('oa_user') || 'null'); }
    catch { return null; }
  },
  set: (u: unknown): void => { localStorage.setItem('oa_user', JSON.stringify(u)); },
  clear: (): void => { localStorage.removeItem('oa_user'); },
};

// ── Base fetch ──────────────────────────────────────────────────
async function request<T>(method: string, path: string, body: unknown = null, auth = true): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  if (auth) {
    const tok = tokenStore.get();
    if (tok) headers['Authorization'] = `Bearer ${tok}`;
  }

  const res = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : null });

  if (res.status === 204) return null as T;

  let data: { message?: string } | null;
  try { data = await res.json(); } catch { data = null; }

  if (!res.ok) {
    throw new ApiError(data?.message ?? `HTTP ${res.status}`, res.status);
  }
  return data as T;
}

const get  = <T>(path: string) => request<T>('GET', path);
const post = <T>(path: string, body: unknown) => request<T>('POST', path, body);

// ── Auth ────────────────────────────────────────────────────────
export const authApi = {
  login:    (email: string, password: string) =>
    request<AuthResponse>('POST', '/auth/login', { email, password }, false),
  register: (email: string, password: string) =>
    request<AuthResponse>('POST', '/auth/register', { email, password }, false),
};

// ── Stocks ──────────────────────────────────────────────────────
export const stocksApi = {
  quote:      (ticker: string) => get<StockData>(`/stocks/${ticker.toUpperCase()}`),
  financials: (ticker: string) => get<FinancialsData>(`/stocks/${ticker.toUpperCase()}/financials`),
  news:       (ticker: string, page = 0, size = 10) =>
    get<NewsPage>(`/stocks/${ticker.toUpperCase()}/news?page=${page}&size=${size}`),
};

// ── Compare ─────────────────────────────────────────────────────
export const compareApi = {
  stocks: (tickers: string[]) => {
    const q = tickers.map(t => `tickers=${t.toUpperCase()}`).join('&');
    return get<StockData[]>(`/compare/?${q}`);
  },
};

// ── Portfolio ───────────────────────────────────────────────────
export const portfolioApi = {
  list:       ()                              => get<Portfolio[]>('/portfolio/'),
  get:        (id: string)                    => get<Portfolio>(`/portfolio/${id}`),
  create:     (name: string)                  => post<Portfolio>('/portfolio/create', { name }),
  addHolding: (id: string, data: unknown)     => post<Portfolio>(`/portfolio/${id}/add-stock`, data),
};

// ── AI Analysis ─────────────────────────────────────────────────
export const analysisApi = {
  analyze: (ticker: string) => post<AnalysisData>(`/ai/analyze/${ticker.toUpperCase()}`, {}),
};

// ── DCF Valuation ────────────────────────────────────────────────
export const valuationApi = {
  dcf: (params: unknown) => post<DcfResult>('/valuation/dcf', params),
};
