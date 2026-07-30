<template>
  <div class="review-page">
    <div class="review-header">
      <el-button @click="$router.push('/correction/history')" text>
        ← 返回列表
      </el-button>
      <h3>{{ doc?.title || '文档审核' }}</h3>
      <div class="header-stats">
        <el-tag type="danger" size="small" v-if="pendingCount > 0">
          待处理 {{ pendingCount }}
        </el-tag>
        <el-tag type="success" size="small" v-if="doc?.acceptedCount">
          已接受 {{ doc?.acceptedCount }}
        </el-tag>
        <el-tag size="small" v-if="doc?.ignoredCount">
          已忽略 {{ doc?.ignoredCount }}
        </el-tag>
        <el-button
          v-if="doc?.taskStatus === 2 || doc?.taskStatus === 3"
          size="small" type="primary"
          @click="handleExport"
        >
          下载修正版
        </el-button>
      </div>
    </div>

    <el-row :gutter="16" class="review-body" v-loading="loading">
      <!-- 左侧：原文档展示 -->
      <el-col :span="12">
        <div class="panel original-panel">
          <div class="panel-title">原文档</div>
          <div class="panel-content">
            <div v-for="para in doc?.paragraphs" :key="para.id" class="orig-para">
              <p>{{ para.content || '(空行)' }}</p>
            </div>
            <el-empty v-if="!doc?.paragraphs?.length" description="暂无文档内容" />
          </div>
        </div>
      </el-col>

      <!-- 右侧：审核意见列表 -->
      <el-col :span="12">
        <div class="panel review-panel">
          <div class="panel-title">
            审核意见
            <span class="panel-subtitle">点击错误可定位到原文</span>
          </div>
          <div class="panel-content">
            <template v-if="groupedCorrections.length > 0">
              <div
                v-for="group in groupedCorrections"
                :key="group.paragraphIndex"
                class="review-group"
              >
                <div class="group-header">— 段落 {{ group.paragraphIndex + 1 }} —</div>
                <div
                  v-for="corr in group.items"
                  :key="corr.id"
                  class="review-item"
                  :class="statusClass(corr)"
                  @click="scrollToPara(corr.paragraphIndex)"
                >
                  <div class="item-badge">
                    <el-tag
                      :type="corr.userDecision === 1 ? 'success' : corr.userDecision === 2 ? 'info' : 'danger'"
                      size="small"
                    >
                      {{ corr.userDecision === 0 ? '待处理' : corr.userDecision === 1 ? '已接受' : '已忽略' }}
                    </el-tag>
                  </div>
                  <div class="item-text">
                    <span class="item-original">
                      <del>{{ corr.originalText }}</del>
                    </span>
                    <el-icon><ArrowRight /></el-icon>
                    <span class="item-correct">{{ corr.correctedText }}</span>
                  </div>
                  <div class="item-reason" v-if="corr.errorType">
                    类型: {{ errorTypeText(corr.errorType) }}
                  </div>
                  <div class="item-actions" v-if="corr.userDecision === 0">
                    <el-button size="small" type="primary" @click.stop="handleAccept(corr.id)">
                      接受
                    </el-button>
                    <el-button size="small" @click.stop="handleIgnore(corr.id)">
                      忽略
                    </el-button>
                  </div>
                </div>
              </div>
            </template>
            <el-empty v-else description="暂无纠错意见" />
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowRight } from '@element-plus/icons-vue'
import { correctionApi, type DocumentDetailVO, type CorrectionVO } from '@/api/correction'

const route = useRoute()
const loading = ref(false)
const doc = ref<DocumentDetailVO | null>(null)

/** 计算待处理数 */
const pendingCount = computed(() => {
  if (!doc.value) return 0
  return doc.value.totalCorrections - doc.value.acceptedCount - doc.value.ignoredCount
})

/** 按段落分组纠错 */
const groupedCorrections = computed(() => {
  if (!doc.value?.paragraphs) return []
  return doc.value.paragraphs
    .filter(p => p.corrections && p.corrections.length > 0)
    .map(p => ({
      paragraphIndex: p.paragraphIndex,
      items: p.corrections.sort((a, b) => a.sentenceIndex - b.sentenceIndex || a.offsetStart - b.offsetStart),
    }))
})

