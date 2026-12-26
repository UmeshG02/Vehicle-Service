import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api, registerAuthClearedHandler, setAccessToken, silentRefresh } from '../api/client';
import type { ApiResponse, AuthResponse, Role, User } from '../types';

interface AuthContextValue {
  user: User | null;
  loading: boolean;
  login: (email: string, password: string, expectedRole?: Role) => Promise<User>;
  register: (payload: {
    fullName: string;
    email: string;
    mobileNumber: string;
    password: string;
    confirmPassword: string;
    termsAccepted: boolean;
  }) => Promise<User>;
  logout: () => Promise<void>;
  refreshUser: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | undefined>(undefined);

export function roleHomePath(role: Role): string {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'SERVICE_ADVISOR':
      return '/advisor';
    case 'MECHANIC':
      return '/mechanic';
    default:
      return '/customer';
  }
}

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);

  const clearAuth = useCallback(() => {
    setAccessToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    registerAuthClearedHandler(clearAuth);
  }, [clearAuth]);

  // Attempt silent session restoration via HttpOnly refresh cookie on boot.
  useEffect(() => {
    let mounted = true;
    (async () => {
      try {
        const token = await silentRefresh();
        if (token && mounted) {
          const res = await api.get<ApiResponse<User>>('/auth/me');
          if (mounted) setUser(res.data.data);
        }
      } catch {
        if (mounted) clearAuth();
      } finally {
        if (mounted) setLoading(false);
      }
    })();
    return () => {
      mounted = false;
    };
  }, [clearAuth]);

  const login = async (email: string, password: string, expectedRole?: Role): Promise<User> => {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/login', {
      email,
      password,
      expectedRole,
    });
    const { accessToken, user: u } = res.data.data;
    setAccessToken(accessToken);
    setUser(u);
    return u;
  };

  const register = async (payload: {
    fullName: string;
    email: string;
    mobileNumber: string;
    password: string;
    confirmPassword: string;
    termsAccepted: boolean;
  }): Promise<User> => {
    const res = await api.post<ApiResponse<AuthResponse>>('/auth/register', payload);
    const { accessToken, user: u } = res.data.data;
    setAccessToken(accessToken);
    setUser(u);
    return u;
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Ignore network errors during logout cleanup
    } finally {
      clearAuth();
    }
  };

  const refreshUser = async () => {
    const res = await api.get<ApiResponse<User>>('/auth/me');
    setUser(res.data.data);
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
