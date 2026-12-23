import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import { authApi } from '@/api/auth';
import { tokenStorage } from '@/api/http';
import type { LoginPayload, RegisterPayload, UserProfile } from '@/api/types';

export const useAuthStore = defineStore('auth', () => {
  const token = ref(tokenStorage.get() || '');
  const user = ref<UserProfile | null>(null);
  const loading = ref(false);
  const isAuthenticated = computed(() => Boolean(token.value));

  async function login(payload: LoginPayload) {
    loading.value = true;
    try {
      const result = await authApi.login(payload);
      applyAuth(result.token, result.user);
    } finally {
      loading.value = false;
    }
  }

  async function register(payload: RegisterPayload) {
    loading.value = true;
    try {
      const result = await authApi.register(payload);
      applyAuth(result.token, result.user);
    } finally {
      loading.value = false;
    }
  }

  async function fetchCurrentUser() {
    if (!token.value) return null;
    const profile = await authApi.me();
    user.value = profile;
    return profile;
  }

  function logout() {
    token.value = '';
    user.value = null;
    tokenStorage.clear();
  }

  function applyAuth(nextToken: string, profile: UserProfile) {
    token.value = nextToken;
    user.value = profile;
    tokenStorage.set(nextToken);
  }

  return { token, user, loading, isAuthenticated, login, register, fetchCurrentUser, logout };
});
