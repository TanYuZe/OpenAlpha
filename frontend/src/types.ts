// ── Domain types ────────────────────────────────────────────────

export interface User {
  email: string;
  tier: string;
}

export interface Holding {
  ticker: string;
  shares: number;
  purchasePrice: number;
  currentPrice?: number;
  currentValue?: number;
  gainLoss?: number;
  gainLossPercentage?: number;
}

export interface Portfolio {
  id: string;
  name: string;
  holdings?: Holding[];
  totalCurrentValue?: number;
  totalCostBasis?: number;
  totalGainLoss?: number;
  totalGainLossPercentage?: number;
}

export interface StockData {
  ticker: string;
  companyName?: string;
  currentPrice?: number;
  priceChange?: number;
  priceChangePercent?: number;
  marketCap?: number;
  volume?: number;
  sector?: string;
  fiftyTwoWeekHigh?: number;
  fiftyTwoWeekLow?: number;
  peRatio?: number;
  eps?: number;
  dividendYield?: number;
  pegRatio?: number;
  priceToBook?: number;
  profitMargin?: number;
  revenue?: number;
  grossProfit?: number;
  freeCashFlow?: number;
  beta?: number;
  targetMeanPrice?: number;
  fullTimeEmployees?: number;
}

export interface YearlyFinancial {
  year: number;
  totalRevenue?: number;
  grossProfit?: number;
  operatingIncome?: number;
  netIncome?: number;
  operatingCashFlow?: number;
  freeCashFlow?: number;
  [key: string]: number | undefined;
}

export interface FinancialsData {
  yearlyFinancials?: YearlyFinancial[];
}

export interface AnalysisData {
  recommendation: string;
  summary: string;
  overallScore: number;
  growthScore: number;
  profitabilityScore: number;
  valuationScore: number;
  strengths?: string[];
  weaknesses?: string[];
}

export interface CashFlowProjection {
  projectedFCF: number;
  presentValue: number;
}

export interface DcfResult {
  intrinsicValuePerShare: number;
  currentPrice: number;
  marginOfSafety: number;
  verdict: string;
  cashFlowProjections?: CashFlowProjection[];
}

export interface AuthResponse {
  token: string;
  email: string;
  subscriptionTier: string;
}

export interface NewsItem {
  uuid?: string;
  title: string;
  publisher?: string;
  link: string;
  publishedAt?: number;
  thumbnail?: string;
}

export interface NewsPage {
  content: NewsItem[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export type ToastType = 'info' | 'success' | 'error' | 'warning';
