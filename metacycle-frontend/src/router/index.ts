import { createRouter, createWebHistory } from 'vue-router';
import { tokenStorage } from '@/api/http';
import { useAuthStore } from '@/stores/auth';

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录' } },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue'), meta: { title: '注册' } },
    { path: '/profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人资料', requiresAuth: true } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
});

router.beforeEach(async (to) => {
  document.title = `${String(to.meta.title || '首页')} · Metacycle 拾物环生`;
  const token = tokenStorage.get();

  if (to.meta.requiresAuth && !token) {
    return { path: '/login', query: { redirect: to.fullPath } };
  }

  if ((to.path === '/login' || to.path === '/register') && token) {
    return { path: '/' };
  }

  if (token) {
    const authStore = useAuthStore();
    if (!authStore.user) {
      try {
        await authStore.fetchCurrentUser();
      } catch {
        authStore.logout();
        if (to.meta.requiresAuth) {
          return { path: '/login', query: { redirect: to.fullPath } };
        }
      }
    }
  }
  return true;
});

export default router;
