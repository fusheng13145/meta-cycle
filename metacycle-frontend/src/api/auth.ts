import { request } from './http';
import type { AuthResult, LoginPayload, RegisterPayload, UserProfile } from './types';

export const authApi = {
  login: (payload: LoginPayload) => request<AuthResult>({
    method: 'POST',
    url: '/v1/auth/login',
    data: payload,
  }),
  register: (payload: RegisterPayload) => request<AuthResult>({
    method: 'POST',
    url: '/v1/auth/register',
    data: payload,
  }),
  me: () => request<UserProfile>({
    method: 'GET',
    url: '/v1/auth/me',
  }),
};
