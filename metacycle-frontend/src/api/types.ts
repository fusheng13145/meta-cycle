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
