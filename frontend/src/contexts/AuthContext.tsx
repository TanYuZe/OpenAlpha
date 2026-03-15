import { createContext, useContext, useState, useCallback, type ReactNode } from 'react';
import { authApi, tokenStore, userStore } from '../api';
import type { User } from '../types';

interface AuthContextValue {
  user: User | null;
  isAuthenticated: boolean;
  hasTier: (required: string) => boolean;
  login: (email: string, password: string) => Promise<unknown>;
  register: (email: string, password: string) => Promise<unknown>;
  logout: () => void;
}

const AuthContext = createContext<AuthContextValue | null>(null);

const TIER_ORDER: Record<string, number> = { FREE: 0, PRO: 1, ENTERPRISE: 2 };

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(() => userStore.get());

  const isAuthenticated = !!user && !!tokenStore.get();

  const hasTier = useCallback(
    (required: string) => (TIER_ORDER[user?.tier ?? ''] ?? 0) >= (TIER_ORDER[required] ?? 0),
    [user]
  );

  const login = useCallback(async (email: string, password: string) => {
    const data = await authApi.login(email, password);
    tokenStore.set(data.token);
    const u: User = { email: data.email, tier: data.subscriptionTier };
    userStore.set(u);
    setUser(u);
    return data;
  }, []);

  const register = useCallback(async (email: string, password: string) => {
    const data = await authApi.register(email, password);
    tokenStore.set(data.token);
    const u: User = { email: data.email, tier: data.subscriptionTier };
    userStore.set(u);
    setUser(u);
    return data;
  }, []);

  const logout = useCallback(() => {
    tokenStore.clear();
    userStore.clear();
    setUser(null);
  }, []);

  return (
    <AuthContext.Provider value={{ user, isAuthenticated, hasTier, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = (): AuthContextValue => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used within AuthProvider');
  return ctx;
};
