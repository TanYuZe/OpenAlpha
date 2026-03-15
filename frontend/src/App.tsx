import type { ReactNode } from 'react';
import { Routes, Route, Navigate } from 'react-router-dom';
import { useAuth } from './contexts/AuthContext';
import Layout from './components/layout/Layout';
import Landing from './pages/Landing';
import Dashboard from './pages/Dashboard';
import StockResearch from './pages/StockResearch';
import Compare from './pages/Compare';
import Portfolio from './pages/Portfolio';
import Analysis from './pages/Analysis';
import Valuation from './pages/Valuation';

function ProtectedRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth();
  return isAuthenticated ? <>{children}</> : <Navigate to="/" replace />;
}

function PublicRoute({ children }: { children: ReactNode }) {
  const { isAuthenticated } = useAuth();
  return isAuthenticated ? <Navigate to="/dashboard" replace /> : <>{children}</>;
}

export default function App() {
  return (
    <Routes>
      <Route
        path="/"
        element={
          <PublicRoute>
            <Landing />
          </PublicRoute>
        }
      />
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route path="dashboard"      element={<Dashboard />} />
        <Route path="stocks"         element={<StockResearch />} />
        <Route path="stocks/:ticker" element={<StockResearch />} />
        <Route path="compare"        element={<Compare />} />
        <Route path="portfolio"      element={<Portfolio />} />
        <Route path="portfolio/:id"  element={<Portfolio />} />
        <Route path="analysis"       element={<Analysis />} />
        <Route path="valuation"      element={<Valuation />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
