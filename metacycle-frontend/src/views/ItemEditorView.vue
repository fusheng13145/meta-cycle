<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { catalogApi } from '@/api/catalog';
import { itemApi } from '@/api/items';
import { uploadImage } from '@/api/upload';
import type { Category, ConditionLevel, ItemUpsertPayload } from '@/api/types';
import { useAuthStore } from '@/stores/auth';
import { conditionLabels, validateListingDraft } from '@/utils/item';

const route = useRoute();
const router = useRouter();
const authStore = useAuthStore();
const itemId = Number(route.params.id) || 0;
const isEdit = computed(() => itemId > 0);
const categories = ref<Category[]>([]);
const suggestedTags = ref<string[]>([]);
const loading = ref(true);
const submitting = ref(false);
const uploading = ref(false);
const fileInput = ref<HTMLInputElement | null>(null);

const form = reactive<ItemUpsertPayload>({
  categoryId: null,
  title: '',
  description: '',
  conditionLevel: 'GOOD',
  campus: authStore.user?.campus || '',
  pickupLocation: authStore.user?.commonLocation || '',
  saleEnabled: true,
  salePrice: null,
  rentEnabled: false,
  dailyRent: null,
  depositAmount: 0,
  tags: [],
  images: [],
});

async function selectImages(event: Event) {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files || []);
  input.value = '';
  if (files.length + form.images.length > 9) {
    ElMessage.warning('最多上传 9 张图片');
    return;
  }
  uploading.value = true;
  try {
    for (const file of files) {
      if (file.size > 5 * 1024 * 1024) {
        ElMessage.warning(`图片 ${file.name} 超过 5MB，已跳过`);
        continue;
      }
      form.images.push(await uploadImage(file));
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '图片上传失败');
  } finally {
    uploading.value = false;
  }
}

function removeImage(index: number) {
  form.images.splice(index, 1);
}

