import { request } from './http';
import type { IdentityReviewItem, IdentityStatus, PageResult, ProfileUpdatePayload, UserProfile } from './types';

export const userApi = {
  updateProfile: (payload: ProfileUpdatePayload) => request<UserProfile>({
    method: 'PUT',
    url: '/v1/users/me',
    data: payload,
  }),
  submitCredential: (credentialUrl: string) => request<UserProfile>({
    method: 'PUT',
    url: '/v1/users/me/identity-credential',
    data: { credentialUrl },
  }),
  identityReviews: (params: { status: IdentityStatus; page: number; size: number }) => request<PageResult<IdentityReviewItem>>({
    method: 'GET',
    url: '/v1/admin/identity-reviews',
    params,
  }),
  approveIdentity: (userId: number, note: string) => request<IdentityReviewItem>({
    method: 'POST',
    url: `/v1/admin/identity-reviews/${userId}/approve`,
    data: { note },
  }),
  rejectIdentity: (userId: number, note: string) => request<IdentityReviewItem>({
    method: 'POST',
    url: `/v1/admin/identity-reviews/${userId}/reject`,
    data: { note },
  }),
};
