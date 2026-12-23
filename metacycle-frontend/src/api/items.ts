import { request } from './http';
import type {
  ItemDetail, ItemSearchParams, ItemStatus, ItemSummary, ItemUpsertPayload, PageResult, TagItem,
} from './types';

function cleanParams<T extends object>(params: T) {
  return Object.fromEntries(Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== ''));
}

export const itemApi = {
  search: (params: ItemSearchParams) => request<PageResult<ItemSummary>>({
    method: 'GET', url: '/v1/items', params: cleanParams(params),
  }),
  mine: (params: { status?: ItemStatus; page: number; size: number }) => request<PageResult<ItemSummary>>({
    method: 'GET', url: '/v1/me/items', params: cleanParams(params),
  }),
  favorites: (params: { page: number; size: number }) => request<PageResult<ItemSummary>>({
    method: 'GET', url: '/v1/me/favorites', params,
  }),
  detail: (id: number) => request<ItemDetail>({ method: 'GET', url: `/v1/items/${id}` }),
  create: (payload: ItemUpsertPayload) => request<ItemDetail>({ method: 'POST', url: '/v1/items', data: payload }),
  update: (id: number, payload: ItemUpsertPayload) => request<ItemDetail>({
    method: 'PUT', url: `/v1/items/${id}`, data: payload,
  }),
  offShelf: (id: number) => request<ItemDetail>({ method: 'POST', url: `/v1/items/${id}/off-shelf` }),
  relist: (id: number) => request<ItemDetail>({ method: 'POST', url: `/v1/items/${id}/relist` }),
  favorite: (id: number) => request<void>({ method: 'PUT', url: `/v1/items/${id}/favorite` }),
  unfavorite: (id: number) => request<void>({ method: 'DELETE', url: `/v1/items/${id}/favorite` }),
  tags: () => request<TagItem[]>({ method: 'GET', url: '/v1/tags' }),
};
