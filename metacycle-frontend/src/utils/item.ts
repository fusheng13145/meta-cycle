import type { ConditionLevel, ItemStatus, ItemUpsertPayload } from '@/api/types';

export const conditionLabels: Record<ConditionLevel, string> = {
  BRAND_NEW: '全新未拆',
  LIKE_NEW: '99 新 / 近全新',
  GOOD: '正常使用痕迹',
  FAIR: '明显使用痕迹',
};

export const itemStatusLabels: Record<ItemStatus, string> = {
  DRAFT: '草稿',
  ON_SHELF: '上架中',
  OFF_SHELF: '已下架',
  SOLD: '已售出',
  ARCHIVED: '已归档',
};

export type ItemTagType = 'success' | 'info' | 'warning' | 'danger' | 'primary';

export function itemStatusTagType(status: ItemStatus): ItemTagType {
  if (status === 'ON_SHELF') return 'success';
  if (status === 'OFF_SHELF') return 'warning';
  return 'info';
}

export function formatMoney(value?: number | null): string {
  if (value === null || value === undefined || Number.isNaN(Number(value))) return '0.00';
  return Number(value).toFixed(2);
}

export function validateListingDraft(draft: Pick<ItemUpsertPayload, 'title' | 'saleEnabled' | 'rentEnabled'> & Partial<Pick<ItemUpsertPayload, 'salePrice' | 'dailyRent' | 'depositAmount'>>): string | null {
  if (!draft.title.trim()) return '请填写物品名称';
  if (!draft.saleEnabled && !draft.rentEnabled) return '买断与租借至少开放一种';
  if (draft.saleEnabled && (draft.salePrice === null || draft.salePrice === undefined || draft.salePrice <= 0)) {
    return '开放买断时售价必须大于 0';
  }
  if (draft.rentEnabled && (draft.dailyRent === null || draft.dailyRent === undefined || draft.dailyRent <= 0)) {
    return '开放租借时日租金必须大于 0';
  }
  if (draft.depositAmount !== null && draft.depositAmount !== undefined && draft.depositAmount < 0) {
    return '押金不能为负数';
  }
  return null;
}
