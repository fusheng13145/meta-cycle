<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { userApi } from '@/api/user';
import type { IdentityReviewItem, IdentityStatus } from '@/api/types';

const activeStatus = ref<IdentityStatus>('PENDING');
const records = ref<IdentityReviewItem[]>([]);
const loading = ref(false);
const busyId = ref<number | null>(null);
const statusLabels: Record<IdentityStatus, string> = { PENDING: '待审核', REJECTED: '已驳回', VERIFIED: '已通过' };

async function loadRecords() {
  loading.value = true;
  try {
    const result = await userApi.identityReviews({ status: activeStatus.value, page: 1, size: 50 });
    records.value = result.records;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '审核列表加载失败');
  } finally {
    loading.value = false;
  }
}

function changeStatus(value: string | number | boolean) {
  activeStatus.value = String(value) as IdentityStatus;
  loadRecords();
}

async function review(item: IdentityReviewItem, approve: boolean) {
  try {
    const result = await ElMessageBox.prompt(
      approve ? '可填写核验备注（必填）' : '请填写驳回原因，申请人将在个人中心看到',
      approve ? '通过校园身份' : '驳回校园身份',
      { inputValue: approve ? '校园凭证核验通过' : '', inputValidator: (value) => Boolean(value?.trim()) && value.trim().length <= 500 || '请输入 1–500 字审核意见' },
    );
    busyId.value = item.id;
    if (approve) await userApi.approveIdentity(item.id, result.value.trim());
    else await userApi.rejectIdentity(item.id, result.value.trim());
    ElMessage.success('审核结果已保存');
    await loadRecords();
  } catch (error) {
    if (error === 'cancel' || error === 'close') return;
    ElMessage.error(error instanceof Error ? error.message : '审核操作失败');
  } finally {
    busyId.value = null;
  }
}

onMounted(loadRecords);
</script>

<template>
  <div class="management-page">
    <div class="page-title-row">
      <div><span class="section-index">IDENTITY REVIEW</span><h1>校园身份审核</h1><p>仅用于验证当前阶段身份准入闭环；完整举报与运营后台在第四阶段实现。</p></div>
      <el-button :loading="loading" @click="loadRecords">刷新</el-button>
    </div>
    <section class="management-panel">
      <el-tabs :model-value="activeStatus" @tab-change="changeStatus">
        <el-tab-pane label="待审核" name="PENDING" /><el-tab-pane label="已驳回" name="REJECTED" /><el-tab-pane label="已通过" name="VERIFIED" />
      </el-tabs>
      <div v-loading="loading">
        <el-empty v-if="!records.length && !loading" description="当前分类下没有审核记录" />
        <article v-for="item in records" :key="item.id" class="review-admin-row">
          <div class="manage-main">
            <div class="manage-title-line"><strong>{{ item.nickname }}</strong><span>学号 {{ item.studentNo }}</span><el-tag size="small">{{ statusLabels[item.identityStatus] }}</el-tag></div>
            <p>校区：{{ item.campus || '未填写' }}<span v-if="item.identityReviewNote"> · 审核备注：{{ item.identityReviewNote }}</span></p>
            <div class="credential-preview-line">
              <template v-if="item.credentialUrl">
                <el-image :src="item.credentialUrl" :preview-src-list="[item.credentialUrl]" preview-teleported fit="cover" class="credential-thumbnail" />
                <el-link :href="item.credentialUrl" target="_blank" type="primary">打开凭证原图或链接</el-link>
              </template>
              <span v-else>未上传凭证链接</span>
            </div>
          </div>
          <div v-if="item.identityStatus === 'PENDING'" class="manage-actions">
            <el-button type="success" size="small" :loading="busyId === item.id" @click="review(item, true)">通过</el-button>
            <el-button type="danger" plain size="small" :loading="busyId === item.id" @click="review(item, false)">驳回</el-button>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>
