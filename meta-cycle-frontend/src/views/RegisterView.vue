<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { ApiError } from '@/api/types';
import { useAuthStore } from '@/stores/auth';
import { passwordValidationMessage } from '@/utils/validation';

const router = useRouter();
const authStore = useAuthStore();
const formRef = ref<FormInstance>();
const errorMessage = ref('');

const form = reactive({
  studentNo: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  campus: '',
  credentialUrl: '',
});

const rules: FormRules<typeof form> = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d{6,20}$/, message: '学号须为 6-20 位数字', trigger: 'blur' },
  ],
  password: [
    {
      validator: (_rule, value: string, callback) => {
        const message = passwordValidationMessage(value || '');
        callback(message ? new Error(message) : undefined);
      },
      trigger: 'blur',
    },
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        callback(value === form.password ? undefined : new Error('两次输入的密码不一致'));
      },
      trigger: 'blur',
    },
  ],
  nickname: [{ max: 40, message: '昵称不能超过 40 个字符', trigger: 'blur' }],
  campus: [{ max: 64, message: '校区名称过长', trigger: 'blur' }],
  credentialUrl: [{ max: 500, message: '凭证链接过长', trigger: 'blur' }],
};

async function handleSubmit() {
  if (!formRef.value) return;
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) return;

  errorMessage.value = '';
  try {
    await authStore.register({
      studentNo: form.studentNo.trim(),
      password: form.password,
      nickname: form.nickname.trim() || undefined,
      campus: form.campus.trim() || undefined,
      credentialUrl: form.credentialUrl.trim() || undefined,
    });
    ElMessage.success('注册成功，校园身份审核通过后即可发布与下单');
    await router.push('/');
  } catch (error) {
    errorMessage.value = error instanceof ApiError ? error.message : '注册失败，请稍后重试';
  }
}
</script>

<template>
  <div class="auth-page register-layout">
    <section class="auth-intro">
      <span class="section-index">JOIN META-CYCLE</span>
      <h1>先确认身份，<br />再安心流转</h1>
      <p>注册后账号立即生效，可登录浏览；校园身份凭证审核通过后，才能发布物品和下单。</p>
      <div class="step-list">
        <div><b>1</b><span>学号与密码创建账号</span></div>
        <div><b>2</b><span>提交校园身份凭证</span></div>
        <div><b>3</b><span>管理员审核后开放交易权限</span></div>
      </div>
    </section>

    <section class="auth-card register-card">
      <div class="auth-card-header">
        <h2>校园账号注册</h2>
        <p>已有账号？<RouterLink to="/login">直接登录</RouterLink></p>
      </div>

      <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" show-icon class="form-alert" />

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="handleSubmit">
        <div class="form-grid-two">
          <el-form-item label="学号" prop="studentNo">
            <el-input v-model="form.studentNo" placeholder="6-20 位数字" clearable maxlength="20" />
          </el-form-item>
          <el-form-item label="昵称（选填）" prop="nickname">
            <el-input v-model="form.nickname" placeholder="默认取学号末四位" clearable maxlength="40" />
          </el-form-item>
          <el-form-item label="登录密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="8-64 位，含字母和数字" show-password />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" placeholder="再次输入密码" show-password />
          </el-form-item>
          <el-form-item label="所在校区（选填）" prop="campus">
            <el-input v-model="form.campus" placeholder="例如：主校区 / 西校区" clearable maxlength="64" />
          </el-form-item>
          <el-form-item label="身份凭证链接（选填）" prop="credentialUrl">
            <el-input v-model="form.credentialUrl" placeholder="可稍后提交，勿公开传播" clearable maxlength="500" />
          </el-form-item>
        </div>
        <el-button type="primary" native-type="submit" class="full-submit" :loading="authStore.loading">
          创建校园账号
        </el-button>
      </el-form>
    </section>
  </div>
</template>
