<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { uploadImage } from '@/api/upload';
import { userApi } from '@/api/user';
import { useAuthStore } from '@/stores/auth';
import { maskStudentNo } from '@/utils/validation';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const user = computed(() => authStore.user);
const savingProfile = ref(false);
const credentialUploading = ref(false);
const credentialSubmitting = ref(false);
const credentialUrl = ref('');
const credentialInput = ref<HTMLInputElement | null>(null);
let initialized = false;

const profileForm = reactive({ nickname: '', avatarUrl: '', phone: '', campus: '', commonLocation: '' });

const identityMeta = computed(() => {
  const status = user.value?.identityStatus;
  if (status === 'VERIFIED') return { label: '已认证', type: 'success' as const };
  if (status === 'REJECTED') return { label: '审核未通过', type: 'danger' as const };
  return { label: '待审核', type: 'warning' as const };
});

watch(user, (value) => {
  if (value && !initialized) {
    Object.assign(profileForm, {
      nickname: value.nickname, avatarUrl: value.avatarUrl || '', phone: value.phone || '',
      campus: value.campus || '', commonLocation: value.commonLocation || '',
    });
    credentialUrl.value = value.credentialUrl || '';
    initialized = true;
  }
}, { immediate: true });

async function saveProfile() {
  if (!profileForm.nickname.trim()) {
    ElMessage.warning('昵称不能为空');
    return;
  }
  if (profileForm.phone.trim() && !/^1[3-9]\d{9}$/.test(profileForm.phone.trim())) {
    ElMessage.warning('请输入正确的 11 位手机号');
    return;
  }
  savingProfile.value = true;
  try {
    const updated = await userApi.updateProfile({
      nickname: profileForm.nickname.trim(), avatarUrl: profileForm.avatarUrl.trim(),
      phone: profileForm.phone.trim(), campus: profileForm.campus.trim(), commonLocation: profileForm.commonLocation.trim(),
    });
    authStore.user = updated;
    ElMessage.success('个人资料已保存');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败');
  } finally {
    savingProfile.value = false;
  }
}

async function handleCredentialFile(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.warning('凭证图片不能超过 5MB');
    return;
  }
  credentialUploading.value = true;
  try {
    credentialUrl.value = await uploadImage(file);
    ElMessage.success('凭证已上传，点击下方按钮提交审核');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '凭证上传失败');
  } finally {
    credentialUploading.value = false;
  }
}

async function submitCredential() {
  if (!credentialUrl.value.trim()) {
    ElMessage.warning('请先上传校园凭证图片或填写凭证链接');
    return;
  }
  credentialSubmitting.value = true;
  try {
    const updated = await userApi.submitCredential(credentialUrl.value.trim());
    authStore.user = updated;
    ElMessage.success('校园凭证已提交审核');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '提交失败');
  } finally {
    credentialSubmitting.value = false;
  }
}

async function handleLogout() {
  authStore.logout();
  await router.push('/');
}

onMounted(async () => {
  try { await authStore.fetchCurrentUser(); } catch { /* 请求层已统一处理失效登录 */ }
});
</script>

<template>
  <div v-if="user" class="profile-page">
    <div class="profile-hero">
      <div class="profile-avatar">{{ user.nickname.slice(0, 1) }}</div>
      <div>
        <span class="section-index">PERSONAL PROFILE</span>
        <h1>{{ user.nickname }}</h1>
        <p>学号 {{ maskStudentNo(user.studentNo) }} · 信用分 {{ user.creditScore }}</p>
      </div>
      <div class="profile-actions">
        <el-tag :type="identityMeta.type" size="large" effect="light">校园身份：{{ identityMeta.label }}</el-tag>
        <el-button v-if="user.role === 'ADMIN'" @click="router.push('/admin/identity')">身份审核后台</el-button>
        <el-button @click="handleLogout">退出登录</el-button>
      </div>
    </div>

    <el-alert
      v-if="route.query.reason === 'identity-required'"
      title="发布物品前需先通过校园身份认证，请在下方提交校园凭证。" type="warning" :closable="false" show-icon class="profile-alert"
    />
    <el-alert
      v-else-if="user.identityStatus === 'REJECTED'"
      :title="`身份审核未通过：${user.identityReviewNote || '凭证需重新核验'}。修改凭证后可重新提交。`"
      type="error" :closable="false" show-icon class="profile-alert"
    />
    <el-alert
      v-else-if="user.identityStatus === 'PENDING'"
      title="身份待审核期间可正常浏览与收藏；审核通过后即可发布闲置物品。" type="info" :closable="false" show-icon class="profile-alert"
    />

    <div class="profile-two-column">
      <section class="profile-panel">
        <h2>个人资料维护</h2>
        <el-form label-position="top" @submit.prevent>
          <el-form-item label="昵称" required><el-input v-model="profileForm.nickname" maxlength="40" /></el-form-item>
          <div class="form-two-columns">
            <el-form-item label="所在校区"><el-input v-model="profileForm.campus" maxlength="64" /></el-form-item>
            <el-form-item label="联系电话"><el-input v-model="profileForm.phone" maxlength="11" placeholder="仅本人可见，不公开给陌生人" /></el-form-item>
          </div>
          <el-form-item label="常用交付地点"><el-input v-model="profileForm.commonLocation" maxlength="128" placeholder="如：图书馆东门" /></el-form-item>
          <el-form-item label="头像地址（可选，支持站内图片路径）"><el-input v-model="profileForm.avatarUrl" maxlength="512" placeholder="留空则显示昵称首字头像" /></el-form-item>
          <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
        </el-form>
      </section>

      <section class="profile-panel">
        <div class="identity-section-heading"><h2>校园身份凭证</h2><el-tag :type="identityMeta.type" size="small">{{ identityMeta.label }}</el-tag></div>
        <p class="privacy-tip">凭证仅用于校园身份审核。对外公开物品详情仅展示昵称、信用分与认证状态，不展示学号、电话或凭证。</p>
        <div v-if="credentialUrl" class="credential-current-preview">
          <el-image :src="credentialUrl" :preview-src-list="[credentialUrl]" preview-teleported fit="contain" class="credential-large-preview" />
        </div>
        <input ref="credentialInput" type="file" accept="image/png,image/jpeg,image/webp" hidden @change="handleCredentialFile" />
        <el-button :loading="credentialUploading" :disabled="user.identityStatus === 'VERIFIED'" @click="credentialInput?.click()">上传凭证图片</el-button>
        <el-input v-model="credentialUrl" class="credential-url-input" placeholder="或输入已上传的 /uploads/... 或 https:// 链接" :disabled="user.identityStatus === 'VERIFIED'" />
        <div>
          <el-button type="primary" :disabled="user.identityStatus === 'VERIFIED'" :loading="credentialSubmitting" @click="submitCredential">
            {{ user.identityStatus === 'REJECTED' ? '修改后重新提交' : '提交身份审核' }}
          </el-button>
        </div>
      </section>
    </div>

    <section class="profile-panel">
      <h2>账号状态</h2>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="学号（脱敏）">{{ maskStudentNo(user.studentNo) }}</el-descriptions-item>
        <el-descriptions-item label="角色">{{ user.role === 'ADMIN' ? '管理员' : '学生' }}</el-descriptions-item>
        <el-descriptions-item label="账号状态">{{ user.accountStatus === 'ACTIVE' ? '正常' : user.accountStatus }}</el-descriptions-item>
      </el-descriptions>
    </section>
  </div>
</template>