async function submitForm() {
  if (!form.categoryId) {
    ElMessage.warning('请选择物品分类');
    return;
  }
  const validationError = validateListingDraft(form);
  if (validationError) {
    ElMessage.warning(validationError);
    return;
  }
  const tags = [...new Set(form.tags.map((tag) => tag.trim()).filter(Boolean))];
  if (tags.length > 6 || tags.some((tag) => tag.length > 16 || !/^[\u4e00-\u9fa5A-Za-z0-9_-]+$/.test(tag))) {
    ElMessage.warning('标签最多 6 个，每个为 1–16 位中英文、数字、下划线或短横线');
    return;
  }
  submitting.value = true;
  try {
    const payload: ItemUpsertPayload = {
      ...form,
      title: form.title.trim(),
      tags,
      campus: form.campus.trim(),
      pickupLocation: form.pickupLocation.trim(),
      salePrice: form.saleEnabled ? Number(form.salePrice) : null,
      dailyRent: form.rentEnabled ? Number(form.dailyRent) : null,
      depositAmount: form.rentEnabled ? Number(form.depositAmount || 0) : 0,
    };
    const result = isEdit.value ? await itemApi.update(itemId, payload) : await itemApi.create(payload);
    ElMessage.success(isEdit.value ? '物品信息已更新' : '发布成功，物品已上架');
    await router.push({ name: 'item-detail', params: { id: result.summary.id } });
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败');
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  try {
    const [categoryList, tags] = await Promise.all([catalogApi.categories(), itemApi.tags()]);
    categories.value = categoryList;
    suggestedTags.value = tags.map((tag) => tag.name);
    if (isEdit.value) {
      const detail = await itemApi.detail(itemId);
      if (!detail.canEdit && authStore.user?.id !== detail.owner.id) {
        throw new Error('没有权限编辑该物品');
      }
      Object.assign(form, {
        categoryId: detail.summary.categoryId,
        title: detail.summary.title,
        description: detail.description || '',
        conditionLevel: detail.summary.conditionLevel,
        campus: detail.summary.campus || '',
        pickupLocation: detail.pickupLocation || '',
        saleEnabled: detail.summary.saleEnabled,
        salePrice: detail.summary.salePrice ?? null,
        rentEnabled: detail.summary.rentEnabled,
        dailyRent: detail.summary.dailyRent ?? null,
        depositAmount: detail.summary.depositAmount ?? 0,
        tags: [...detail.summary.tags],
        images: [...detail.imageUrls],
      });
    }
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '页面数据加载失败');
    await router.push('/my-items');
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div class="editor-page" v-loading="loading">
    <div class="page-title-row">
      <div>
        <span class="section-index">ITEM ARCHIVE</span>
        <h1>{{ isEdit ? '编辑物品档案' : '发布校园闲置' }}</h1>
        <p>一件物品对应唯一档案，买断与租借价格、押金和交付地点一次说明。</p>
      </div>
      <el-button @click="router.back()">返回</el-button>
    </div>

    <el-form label-position="top" class="editor-form-card" @submit.prevent>
      <section class="form-section">
        <h2>基础信息</h2>
        <el-form-item label="物品名称" required>
          <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="如：高等数学同济第七版教材 / 微单相机按天租借" />
        </el-form-item>
        <div class="form-two-columns">
          <el-form-item label="物品分类" required>
            <el-select v-model="form.categoryId" placeholder="选择分类">
              <el-option v-for="category in categories" :key="category.id" :label="category.name" :value="category.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="成色等级" required>
            <el-select v-model="form.conditionLevel">
              <el-option v-for="(label, key) in conditionLabels" :key="key" :label="label" :value="key as ConditionLevel" />
            </el-select>
          </el-form-item>
          <el-form-item label="所在校区">
            <el-input v-model="form.campus" maxlength="64" placeholder="如：主校区 / 西校区" />
          </el-form-item>
          <el-form-item label="约定交付地点">
            <el-input v-model="form.pickupLocation" maxlength="128" placeholder="如：图书馆东门、三号教学楼" />
          </el-form-item>
        </div>
        <el-form-item label="物品说明">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="2000" show-word-limit placeholder="描述购买年份、磨损情况、配件清单与使用限制" />
        </el-form-item>
        <el-form-item label="标签（最多 6 个，可输入自定义标签后回车）">
          <el-select v-model="form.tags" multiple filterable allow-create default-first-option placeholder="选择或输入标签" style="width: 100%">
            <el-option v-for="tag in suggestedTags" :key="tag" :label="tag" :value="tag" />
          </el-select>
        </el-form-item>
      </section>

      <section class="form-section">
        <h2>流转方式与价格</h2>
        <div class="mode-switch-cards">
          <label class="mode-switch-card" :class="{ active: form.saleEnabled }">
            <div><el-checkbox v-model="form.saleEnabled" label="开放买断" size="large" /></div>
            <el-input-number v-model="form.salePrice" :disabled="!form.saleEnabled" :min="0.01" :precision="2" :step="5" controls-position="right" placeholder="买断价格（元）" />
          </label>
          <label class="mode-switch-card rent" :class="{ active: form.rentEnabled }">
            <div><el-checkbox v-model="form.rentEnabled" label="开放按天租借" size="large" /></div>
            <el-input-number v-model="form.dailyRent" :disabled="!form.rentEnabled" :min="0.01" :precision="2" :step="1" controls-position="right" placeholder="日租金（元/天）" />
          </label>
        </div>
        <el-form-item v-if="form.rentEnabled" label="租借押金（元）" required class="deposit-field">
          <el-input-number v-model="form.depositAmount" :min="0" :precision="2" :step="10" controls-position="right" />
          <span class="muted-text">押金仅作约定记录，在线支付不在本平台当前范围内。</span>
        </el-form-item>
      </section>

      <section class="form-section">
        <h2>物品图片（{{ form.images.length }} / 9）</h2>
        <p class="muted-text">支持 PNG、JPG、WebP，单张不超过 5MB；第一张作为列表封面。</p>
        <input ref="fileInput" type="file" accept="image/png,image/jpeg,image/webp" multiple hidden @change="selectImages" />
        <div class="image-upload-grid">
          <div v-for="(url, index) in form.images" :key="url" class="upload-preview-card">
            <img :src="url" alt="上传预览" />
            <span v-if="index === 0" class="cover-flag">封面</span>
            <el-button size="small" type="danger" text class="remove-image-btn" @click="removeImage(index)">移除</el-button>
          </div>
          <el-button v-if="form.images.length < 9" class="add-image-tile" :loading="uploading" @click="fileInput?.click()">+ 添加图片</el-button>
        </div>
      </section>

      <div class="editor-submit-bar">
        <span class="muted-text">发布后直接进入上架状态；可在“我的发布”中随时下架。</span>
        <el-button type="primary" size="large" :loading="submitting" @click="submitForm">{{ isEdit ? '保存修改' : '确认发布' }}</el-button>
      </div>
    </el-form>
  </div>
</template>
