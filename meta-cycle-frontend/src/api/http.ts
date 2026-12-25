import axios, { type AxiosRequestConfig } from 'axios';
import { ApiError, type ApiResponse } from './types';

const TOKEN_KEY = 'meta-cycle_token';

export const tokenStorage = {
  get: () => window.localStorage.getItem(TOKEN_KEY),
  set: (token: string) => window.localStorage.setItem(TOKEN_KEY, token),
  clear: () => window.localStorage.removeItem(TOKEN_KEY),
};

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
});

http.interceptors.request.use((config) => {
  const token = tokenStorage.get();
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`);
  }
  return config;
});

http.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResponse<unknown> | undefined;
    if (body && typeof body.code === 'number' && body.code !== 0) {
      return Promise.reject(new ApiError(body.message, body.code, response.status));
    }
    return response;
  },
  (error: unknown) => {
    if (axios.isAxiosError(error)) {
      const body = error.response?.data as Partial<ApiResponse<unknown>> | undefined;
      const message = body?.message
        || (error.response ? `请求失败（HTTP ${error.response.status}）` : '无法连接后端服务，请检查后端是否已启动');
      const code = body?.code ?? (error.response?.status || -1) * 100;
      if (error.response?.status === 401) {
        tokenStorage.clear();
      }
      return Promise.reject(new ApiError(message, code, error.response?.status));
    }
    return Promise.reject(new ApiError('网络请求异常', -1));
  },
);

export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const response = await http.request<ApiResponse<T>>(config);
  return response.data.data;
}
