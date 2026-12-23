<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { itemApi } from '@/api/items';
import type { ItemStatus, ItemSummary } from '@/api/types';
import { formatMoney, itemStatusLabels, itemStatusTagType } from '@/utils/item';
import { useAuthStore } from '@/stores/auth';

const authStore = useAuthStore();
const statusFilter = ref<ItemStatus | ''>('');
const items = ref<ItemSummary[]>([]);
const total = ref(0);
const page = ref(1);
const loading = ref(false);
const busyId = ref<number | null>(null);

async function loadItems() {
  loading.value = true;
  try {
    const result = await itemApi.mine({ status: statusFilter.value || undefined, page: page.value, size: 10 });
    items.value = result.records;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '我的发布加载失败');
  } finally {
    loading.value = false;
  }
}

async function changeShelf(item: ItemSummary, off: boolean) {
  try {
    await ElMessageBox.confirm(off ? '确定下架该物品？' : '确认重新上架该物品？', '物品状态');
  } catch {
    return;
  }
  busyId.value = item.id;
  try {
    if (off) await itemApi.offShelf(item.id);
    else await itemApi.relist(item.id);
    ElMessage.success(off ? '已下架' : '已上架');
    await loadItems();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败');
  } finally {
    busyId.value = null;
  }
}

function switchStatus(value: string | number | boolean) {
  statusFilter.value = String(value) as ItemStatus | '';
  page.value = 1;
  loadItems();
}

onMounted(loadItems);
</script>

<template>
  <div class="management-page">
    <div class="page-title-row">
      <div>
        <span class="section-index">MY ARCHIVES</span>
        <h1>我的发布</h1>
        <p>管理你发布的物品档案；下架不影响历史档案，但会暂停公开展示。</p>
      </div>
      <RouterLink :to="authStore.user?.identityStatus === 'VERIFIED' ? '/publish' : '/profile'" class="primary-action">
        {{ authStore.user?.identityStatus === 'VERIFIED' ? '+ 发布闲置' : '认证后发布' }}
      </RouterLink>
    </div>

    <section class="management-panel">
      <el-tabs :model-value="statusFilter" @tab-change="switchStatus">
        <el-tab-pane label="全部" name="" />
        <el-tab-pane label="上架中" name="ON_SHELF" />
        <el-tab-pane label="已下架" name="OFF_SHELF" />
        <el-tab-pane label="已售出" name="SOLD" />
      </el-tabs>
      <div v-loading="loading" class="manage-list">
        <el-empty v-if="!items.length && !loading" description="当前状态下暂无发布记录" />
        <article v-for="item in items" :key="item.id" class="manage-row">
          <RouterLink :to="{ name: 'item-detail', params: { id: item.id } }" class="manage-thumb">
            <img v-if="item.coverImageUrl" :src="item.coverImageUrl" :alt="item.title" />
            <span v-else>{{ item.title.slice(0, 1) }}</span>
          </RouterLink>
          <div class="manage-main">
            <div class="manage-title-line">
              <RouterLink :to="{ name: 'item-detail', params: { id: item.id } }">{{ item.title }}</RouterLink>
              <el-tag :type="itemStatusTagType(item.status)" size="small">{{ itemStatusLabels[item.status] }}</el-tag>
            </div>
            <p>{{ item.categoryName }} · {{ item.campus || '未指定校区' }} · 浏览 {{ item.viewCount }}</p>
            <div class="item-price-stack horizontal">
              <strong v-if="item.saleEnabled" class="sale-price">买断 ¥{{ formatMoney(item.salePrice) }}</strong>
              <span v-if="item.rentEnabled" class="rent-price">租借 ¥{{ formatMoney(item.dailyRent) }}/天</span>
            </div>
          </div>
          <div class="manage-actions">
            <RouterLink v-if="item.status !== 'SOLD' && item.status !== 'ARCHIVED'" :to="{ name: 'item-edit', params: { id: item.id } }" class="secondary-action small">编辑</RouterLink>
            <el-button v-if="item.status === 'ON_SHELF'" size="small" :loading="busyId === item.id" @click="changeShelf(item, true)">下架</el-button>
            <el-button v-if="item.status === 'OFF_SHELF' || item.status === 'DRAFT'" size="small" type="primary" :loading="busyId === item.id" @click="changeShelf(item, false)">重新上架</el-button>
          </div>
        </article>
      </div>
      <div v-if="total > 10" class="pagination-wrap">
        <el-pagination background layout="prev, pager, next" :total="total" :page-size="10" :current-page="page" @current-change="(next: number) => { page = next; loadItems(); }" />
      </div>
    </section>
  </div>
</template>
