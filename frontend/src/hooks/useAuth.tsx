import { useCallback, useState } from 'react';
import { login as apiLogin, register as apiRegister } from '../api/auth';
import { getStoredToken, setStoredToken } from '../api/client';
import type { AuthResponse, LoginRequest, RegisterRequest, UserSummaryResponse } from '../types/domain';

const USER_STORAGE_KEY = 'slotledger_user';

function loadStoredUser(): UserSummaryResponse | null {
  const raw = localStorage.getItem(USER_STORAGE_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as UserSummaryResponse;
  } catch {
    return null;
  }
}

export function useAuth() {
  const [user, setUser] = useState<UserSummaryResponse | null>(() => {
    return getStoredToken() ? loadStoredUser() : null;
  });

  const applyAuth = useCallback((res: AuthResponse) => {
    setStoredToken(res.accessToken);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(res.user));
    setUser(res.user);
  }, []);

  const login = useCallback(
    async (payload: LoginRequest) => {
      const res = await apiLogin(payload);
      applyAuth(res);
      return res;
    },
    [applyAuth],
  );

  const register = useCallback(
    async (payload: RegisterRequest) => {
      const res = await apiRegister(payload);
      applyAuth(res);
      return res;
    },
    [applyAuth],
  );

  const logout = useCallback(() => {
    setStoredToken(null);
    localStorage.removeItem(USER_STORAGE_KEY);
    setUser(null);
  }, []);

  const isPrivileged = user?.role === 'ADMIN' || user?.role === 'MANAGER';

  return {
    user,
    isAuthenticated: user !== null,
    isPrivileged,
    login,
    register,
    logout,
  };
}
