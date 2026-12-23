<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { itemApi } from '@/api/items';
import type { ItemSummary } from '@/api/types';
import ItemCard from '@/components/ItemCard.vue';

const items = ref<ItemSummary[]>([]);
const total = ref(0);
const page = ref(1);
const loading = ref(false);

async function loadFavorites() {
  loading.value = true;
  try {
    const result = await itemApi.favorites({ page: page.value, size: 12 });
    items.value = result.records;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '收藏加载失败');
  } finally {
    loading.value = false;
  }
}

async function unfavorite(item: ItemSummary) {
  try {
    await itemApi.unfavorite(item.id);
    ElMessage.success('已取消收藏');
    await loadFavorites();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败');
  }
}

onMounted(loadFavorites);
</script>

<template>
  <div class="catalog-page">
    <div class="page-title-row">
      <div>
        <span class="section-index">SAVED ITEMS</span>
        <h1>我的收藏</h1>
        <p>收藏的物品下架后会保留记录，并在卡片中标记当前状态。</p>
      </div>
      <RouterLink to="/items" class="secondary-action">继续逛大厅</RouterLink>
    </div>
    <div v-loading="loading">
      <el-empty v-if="!items.length && !loading" description="还没有收藏物品，去物品大厅看看吧">
        <RouterLink to="/items" class="primary-action">进入物品大厅</RouterLink>
      </el-empty>
      <div v-else class="item-grid"><ItemCard v-for="item in items" :key="item.id" :item="item" show-status @favorite="unfavorite" /></div>
    </div>
    <div v-if="total > 12" class="pagination-wrap">
      <el-pagination background layout="prev, pager, next" :total="total" :page-size="12" :current-page="page" @current-change="(next: number) => { page = next; loadFavorites(); }" />
    </div>
  </div>
</template>
