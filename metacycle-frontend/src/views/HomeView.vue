<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { catalogApi } from '@/api/catalog';
import type { Category } from '@/api/types';
import { useAuthStore } from '@/stores/auth';

const authStore = useAuthStore();
const categories = ref<Category[]>([]);
const loadingCategories = ref(true);
const backendOnline = ref<boolean | null>(null);

const identityLabel = {
  PENDING: '校园身份待审核',
  VERIFIED: '校园身份已认证',
  REJECTED: '校园身份审核未通过',
};

onMounted(async () => {
  const [healthResult, categoryResult] = await Promise.allSettled([
    catalogApi.health(),
    catalogApi.categories(),
  ]);
  backendOnline.value = healthResult.status === 'fulfilled' && healthResult.value.status === 'UP';
  if (categoryResult.status === 'fulfilled') {
    categories.value = categoryResult.value;
  }
  loadingCategories.value = false;
});
</script>

<template>
  <div class="home-page">
    <section class="hero-card">
      <div class="hero-content">
        <div class="eyebrow">
          <span class="status-dot" :class="{ online: backendOnline, offline: backendOnline === false }"></span>
          {{ backendOnline ? '后端服务已连接' : backendOnline === false ? '后端未连接，请启动服务' : '正在连接后端服务' }}
        </div>
        <h1>让校园里的闲置，<br /><span>再次被需要。</span></h1>
        <p class="hero-lead">
          教材、相机、乐器、正装与运动器材——围绕同一件物品，自由选择买断或按天租借。
        </p>
        <div class="hero-actions">
          <RouterLink to="/items" class="primary-action">进入物品大厅</RouterLink>
          <RouterLink v-if="authStore.user?.identityStatus === 'VERIFIED'" to="/publish" class="secondary-action">发布我的闲置</RouterLink>
          <RouterLink v-else-if="authStore.isAuthenticated" to="/profile" class="secondary-action">完成认证后发布</RouterLink>
          <RouterLink v-else to="/register" class="secondary-action">加入校园圈</RouterLink>
        </div>
        <p class="hero-note">仅限本校学生 · 线下当面交付 · 全流程订单留痕</p>
      </div>

      <div class="hero-visual" aria-label="平台流转示意">
        <div class="flow-card flow-card-main">
          <span class="flow-kicker">CIRCULAR CAMPUS</span>
          <strong>闲置循环站</strong>
          <div class="flow-route">
            <div class="flow-node"><b>发布</b><small>一件物品一份档案</small></div>
            <span class="route-arrow">→</span>
            <div class="flow-node accent"><b>流转</b><small>买断 / 按天租借</small></div>
            <span class="route-arrow">→</span>
            <div class="flow-node"><b>交付</b><small>校内地点当面确认</small></div>
          </div>
        </div>
        <div class="floating-note note-top">押金与期限清晰约定</div>
        <div class="floating-note note-bottom">订单状态全程可追溯</div>
      </div>
    </section>

    <section class="section-block">
      <div class="section-heading">
        <div>
          <span class="section-index">01 / 流转方式</span>
          <h2>同一份信任，两种使用方式</h2>
        </div>
        <p>第二阶段已开放物品档案发布、分类标签与组合检索；交易闭环将在第三阶段上线。</p>
      </div>
      <div class="feature-grid">
        <article class="feature-card">
          <span class="feature-number">01</span>
          <h3>闲置买断</h3>
          <p>按需议价、确认交易、线下交付。价格与订单状态明确记录，减少群聊砍价与失联。</p>
          <el-tag size="small" type="info" effect="plain">第三阶段开放</el-tag>
        </article>
        <article class="feature-card">
          <span class="feature-number">02</span>
          <h3>按天租借</h3>
          <p>按使用天数计算租金与押金，记录预计归还日期，支持续租申请和归还核验。</p>
          <el-tag size="small" type="info" effect="plain">第三阶段开放</el-tag>
        </article>
        <article class="feature-card">
          <span class="feature-number">03</span>
          <h3>信用与约束</h3>
          <p>校园身份准入、双向评价、履约信用分与纠纷留痕，让每一次流转有依据。</p>
          <el-tag size="small" type="success" effect="plain">账号体系已就绪</el-tag>
        </article>
      </div>
    </section>

    <section id="categories" class="section-block categories-section">
      <div class="section-heading compact">
        <div>
          <span class="section-index">02 / 物品分类</span>
          <h2>从熟悉的校园日常开始</h2>
        </div>
        <span class="data-source">实时读取数据库分类</span>
      </div>
      <div v-if="loadingCategories" class="category-grid">
        <div v-for="item in 8" :key="item" class="category-card skeleton-card"></div>
      </div>
      <div v-else-if="categories.length" class="category-grid">
        <RouterLink v-for="(category, index) in categories" :key="category.id" :to="{ path: '/items', query: { categoryId: category.id } }" class="category-card">
          <span class="category-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <strong>{{ category.name }}</strong>
          <span class="category-state">查看分类物品 →</span>
        </RouterLink>
      </div>
      <el-alert
        v-else
        title="暂未读取到分类数据，请确认后端已启动且数据库迁移成功。"
        type="warning"
        :closable="false"
        show-icon
      />
    </section>

    <section v-if="authStore.user" class="identity-banner">
      <div>
        <span class="section-index">当前账号</span>
        <h3>{{ authStore.user.nickname }} · 信用分 {{ authStore.user.creditScore }}</h3>
      </div>
      <div class="identity-banner-right">
        <el-tag :type="authStore.user.identityStatus === 'VERIFIED' ? 'success' : 'warning'" effect="light">{{ identityLabel[authStore.user.identityStatus] }}</el-tag>
        <RouterLink to="/profile" class="text-link">进入个人中心 →</RouterLink>
      </div>
    </section>
  </div>
</template>
