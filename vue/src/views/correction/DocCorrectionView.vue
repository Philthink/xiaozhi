<template>
  <div class="correction-page">
    <div class="page-header">
      <h2>文档纠错</h2>
      <p class="page-desc">上传Word文档，AI自动检测错别字和语法错误</p>
    </div>

    <!-- 步骤一：上传文档 -->
    <DocUploader
      v-if="!store.hasDoc"
      :loading="store.loading"
      @upload="handleUpload"
    />

    <!-- 步骤二：文档纠错展示 -->
    <template v-else>
      <!-- 工具栏 -->
      <div class="toolbar">
        <div class="toolbar-left">
          <el-tag type="info" size="large">
            {{ store.currentDoc?.title }}
          </el-tag>
          <CorrectionProgress />
        </div>
        <div class="toolbar-right">
          <el-button
            v-if="store.currentDoc?.taskStatus === 0"
            type="primary"
            :loading="store.loading"
            @click="handleSubmit"
          >
            提交纠错
          </el-button>
          <el-button
            v-if="store.currentDoc?.taskStatus === 2 || store.currentDoc?.taskStatus === 3"
            type="success"
            @click="handleDownload"
          >
            下载修正版
          </el-button>
          <el-button @click="handleReset">重新上传</el-button>
        </div>
      </div>

      <!-- 文档预览区域 -->
      <DocViewer
        v-if="store.currentDoc?.paragraphs"
        :paragraphs="store.currentDoc.paragraphs"
        @accept="handleAccept"
        @ignore="handleIgnore"
      />
    </template>
  </div>
</template>

<script setup lang="ts">
import { onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useCorrectionStore } from '@/stores/correction'
import DocUploader from './components/DocUploader.vue'
import CorrectionProgress from './components/CorrectionProgress.vue'
import DocViewer from './components/DocViewer.vue'

const store = useCorrectionStore()

/** 上传文档 */
async function handleUpload(file: File) {
  await store.uploadDocument(file)
  ElMessage.success('文档上传并解析成功')
}

/** 提交纠错 */
async function handleSubmit() {
  try {
    await store.submitTask()
    ElMessage.success('纠错任务已提交')
  } catch (e: any) {
    ElMessage.error(e.message || '提交失败')
  }
}

/** 下载修正版 */
async function handleDownload() {
  if (!store.currentDoc) return
  try {
    const docId = store.currentDoc.id
    const token = localStorage.getItem('token')
    const response = await fetch(`/api/correction/${docId}/export`, {
      headers: { 'Authorization': `Bearer ${token}` },
    })
    if (!response.ok) throw new Error('下载失败')
    const blob = await response.blob()
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${store.currentDoc.title}_修正版.docx`
    a.click()
    URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  } catch (e: any) {
    ElMessage.error(e.message || '下载失败')
  }
}

/** 接受纠错 */
async function handleAccept(correctionId: number) {
  await store.handleDecision(correctionId, 1)
}

/** 忽略纠错 */
async function handleIgnore(correctionId: number) {
  await store.handleDecision(correctionId, 2)
}

/** 重新上传 */
function handleReset() {
  store.stopPolling()
  store.currentDoc = null
}

onUnmounted(() => {
  store.stopPolling()
})
</script>

<style scoped>
.correction-page {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h2 {
  font-size: 24px;
  color: #303133;
  margin-bottom: 8px;
}

.page-desc {
  color: #909399;
  font-size: 14px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 16px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 16px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.toolbar-right {
  display: flex;
  gap: 8px;
}
</style>
