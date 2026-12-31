import axios, { type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import type { ApiError, ApiResponse } from '../types/api.ts';

declare module 'axios' {
  interface AxiosRequestConfig {
    /** 401 응답을 받아도 토큰을 재발급하지 않는다. */
    skipAuthRefresh?: boolean;
  }
}

type RetriableRequest = InternalAxiosRequestConfig & { _retry?: boolean };

const client = axios.create({
  baseURL: '/api',
  timeout: 10000,
  withCredentials: true,
});

let refreshRequest: Promise<AxiosResponse<ApiResponse<null>>> | null = null;

export function refreshAccessToken() {
  if (!refreshRequest) {
    refreshRequest = client.post<ApiResponse<null>>('/auth/refresh', null, { skipAuthRefresh: true })
      .finally(() => {
        refreshRequest = null;
      });
  }

  return refreshRequest;
}

client.interceptors.response.use(
  (response) => response,
  async (error: ApiError) => {
    const originalRequest = error.config as RetriableRequest | undefined;
    const isUnauthorized = error.response?.status === 401;
    const isLoginRequest = originalRequest?.url === '/auth/login';

    if ((error.response?.data?.data as { maintenance?: boolean } | null | undefined)?.maintenance === true) {
      window.dispatchEvent(new Event('interview:maintenance'));
    }

    if (isUnauthorized && originalRequest && !isLoginRequest
      && !originalRequest.skipAuthRefresh && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        await refreshAccessToken();
        return client(originalRequest);
      } catch {
        window.dispatchEvent(new Event('auth:unauthorized'));
      }
    } else if (isUnauthorized && !isLoginRequest && !originalRequest?.skipAuthRefresh) {
      window.dispatchEvent(new Event('auth:unauthorized'));
    }

    return Promise.reject(error);
  },
);

export default client;
