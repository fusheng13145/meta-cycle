<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import zhCn from 'element-plus/es/locale/lang/zh-cn';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();

async function handleCommand(command: string | number | object) {
  if (command === 'logout') {
    authStore.logout();
    ElMessage.success('已退出登录');
    if (route.meta.requiresAuth) {
      await router.push('/');
    }
  } else if (command === 'profile') {
    await router.push('/profile');
  } else if (command === 'my-items') {
    await router.push('/my-items');
  } else if (command === 'admin-identity') {
    await router.push('/admin/identity');
  }
}
</script>

<template>
  <el-config-provider :locale="zhCn">
    <div class="app-shell">
      <header class="site-header">
        <div class="header-inner">
          <RouterLink to="/" class="brand">
            <span class="brand-mark">M</span>
            <span class="brand-copy">
              <strong>meta-cycle</strong>
              <small>拾物环生 · 校园流转</small>
            </span>
          </RouterLink>

          <nav class="main-nav" aria-label="主导航">
            <RouterLink to="/" exact-active-class="active">首页</RouterLink>
            <RouterLink to="/items" class="nav-list-link">物品大厅</RouterLink>
            <RouterLink v-if="authStore.isAuthenticated" to="/publish" exact-active-class="active">发布闲置</RouterLink>
            <RouterLink v-if="authStore.isAuthenticated" to="/my-items" exact-active-class="active">我的发布</RouterLink>
          </nav>

          <div class="header-actions">
            <template v-if="authStore.isAuthenticated">
              <el-dropdown trigger="click" @command="handleCommand">
                <button class="user-trigger" type="button">
                  <span class="avatar-dot">{{ authStore.user?.nickname.slice(0, 1) || '我' }}</span>
                  <span>{{ authStore.user?.nickname || '已登录' }}</span>
                </button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="profile">个人中心与身份认证</el-dropdown-item>
                    <el-dropdown-item command="my-items">我的发布</el-dropdown-item>
                    <el-dropdown-item v-if="authStore.user?.role === 'ADMIN'" command="admin-identity" divided>校园身份审核</el-dropdown-item>
                    <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
            <template v-else>
              <RouterLink to="/login" class="text-link">登录</RouterLink>
              <RouterLink to="/register" class="small-primary-btn">校园注册</RouterLink>
            </template>
          </div>
        </div>
      </header>

      <main class="page-container">
        <RouterView v-slot="{ Component }">
          <Transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </Transition>
        </RouterView>
      </main>

      <footer class="site-footer">
        <span>meta-cycle 拾物环生</span>
        <span>校园认证准入 · 线下当面交付 · 个人独立开发</span>
      </footer>
    </div>
  </el-config-provider>
</template>
