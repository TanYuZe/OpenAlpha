// ── Token helpers ──────────────────────────────────────────────
export const tokenStore = {
  get: ()    => localStorage.getItem('oa_token'),
  set: (t)   => localStorage.setItem('oa_token', t),
  clear: ()  => localStorage.removeItem('oa_token'),
};

export const userStore = {
  get: () => { try { return JSON.parse(localStorage.getItem('oa_user') || 'null'); } catch { return null; } },
  set: (u) => localStorage.setItem('oa_user', JSON.stringify(u)),
  clear: () => localStorage.removeItem('oa_user'),
};

// ── Base fetch ─────────────────────────────────────────────────
async function request(method, path, body = null, auth = true) {
  const headers = { 'Content-Type': 'application/json' };
  if (auth) {
    const tok = tokenStore.get();
    if (tok) headers['Authorization'] = `Bearer ${tok}`;
  }

  const res = await fetch(path, { method, headers, body: body ? JSON.stringify(body) : null });

  if (res.status === 204) return null;

  let data;
  try { data = await res.json(); } catch { data = null; }

  if (!res.ok) {
    const err = new Error(data?.message || `HTTP ${res.status}`);
    err.status = res.status;
    throw err;
  }
  return data;
}

const get  = (path)        => request('GET',  path);
const post = (path, body)  => request('POST', path, body);

// ── Auth ───────────────────────────────────────────────────────
export const authApi = {
  login: (email, password) =>
    request('POST', '/auth/login', { email, password }, false),
  register: (email, password) =>
    request('POST', '/auth/register', { email, password }, false),
};

// ── Stocks ────────────────────────────────────────────────────
export const stocksApi = {
  quote:      (ticker) => get(`/stocks/${ticker.toUpperCase()}`),
  financials: (ticker) => get(`/stocks/${ticker.toUpperCase()}/financials`),
};

// ── Compare ───────────────────────────────────────────────────
export const compareApi = {
  stocks: (tickers) => {
    const q = tickers.map(t => `tickers=${t.toUpperCase()}`).join('&');
    return get(`/compare/?${q}`);
  },
};

// ── Portfolio ─────────────────────────────────────────────────
export const portfolioApi = {
  list:       ()         => get('/portfolio/'),
  get:        (id)       => get(`/portfolio/${id}`),
  create:     (name)     => post('/portfolio/create', { name }),
  addHolding: (id, data) => post(`/portfolio/${id}/add-stock`, data),
};

// ── AI Analysis ───────────────────────────────────────────────
export const analysisApi = {
  analyze: (ticker) => post(`/ai/analyze/${ticker.toUpperCase()}`, {}),
};

// ── DCF Valuation ─────────────────────────────────────────────
export const valuationApi = {
  dcf: (params) => post('/valuation/dcf', params),
};
