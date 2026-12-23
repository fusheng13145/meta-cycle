export type IdentityStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'DEACTIVATED';
export type UserRole = 'STUDENT' | 'ADMIN';

export interface ApiResponse<T> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export interface UserProfile {
  id: number;
  studentNo: string;
  nickname: string;
  avatarUrl?: string;
  phone?: string;
  campus?: string;
  commonLocation?: string;
  credentialUrl?: string;
  identityReviewNote?: string;
  identityStatus: IdentityStatus;
  role: UserRole;
  accountStatus: AccountStatus;
  creditScore: number;
  createdAt: string;
}

export interface AuthResult {
  token: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface RegisterPayload {
  studentNo: string;
  password: string;
  nickname?: string;
  campus?: string;
  credentialUrl?: string;
}

export interface LoginPayload {
  studentNo: string;
  password: string;
}

export interface Category {
  id: number;
  name: string;
  sortOrder: number;
}

export interface TagItem {
  id: number;
  name: string;
}

export type ConditionLevel = 'BRAND_NEW' | 'LIKE_NEW' | 'GOOD' | 'FAIR';
export type ItemStatus = 'DRAFT' | 'ON_SHELF' | 'OFF_SHELF' | 'SOLD' | 'ARCHIVED';
export type ItemFlowMode = 'ALL' | 'BUY' | 'RENT';
export type ItemSort = 'LATEST' | 'PRICE_ASC' | 'PRICE_DESC';

export interface PageResult<T> {
  records: T[];
  total: number;
  page: number;
  size: number;
}

export interface ItemSummary {
  id: number;
  title: string;
  categoryId: number;
  categoryName: string;
  conditionLevel: ConditionLevel;
  campus?: string;
  coverImageUrl?: string;
  saleEnabled: boolean;
  salePrice?: number | null;
  rentEnabled: boolean;
  dailyRent?: number | null;
  depositAmount?: number | null;
  status: ItemStatus;
  occupied: boolean;
  favorited?: boolean;
  viewCount: number;
  tags: string[];
  createdAt: string;
}

export interface SellerBrief {
  id: number;
  nickname: string;
  avatarUrl?: string;
  creditScore: number;
  identityVerified: boolean;
}

export interface ReviewBrief {
  reviewerNickname: string;
  score: number;
  content?: string;
  createdAt: string;
}

export interface ItemDetail {
  summary: ItemSummary;
  description?: string | null;
  pickupLocation?: string | null;
  imageUrls: string[];
  owner: SellerBrief;
  recentReviews: ReviewBrief[];
  canEdit: boolean;
}

export interface ItemUpsertPayload {
  categoryId: number | null;
  title: string;
  description: string;
  conditionLevel: ConditionLevel;
  campus: string;
  pickupLocation: string;
  saleEnabled: boolean;
  salePrice: number | null;
  rentEnabled: boolean;
  dailyRent: number | null;
  depositAmount: number | null;
  tags: string[];
  images: string[];
}

export interface ItemSearchParams {
  keyword?: string;
  categoryId?: number;
  minPrice?: number;
  maxPrice?: number;
  condition?: ConditionLevel;
  campus?: string;
  mode?: ItemFlowMode;
  sort?: ItemSort;
  page?: number;
  size?: number;
}

export interface ProfileUpdatePayload {
  nickname: string;
  avatarUrl: string;
  phone: string;
  campus: string;
  commonLocation: string;
}

export interface IdentityReviewItem {
  id: number;
  studentNo: string;
  nickname: string;
  campus?: string;
  credentialUrl?: string;
  identityStatus: IdentityStatus;
  identityReviewNote?: string;
  createdAt: string;
}

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly code: number,
    public readonly httpStatus?: number,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}
