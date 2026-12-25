<template>
  <div>
    <el-card shadow="never">
      <div class="filters">
        <el-button type="success" @click="openAdd">新增轮播图</el-button>
      </div>

      <el-table :data="list" v-loading="loading" style="width:100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="图片" width="160">
          <template #default="{ row }">
            <el-image :src="row.imageUrl" style="width:140px;height:60px" fit="cover" />
          </template>
        </el-table-column>
        <el-table-column prop="bannerTitle" label="标题" min-width="160" />
        <el-table-column prop="position" label="位置" width="120" />
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.enableFlag !== 0" type="success" size="small">启用</el-tag>
            <el-tag v-else type="info" size="small">停用</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" link @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination background layout="total, prev, pager, next" :total="total" :page-size="pageSize" :current-page="pageNum" @current-change="load" />
      </div>
    </el-card>

    <el-dialog v-model="visible" :title="form.id ? '编辑轮播图' : '新增轮播图'" width="560px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="标题">
          <el-input v-model="form.bannerTitle" />
        </el-form-item>
        <el-form-item label="图片">
          <div class="image-field">
            <el-upload
              class="banner-uploader"
              drag
              :show-file-list="false"
              :http-request="uploadImage"
              accept="image/png,image/jpeg,image/webp,image/gif"
              :disabled="uploading">
              <div v-if="form.imageUrl" class="preview">
                <img :src="form.imageUrl" alt="banner" />
                <div class="preview-mask">
                  <el-icon v-if="uploading" class="spin"><Loading /></el-icon>
                  <el-icon v-else><RefreshRight /></el-icon>
                  <span>{{ uploading ? '上传中…' : '点击或拖拽更换' }}</span>
                </div>
              </div>
              <div v-else class="empty">
                <el-icon class="plus"><Plus /></el-icon>
                <div class="empty-text">{{ uploading ? '上传中…' : '点击或拖拽上传图片' }}</div>
                <div class="empty-hint">建议 1440×420，JPG / PNG，小于 5MB</div>
              </div>
            </el-upload>
            <el-input v-model="form.imageUrl" clearable placeholder="也可以直接粘贴图片地址" class="url-input">
              <template #prepend>URL</template>
            </el-input>
          </div>
        </el-form-item>
        <el-form-item label="链接URL">
          <el-input v-model="form.linkUrl" />
        </el-form-item>
        <el-form-item label="位置">
          <el-select v-model="form.position" style="width:100%">
            <el-option label="首页顶部" value="home" />
            <el-option label="会员页" value="member" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.enableFlag" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const loading = ref(false)
const saving = ref(false)
const visible = ref(false)
const uploading = ref(false)
const form = reactive({ id: null, bannerTitle: '', imageUrl: '', linkUrl: '', position: 'home', sort: 0, enableFlag: 1 })

const uploadImage = async (options) => {
  uploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', options.file)
    const data = await request.post('/common/upload', fd, { params: { dir: 'banner' } })
    form.imageUrl = data.url
    ElMessage.success('图片上传成功')
    options.onSuccess && options.onSuccess(data)
  } catch (e) {
    options.onError && options.onError(e)
    ElMessage.error('图片上传失败')
  } finally {
    uploading.value = false
  }
}

const load = async (p = 1) => {
  pageNum.value = p
  loading.value = true
  try {
    const data = await request.get('/admin/banner/list', { params: { pageNum: p, pageSize } })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

const openAdd = () => {
  Object.assign(form, { id: null, bannerTitle: '', imageUrl: '', linkUrl: '', position: 'home', sort: 0, enableFlag: 1 })
  visible.value = true
}

const openEdit = (row) => {
  Object.assign(form, row)
  visible.value = true
}

const save = async () => {
  if (!form.imageUrl || !form.imageUrl.trim()) {
    ElMessage.warning('请上传图片或填写图片地址')
    return
  }
  saving.value = true
  try {
    await request.post('/admin/banner', { ...form })
    ElMessage.success('保存成功')
    visible.value = false
    load(pageNum.value)
  } catch (e) {
    // ignore
  } finally {
    saving.value = false
  }
}

const remove = async (row) => {
  await ElMessageBox.confirm('确定删除该轮播图吗？', '提示', { type: 'warning' })
  try {
    await request.delete('/admin/banner/' + row.id)
    ElMessage.success('删除成功')
    load(pageNum.value)
  } catch (e) {
    // ignore
  }
}

onMounted(() => load())
</script>

<style scoped>
.filters { display: flex; gap: 10px; margin-bottom: 16px; }
.pager { margin-top: 16px; display: flex; justify-content: flex-end; }

.image-field { width: 100%; }

.banner-uploader {
  display: block;
}

.banner-uploader :deep(.el-upload-dragger) {
  padding: 0;
  border: 1px dashed var(--border-strong);
  border-radius: var(--radius-md);
  overflow: hidden;
  height: 140px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-subtle);
}

.banner-uploader :deep(.el-upload-dragger:hover) {
  border-color: var(--brand-400);
  background: var(--brand-50);
}

.preview {
  position: relative;
  width: 100%;
  height: 140px;
}

.preview img {
  width: 100%;
  height: 100%;
  object-fit: contain;
  background: var(--bg-subtle);
  display: block;
}

.preview-mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 13px;
  background: rgba(16, 24, 40, 0.45);
  opacity: 0;
  transition: opacity 0.2s ease;
}

.preview:hover .preview-mask {
  opacity: 1;
}

.empty {
  width: 100%;
  height: 140px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}

.plus {
  font-size: 24px;
  color: var(--brand-500);
}

.empty-text {
  font-size: 13px;
  color: var(--text-secondary);
}

.empty-hint {
  font-size: 12px;
  color: var(--text-tertiary);
}

.url-input {
  margin-top: 10px;
}

.spin {
  animation: spin 1s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}
</style>
