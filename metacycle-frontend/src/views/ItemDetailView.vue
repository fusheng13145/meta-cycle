<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, ElMessageBox } from 'element-plus';
import { itemApi } from '@/api/items';
import type { ItemDetail } from '@/api/types';
import { conditionLabels, formatMoney, itemStatusLabels, itemStatusTagType } from '@/utils/item';
import { useAuthStore } from '@/stores/auth';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const itemId = Number(route.params.id);
const detail = ref<ItemDetail | null>(null);
const selectedImage = ref('');
const loading = ref(true);
const operating = ref(false);
const isOwner = computed(() => Boolean(authStore.user && detail.value && authStore.user.id === detail.value.owner.id));

async function loadDetail() {
  loading.value = true;
  try {
    detail.value = await itemApi.detail(itemId);
    selectedImage.value = detail.value.imageUrls[0] || detail.value.summary.coverImageUrl || '';
  } catch (error) {
    detail.value = null;
    ElMessage.error(error instanceof Error ? error.message : '物品不存在或已不可见');
  } finally {
    loading.value = false;
  }
}

async function toggleFavorite() {
  if (!detail.value) return;
  if (!authStore.isAuthenticated) {
    await router.push({ path: '/login', query: { redirect: route.fullPath } });
    return;
  }
  try {
    if (detail.value.summary.favorited) await itemApi.unfavorite(itemId);
    else await itemApi.favorite(itemId);
    detail.value.summary.favorited = !detail.value.summary.favorited;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败');
  }
}

async function changeShelfState() {
  if (!detail.value) return;
  const off = detail.value.summary.status === 'ON_SHELF';
  try {
    await ElMessageBox.confirm(off ? '下架后其他用户将无法在列表中看到该物品，确定下架吗？' : '确认将该物品重新上架？', '物品状态调整');
  } catch {
    return;
  }
  operating.value = true;
  try {
    detail.value = off ? await itemApi.offShelf(itemId) : await itemApi.relist(itemId);
    ElMessage.success(off ? '已下架' : '已重新上架');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '状态调整失败');
  } finally {
    operating.value = false;
  }
}

onMounted(loadDetail);
</script>

<template>
  <div class="detail-page" v-loading="loading">
    <template v-if="detail">
      <div class="breadcrumb-line"><RouterLink to="/items">物品大厅</RouterLink><span>/</span><span>{{ detail.summary.categoryName }}</span></div>
      <div class="detail-main-grid">
        <section class="gallery-panel">
          <div class="gallery-main">
            <img v-if="selectedImage" :src="selectedImage" :alt="detail.summary.title" />
            <div v-else class="item-cover-placeholder large">{{ detail.summary.title.slice(0, 1) }}</div>
          </div>
          <div v-if="detail.imageUrls.length > 1" class="gallery-thumbs">
            <button v-for="url in detail.imageUrls" :key="url" type="button" class="thumb-button" :class="{ active: url === selectedImage }" @click="selectedImage = url">
              <img :src="url" alt="物品缩略图" />
            </button>
          </div>
        </section>

        <section class="detail-info-panel">
          <div class="detail-badges">
            <el-tag type="success" effect="plain" size="small">{{ detail.summary.categoryName }}</el-tag>
            <el-tag :type="itemStatusTagType(detail.summary.status)" size="small">{{ itemStatusLabels[detail.summary.status] }}</el-tag>
            <span class="muted-text">{{ detail.summary.conditionLevel ? conditionLabels[detail.summary.conditionLevel] : '' }} · 浏览 {{ detail.summary.viewCount }}</span>
          </div>
          <h1>{{ detail.summary.title }}</h1>
          <div class="detail-tag-list"><span v-for="tag in detail.summary.tags" :key="tag" class="plain-tag">{{ tag }}</span></div>

          <div class="price-modes-box">
            <div v-if="detail.summary.saleEnabled" class="mode-price-card">
              <span>买断价</span><strong>¥{{ formatMoney(detail.summary.salePrice) }}</strong><small>一次性买断，线下当面交付</small>
            </div>
            <div v-if="detail.summary.rentEnabled" class="mode-price-card rent">
              <span>按天租借</span><strong>¥{{ formatMoney(detail.summary.dailyRent) }}<small class="unit"> / 天</small></strong>
              <small>押金 ¥{{ formatMoney(detail.summary.depositAmount) }} · 归还期限下单约定</small>
            </div>
          </div>

          <el-descriptions :column="1" border class="item-descriptions">
            <el-descriptions-item label="所在校区">{{ detail.summary.campus || '未指定' }}</el-descriptions-item>
            <el-descriptions-item label="交付地点">{{ detail.pickupLocation || '下单后与卖家确认' }}</el-descriptions-item>
            <el-descriptions-item label="当前状态">{{ detail.summary.occupied ? '已有进行中交易，暂不可重复下单' : itemStatusLabels[detail.summary.status] }}</el-descriptions-item>
          </el-descriptions>

          <div class="detail-actions">
            <template v-if="isOwner">
              <RouterLink v-if="detail.canEdit" :to="{ name: 'item-edit', params: { id: itemId } }" class="primary-action">编辑物品</RouterLink>
              <el-button v-if="detail.summary.status === 'ON_SHELF' || detail.summary.status === 'OFF_SHELF'" size="large" :loading="operating" @click="changeShelfState">
                {{ detail.summary.status === 'ON_SHELF' ? '下架物品' : '重新上架' }}
              </el-button>
            </template>
            <template v-else>
              <el-button type="primary" size="large" disabled title="第三阶段开放">下单交易（第三阶段开放）</el-button>
              <el-button size="large" disabled title="第四阶段开放">站内留言（第四阶段开放）</el-button>
              <el-button size="large" :type="detail.summary.favorited ? 'warning' : 'default'" @click="toggleFavorite">
                {{ detail.summary.favorited ? '已收藏' : '收藏物品' }}
              </el-button>
            </template>
          </div>
          <p v-if="!authStore.isAuthenticated" class="muted-text">当前为游客浏览，登录后可收藏物品。</p>
        </section>
      </div>

      <div class="detail-lower-grid">
        <section class="profile-panel">
          <h2>物品说明</h2>
          <p class="item-description-text">{{ detail.description || '卖家暂未填写详细说明。' }}</p>
        </section>
        <section class="profile-panel">
          <h2>卖家信用档案</h2>
          <div class="seller-card">
            <div class="seller-avatar">{{ detail.owner.nickname.slice(0, 1) }}</div>
            <div><strong>{{ detail.owner.nickname }}</strong><p>信用分 {{ detail.owner.creditScore }}</p></div>
            <el-tag :type="detail.owner.identityVerified ? 'success' : 'warning'" size="small">
              {{ detail.owner.identityVerified ? '校园已认证' : '身份待核验' }}
            </el-tag>
          </div>
          <div class="review-preview">
            <h3>近期评价</h3>
            <p v-if="!detail.recentReviews.length" class="muted-text">暂无公开评价，交易完成后将展示双方评价。</p>
            <div v-for="(review, index) in detail.recentReviews" :key="index" class="review-row">
              <strong>{{ review.reviewerNickname }} · {{ review.score }} 分</strong><p>{{ review.content }}</p>
            </div>
          </div>
        </section>
      </div>
    </template>
    <el-empty v-else-if="!loading" description="该物品不存在、已删除或暂不可公开查看">
      <RouterLink to="/items" class="secondary-action">返回物品大厅</RouterLink>
    </el-empty>
  </div>
</template>
