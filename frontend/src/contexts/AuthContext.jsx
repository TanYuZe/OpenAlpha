import React, { createContext, useContext, useState, useCallback } from 'react';
import { authApi, tokenStore, userStore } from '../api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => userStore.get());

  const isAuthenticated = !!user && !!tokenStore.get();

  const tierOrder = { FREE: 0, PRO: 1, ENTERPRISE: 2 };
  const hasTier = useCallback(
    (required) => (tierOrder[user?.tier] ?? 0) >= (tierOrder[required] ?? 0),
    [user]
  );

  const login = useCallback(async (email, password) => {
    const data = await authApi.login(email, password);
    tokenStore.set(data.token);
    const u = { email: data.email, tier: data.subscriptionTier };
    userStore.set(u);
    setUser(u);
    return data;
  }, []);

  const register = useCallback(async (email, password) => {
    const data = await authApi.register(email, password);
    tokenStore.set(data.token);
    const u = { email: data.email, tier: data.subscriptionTier };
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

export const useAuth = () => useContext(AuthContext);
