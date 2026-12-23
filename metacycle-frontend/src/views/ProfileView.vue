<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
import { maskStudentNo } from '@/utils/validation';

const router = useRouter();
const authStore = useAuthStore();
const user = computed(() => authStore.user);

const identityMeta = computed(() => {
  const status = user.value?.identityStatus;
  if (status === 'VERIFIED') return { label: '已认证', type: 'success' as const };
  if (status === 'REJECTED') return { label: '审核未通过', type: 'danger' as const };
  return { label: '待审核', type: 'warning' as const };
});

async function handleLogout() {
  authStore.logout();
  await router.push('/');
}
</script>

<template>
  <div v-if="user" class="profile-page">
    <div class="profile-hero">
      <div class="profile-avatar">{{ user.nickname.slice(0, 1) }}</div>
      <div>
        <span class="section-index">PERSONAL PROFILE</span>
        <h1>{{ user.nickname }}</h1>
        <p>学号 {{ maskStudentNo(user.studentNo) }} · 初始信用分 {{ user.creditScore }}</p>
      </div>
      <div class="profile-actions">
        <el-tag :type="identityMeta.type" size="large" effect="light">校园身份：{{ identityMeta.label }}</el-tag>
        <el-button @click="handleLogout">退出登录</el-button>
      </div>
    </div>

    <el-alert
      v-if="user.identityStatus !== 'VERIFIED'"
      title="校园身份尚未完成审核，当前可正常浏览和登录；物品发布与下单功能将在身份核验后开放。"
      type="info"
      :closable="false"
      show-icon
      class="profile-alert"
    />

    <section class="profile-panel">
      <h2>账号与校园信息</h2>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="学号（脱敏）">{{ maskStudentNo(user.studentNo) }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ user.role === 'ADMIN' ? '管理员' : '学生' }}</el-descriptions-item>
        <el-descriptions-item label="所在校区">{{ user.campus || '暂未填写' }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">{{ user.accountStatus === 'ACTIVE' ? '正常' : user.accountStatus }}</el-descriptions-item>
        <el-descriptions-item label="常用交付地点">{{ user.commonLocation || '暂未填写' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ user.phone || '暂未填写' }}</el-descriptions-item>
        <el-descriptions-item label="校园凭证" :span="2">
          <span v-if="user.credentialUrl" class="break-text">{{ user.credentialUrl }}</span>
          <span v-else>暂未提交凭证链接</span>
        </el-descriptions-item>
      </el-descriptions>
      <p class="privacy-tip">隐私说明：个人资料仅本人可见，后续公开检索结果不会展示学号、电话等字段。</p>
    </section>
  </div>
</template>