onMounted(async () => {
  const docId = Number(route.params.id)
  if (!docId) return
  loading.value = true
  try {
    const res = await correctionApi.getDetail(docId)
    doc.value = res.data
  } finally {
    loading.value = false
  }
})

/** 接受纠错 */
async function handleAccept(correctionId: number) {
  await correctionApi.confirm(correctionId, 1)
  const res = await correctionApi.getDetail(doc.value!.id)
  doc.value = res.data
  ElMessage.success('已接受')
}

/** 忽略纠错 */
async function handleIgnore(correctionId: number) {
  await correctionApi.confirm(correctionId, 2)
  const res = await correctionApi.getDetail(doc.value!.id)
  doc.value = res.data
  ElMessage.success('已忽略')
}

/** 下载修正版 */
function handleExport() {
  const token = localStorage.getItem('token')
  const url = `/api/correction/${doc.value!.id}/export`
  fetch(url, { headers: { Authorization: `Bearer ${token}` } })
    .then(r => r.blob())
    .then(blob => {
      const a = document.createElement('a')
      a.href = URL.createObjectURL(blob)
      a.download = `${doc.value!.title}_修正版.docx`
      a.click()
      URL.revokeObjectURL(a.href)
    })
}

function scrollToPara(paraIndex: number) {
  const el = document.querySelectorAll('.orig-para')[paraIndex]
  el?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

function statusClass(c: CorrectionVO) {
  if (c.userDecision === 1) return 'item-accepted'
  if (c.userDecision === 2) return 'item-ignored'
  return 'item-pending'
}

function errorTypeText(t: string) {
  if (t === 'SPELLING') return '错别字'
  if (t === 'GRAMMAR') return '语法错误'
  if (t === 'TYPO') return '打字错误'
  return t
}
</script>

<style scoped>
.review-page { height: calc(100vh - 120px); display: flex; flex-direction: column; }
.review-header {
  display: flex; align-items: center; gap: 16px;
  padding: 12px 16px; background: #fff; border-radius: 8px;
  margin-bottom: 12px; box-shadow: 0 1px 4px rgba(0,0,0,.06);
  flex-shrink: 0;
}
.review-header h3 { flex: 1; margin: 0; font-size: 16px; }
.header-stats { display: flex; gap: 8px; align-items: center; }
.review-body { flex: 1; overflow: hidden; }
.panel {
  height: 100%; display: flex; flex-direction: column;
  background: #fff; border-radius: 8px; box-shadow: 0 1px 4px rgba(0,0,0,.06);
}
.panel-title {
  padding: 14px 16px; font-weight: 600; font-size: 15px;
  border-bottom: 1px solid #ebeef5; flex-shrink: 0;
}
.panel-subtitle { font-weight: 400; font-size: 12px; color: #909399; margin-left: 8px; }
.panel-content {
  flex: 1; overflow-y: auto; padding: 16px;
}
.orig-para {
  padding: 8px 12px; margin-bottom: 4px;
  line-height: 1.8; font-size: 15px; color: #303133;
  border-left: 3px solid transparent; transition: background .2s;
}
.orig-para:hover { background: #f5f7fa; border-left-color: #409eff; }
.review-group { margin-bottom: 16px; }
.group-header {
  font-size: 12px; color: #909399; padding: 4px 0;
  border-bottom: 1px dashed #e4e7ed; margin-bottom: 8px;
}
.review-item {
  padding: 10px 12px; margin-bottom: 8px;
  border-radius: 6px; border: 1px solid #e4e7ed;
  cursor: pointer; transition: all .2s;
}
.review-item:hover { border-color: #409eff; background: #f0f7ff; }
.item-pending { border-left: 3px solid #e74c3c; }
.item-accepted { border-left: 3px solid #67c23a; background: #f0f9eb; }
.item-ignored { border-left: 3px solid #909399; background: #f5f7fa; }
.item-badge { margin-bottom: 4px; }
.item-text { display: flex; align-items: center; gap: 8px; font-size: 15px; margin-bottom: 4px; }
.item-original del { color: #e74c3c; font-weight: 500; }
.item-correct { color: #67c23a; font-weight: 600; }
.item-reason { font-size: 12px; color: #909399; margin-bottom: 6px; }
.item-actions { display: flex; gap: 6px; }
</style>
