<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { catalogApi } from '@/api/catalog';
import { itemApi } from '@/api/items';
import type { Category, ConditionLevel, ItemFlowMode, ItemSearchParams, ItemSort, ItemSummary } from '@/api/types';
import ItemCard from '@/components/ItemCard.vue';
import { useAuthStore } from '@/stores/auth';
import { conditionLabels } from '@/utils/item';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const categories = ref<Category[]>([]);
const items = ref<ItemSummary[]>([]);
const total = ref(0);
const loading = ref(false);
const categoryIdFromQuery = Number(route.query.categoryId);
const filters = reactive<ItemSearchParams>({
  keyword: '',
  categoryId: categoryIdFromQuery > 0 ? categoryIdFromQuery : undefined,
  campus: '',
  condition: undefined,
  mode: 'ALL',
  minPrice: undefined,
  maxPrice: undefined,
  sort: 'LATEST',
  page: 1,
  size: 12,
});

async function loadItems() {
  loading.value = true;
  try {
    const result = await itemApi.search({ ...filters });
    items.value = result.records;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '加载物品失败');
  } finally {
    loading.value = false;
  }
}

function search() {
  filters.page = 1;
  loadItems();
}

function resetFilters() {
  Object.assign(filters, {
    keyword: '', categoryId: undefined, campus: '', condition: undefined,
    mode: 'ALL' as ItemFlowMode, minPrice: undefined, maxPrice: undefined, sort: 'LATEST' as ItemSort, page: 1,
  });
  loadItems();
}

async function toggleFavorite(target: ItemSummary) {
  if (!authStore.isAuthenticated) {
    await router.push({ path: '/login', query: { redirect: route.fullPath } });
    return;
  }
  try {
    if (target.favorited) await itemApi.unfavorite(target.id);
    else await itemApi.favorite(target.id);
    target.favorited = !target.favorited;
    ElMessage.success(target.favorited ? '已加入收藏' : '已取消收藏');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '收藏操作失败');
  }
}

onMounted(async () => {
  try {
    categories.value = await catalogApi.categories();
  } catch {
    categories.value = [];
  }
  await loadItems();
});
</script>

<template>
  <div class="catalog-page">
    <div class="catalog-hero">
      <div>
        <span class="section-index">CAMPUS CIRCULATION</span>
        <h1>校园物品大厅</h1>
        <p>公开浏览校园闲置档案；登录后可收藏，通过校园认证后即可发布。</p>
      </div>
      <div class="catalog-hero-actions">
        <RouterLink :to="authStore.user?.identityStatus === 'VERIFIED' ? '/publish' : '/profile'" class="primary-action">
          {{ authStore.user?.identityStatus === 'VERIFIED' ? '发布闲置' : '认证后发布' }}
        </RouterLink>
      </div>
    </div>

    <section class="filter-panel" aria-label="筛选条件">
      <div class="filter-grid">
        <el-input v-model="filters.keyword" clearable placeholder="搜索物品名称或描述" @keyup.enter="search" @clear="search" />
        <el-select v-model="filters.categoryId" clearable placeholder="全部分类" @change="search">
          <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
        </el-select>
        <el-select v-model="filters.condition" clearable placeholder="全部成色" @change="search">
          <el-option v-for="(label, key) in conditionLabels" :key="key" :label="label" :value="key" />
        </el-select>
        <el-input v-model="filters.campus" clearable placeholder="所在校区" @keyup.enter="search" @clear="search" />
      </div>
      <div class="filter-secondary-row">
        <el-radio-group v-model="filters.mode" @change="search">
          <el-radio-button value="ALL">全部方式</el-radio-button>
          <el-radio-button value="BUY">可买断</el-radio-button>
          <el-radio-button value="RENT">可租借</el-radio-button>
        </el-radio-group>
        <div class="price-range-inputs">
          <el-input-number v-model="filters.minPrice" :min="0" :precision="2" controls-position="right" placeholder="最低价" />
          <span>—</span>
          <el-input-number v-model="filters.maxPrice" :min="0" :precision="2" controls-position="right" placeholder="最高价" />
        </div>
        <el-select v-model="filters.sort" class="sort-select" @change="search">
          <el-option label="最新发布" value="LATEST" />
          <el-option label="价格从低到高" value="PRICE_ASC" />
          <el-option label="价格从高到低" value="PRICE_DESC" />
        </el-select>
        <div class="filter-actions">
          <el-button type="primary" :loading="loading" @click="search">查询</el-button>
          <el-button @click="resetFilters">重置</el-button>
        </div>
      </div>
    </section>

    <div class="list-summary-bar">
      <span>共找到 <strong>{{ total }}</strong> 件可流转物品</span>
      <span v-if="filters.mode === 'RENT'" class="muted-tip">租借价格筛选与排序按日租金计算</span>
    </div>

    <div v-if="loading" class="catalog-skeletons">
      <el-skeleton v-for="item in 4" :key="item" animated class="card-skeleton" />
    </div>
    <el-empty v-else-if="!items.length" description="暂时没有符合条件的物品，换个筛选条件试试" />
    <div v-else class="item-grid">
      <ItemCard v-for="item in items" :key="item.id" :item="item" @favorite="toggleFavorite" />
    </div>

    <div v-if="total > filters.size!" class="pagination-wrap">
      <el-pagination
        background layout="prev, pager, next, total" :total="total" :page-size="filters.size"
        :current-page="filters.page" @current-change="(page: number) => { filters.page = page; loadItems(); }"
      />
    </div>
  </div>
</template>
