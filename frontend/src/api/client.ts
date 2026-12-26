import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import type { ApiResponse, AuthResponse } from '../types';

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api/v1';

// Access token is intentionally kept in memory (never localStorage) for XSS defense.
let inMemoryAccessToken: string | null = null;
let onAuthCleared: (() => void) | null = null;
let refreshPromise: Promise<string | null> | null = null;

export function setAccessToken(token: string | null) {
  inMemoryAccessToken = token;
}

export function getAccessToken(): string | null {
  return inMemoryAccessToken;
}

export function registerAuthClearedHandler(fn: () => void) {
  onAuthCleared = fn;
}

function readCookie(name: string): string | null {
  const match = document.cookie.match(new RegExp('(^|;\\s*)(' + name + ')=([^;]*)'));
  return match ? decodeURIComponent(match[3]) : null;
}

export const api = axios.create({
  baseURL: API_BASE,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
    'X-Requested-With': 'AutoCare360',
  },
});

api.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  if (inMemoryAccessToken) {
    config.headers.Authorization = `Bearer ${inMemoryAccessToken}`;
  }
  const xsrf = readCookie('XSRF-TOKEN');
  if (xsrf) {
    config.headers['X-XSRF-TOKEN'] = xsrf;
  }
  return config;
});

export async function silentRefresh(): Promise<string | null> {
  if (refreshPromise) return refreshPromise;
  refreshPromise = (async () => {
    try {
      const xsrf = readCookie('XSRF-TOKEN');
      const res = await axios.post<ApiResponse<AuthResponse>>(
        `${API_BASE}/auth/refresh`,
        {},
        {
          withCredentials: true,
          headers: {
            'X-Requested-With': 'AutoCare360',
            ...(xsrf ? { 'X-XSRF-TOKEN': xsrf } : {}),
          },
        }
      );
      const token = res.data?.data?.accessToken ?? null;
      inMemoryAccessToken = token;
      return token;
    } catch {
      inMemoryAccessToken = null;
      return null;
    } finally {
      refreshPromise = null;
    }
  })();
  return refreshPromise;
}

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown>>) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const isAuthRoute =
      original?.url?.includes('/auth/login') ||
      original?.url?.includes('/auth/register') ||
      original?.url?.includes('/auth/refresh');

    if (error.response?.status === 401 && original && !original._retry && !isAuthRoute) {
      original._retry = true;
      const newToken = await silentRefresh();
      if (newToken) {
        original.headers.Authorization = `Bearer ${newToken}`;
        return api(original);
      }
      if (onAuthCleared) onAuthCleared();
    }
    return Promise.reject(error);
  }
);

export function getApiError(err: unknown, fallback = 'Something went wrong.'): string {
  if (axios.isAxiosError(err)) {
    const data = err.response?.data as ApiResponse<unknown> | undefined;
    if (data?.errors && Object.keys(data.errors).length > 0) {
      const first = Object.values(data.errors)[0];
      return first || data.message || fallback;
    }
    return data?.message || err.message || fallback;
  }
  return err instanceof Error ? err.message : fallback;
}
