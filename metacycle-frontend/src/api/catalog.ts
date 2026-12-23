import { request } from './http';
import type { Category } from './types';

export const catalogApi = {
  categories: () => request<Category[]>({ method: 'GET', url: '/v1/categories' }),
  health: () => request<{ status: string }>({ method: 'GET', url: '/health' }),
};
