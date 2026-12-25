import { createRouter, createWebHistory } from 'vue-router';
import { tokenStorage } from '@/api/http';
import { useAuthStore } from '@/stores/auth';

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
    { path: '/items', name: 'item-list', component: () => import('@/views/ItemListView.vue'), meta: { title: '物品大厅' } },
    { path: '/items/:id(\\d+)', name: 'item-detail', component: () => import('@/views/ItemDetailView.vue'), meta: { title: '物品详情' } },
    { path: '/publish', name: 'item-publish', component: () => import('@/views/ItemEditorView.vue'), meta: { title: '发布闲置', requiresAuth: true, requiresVerified: true } },
    { path: '/items/:id(\\d+)/edit', name: 'item-edit', component: () => import('@/views/ItemEditorView.vue'), meta: { title: '编辑物品', requiresAuth: true, requiresVerified: true } },
    { path: '/my-items', name: 'my-items', component: () => import('@/views/MyItemsView.vue'), meta: { title: '我的发布', requiresAuth: true } },
    { path: '/favorites', name: 'favorites', component: () => import('@/views/FavoritesView.vue'), meta: { title: '我的收藏', requiresAuth: true } },
    { path: '/profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人中心', requiresAuth: true } },
    { path: '/admin/identity', name: 'admin-identity', component: () => import('@/views/AdminIdentityView.vue'), meta: { title: '身份审核', requiresAuth: true, requiresAdmin: true } },
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录' } },
    { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue'), meta: { title: '注册' } },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
});

router.beforeEach(async (to) => {
  document.title = `${String(to.meta.title || '首页')} · meta-cycle 拾物环生`;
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
    if (to.meta.requiresAdmin && authStore.user?.role !== 'ADMIN') {
      return { path: '/' };
    }
    if (to.meta.requiresVerified && authStore.user?.identityStatus !== 'VERIFIED') {
      return { path: '/profile', query: { reason: 'identity-required' } };
    }
  }
  return true;
});

export default router;
