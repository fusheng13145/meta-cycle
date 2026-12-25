<script setup lang="ts">
import type { ItemSummary } from '@/api/types';
import { conditionLabels, formatMoney, itemStatusLabels, itemStatusTagType } from '@/utils/item';

withDefaults(defineProps<{ item: ItemSummary; showStatus?: boolean }>(), { showStatus: false });
const emit = defineEmits<{ favorite: [item: ItemSummary] }>();
</script>

<template>
  <article class="item-card">
    <RouterLink :to="{ name: 'item-detail', params: { id: item.id } }" class="item-cover-link">
      <div class="item-cover">
        <img v-if="item.coverImageUrl" :src="item.coverImageUrl" :alt="item.title" loading="lazy" />
        <div v-else class="item-cover-placeholder">{{ item.title.slice(0, 1) }}</div>
        <el-tag v-if="showStatus || item.status !== 'ON_SHELF'" :type="itemStatusTagType(item.status)" size="small" class="cover-status">
          {{ itemStatusLabels[item.status] }}
        </el-tag>
        <el-tag v-if="item.occupied" type="info" size="small" class="occupied-badge">交易中</el-tag>
      </div>
    </RouterLink>
    <div class="item-card-body">
      <div class="item-card-tags">
        <span>{{ item.categoryName }}</span>
        <span v-for="tag in item.tags.slice(0, 2)" :key="tag" class="plain-tag">{{ tag }}</span>
      </div>
      <RouterLink :to="{ name: 'item-detail', params: { id: item.id } }" class="item-card-title">{{ item.title }}</RouterLink>
      <div class="item-price-row">
        <div class="item-price-stack">
          <strong v-if="item.saleEnabled" class="sale-price">¥{{ formatMoney(item.salePrice) }} <small>买断</small></strong>
          <span v-if="item.rentEnabled" class="rent-price">¥{{ formatMoney(item.dailyRent) }}/天</span>
        </div>
        <el-button
          size="small"
          text
          :type="item.favorited ? 'warning' : 'info'"
          class="card-favorite-btn"
          @click="emit('favorite', item)"
        >{{ item.favorited ? '★ 已收藏' : '☆ 收藏' }}</el-button>
      </div>
      <div class="item-card-meta">{{ item.campus || '校内' }} · {{ conditionLabels[item.conditionLevel] }} · 浏览 {{ item.viewCount }}</div>
    </div>
  </article>
</template>
