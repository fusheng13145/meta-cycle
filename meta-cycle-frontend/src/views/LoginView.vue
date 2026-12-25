<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { ApiError } from '@/api/types';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const formRef = ref<FormInstance>();
const errorMessage = ref('');

const form = reactive({
  studentNo: '',
  password: '',
});

const rules: FormRules<typeof form> = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d{6,20}$/, message: '学号须为 6-20 位数字', trigger: 'blur' },
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};

async function handleSubmit() {
  if (!formRef.value) return;
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) return;

  errorMessage.value = '';
  try {
    await authStore.login({ studentNo: form.studentNo.trim(), password: form.password });
    ElMessage.success('欢迎回来');
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/')
      ? route.query.redirect
      : '/';
    await router.push(redirect);
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '登录失败，请稍后重试';
  }
}
</script>

<template>
  <div class="auth-page">
    <section class="auth-intro">
      <span class="section-index">CAMPUS IDENTITY</span>
      <h1>回到你的<br />校园闲置圈</h1>
      <p>使用学号登录，查看认证状态、信用分与后续流转记录。</p>
      <ul class="auth-points">
        <li>密码经 BCrypt 加密存储</li>
        <li>JWT 无状态鉴权保护个人接口</li>
        <li>联系方式不会出现在公开列表</li>
      </ul>
    </section>

    <section class="auth-card">
      <div class="auth-card-header">
        <h2>账号登录</h2>
        <p>还没有账号？<RouterLink to="/register">立即注册</RouterLink></p>
      </div>

      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" show-icon class="form-alert" />

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="handleSubmit">
        <el-form-item label="学号" prop="studentNo">
          <el-input v-model="form.studentNo" placeholder="请输入 6-20 位学号" clearable maxlength="20" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="请输入登录密码" show-password />
        </el-form-item>
        <el-button type="primary" native-type="submit" class="full-submit" :loading="authStore.loading">
          登录平台
        </el-button>
      </el-form>
    </section>
  </div>
</template>
