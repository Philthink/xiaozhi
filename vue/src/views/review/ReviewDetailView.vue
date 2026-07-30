<template>
  <div class="detail-page" v-loading="loading">
    <div class="detail-header">
      <el-button text @click="$router.push('/review')">← 返回列表</el-button>
      <h3>{{ task?.taskName || '审核详情' }}</h3>
      <div class="header-stats">
        <el-tag :type="statusType(task?.taskStatus)" size="small">{{ statusText(task?.taskStatus) }}</el-tag>
        <span v-if="task?.taskStatus === 0 && task?.queuePosition" class="queue-hint">
          排队中 第{{ task.queuePosition }}位
        </span>
        <el-tag type="success" size="small" v-if="task?.passedRules">通过 {{ task?.passedRules }}</el-tag>
        <el-tag type="danger" size="small" v-if="task?.failedRules">未通过 {{ task?.failedRules }}</el-tag>
        <el-tag size="small" v-if="task?.notFoundRules">未检测 {{ task?.notFoundRules }}</el-tag>
        <el-button v-if="task?.taskStatus === 4" size="small" type="warning" @click="handleRetry">重新审核</el-button>
      </div>
    </div>

    <el-row :gutter="16" class="detail-body">
      <!-- 左侧：原始文档 -->
      <el-col :span="12">
        <div class="panel">
          <div class="panel-title">待审核文档</div>
          <div class="panel-content">
            <p v-if="!task?.docContent" class="empty-text">文档内容由Python服务解析，请等待审核完成</p>
          </div>
        </div>
      </el-col>

      <!-- 右侧：审核结果 -->
      <el-col :span="12">
        <div class="panel">
          <div class="panel-title">审核结果</div>
          <div class="panel-content">
            <template v-if="task?.results?.length">
              <div
                v-for="r in task.results"
                :key="r.id"
                class="result-item"
                :class="'result-' + r.result.toLowerCase()"
              >
                <div class="result-header">
                  <el-tag size="small" :type="resultType(r.result)" effect="dark">
                    {{ resultText(r.result) }}
                  </el-tag>
                  <span class="result-rule-name">{{ r.ruleName || r.ruleType }}</span>
                  <el-tag size="small" :type="ruleTag(r.ruleType)" effect="plain">{{ ruleText(r.ruleType) }}</el-tag>
                </div>
                <div class="result-body">
                  <div class="result-field" v-if="r.docValue">
                    <span class="field-label">Word值:</span>
                    <span class="field-value">{{ r.docValue }}</span>
                  </div>
                  <div class="result-field" v-if="r.refValue">
                    <span class="field-label">参考值:</span>
                    <span class="field-value">{{ r.refValue }}</span>
                  </div>
                  <div class="result-detail" v-if="r.detail">{{ r.detail }}</div>
                </div>
              </div>
            </template>
            <div v-else class="empty-text">
              <template v-if="task?.taskStatus === 0">排队中（第{{ task?.queuePosition || '?' }}位），即将处理...</template>
              <template v-if="task?.taskStatus === 1 || task?.taskStatus === 2">AI审核中，请稍候...</template>
              <template v-else>暂无审核结果</template>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { reviewApi, type ReviewTaskVO } from '@/api/review'

const route = useRoute()
const loading = ref(false)
const task = ref<ReviewTaskVO | null>(null)

let pollTimer: ReturnType<typeof setInterval> | null = null

onMounted(async () => {
  await fetchDetail()
  // 未完成时轮询
  if (task.value && (task.value.taskStatus === 0 || task.value.taskStatus === 1 || task.value.taskStatus === 2)) {
    pollTimer = setInterval(fetchDetail, 3000)
  }
})

onUnmounted(() => { if (pollTimer) clearInterval(pollTimer) })

async function fetchDetail() {
  const id = Number(route.params.id)
  loading.value = true
  try {
    const r = await reviewApi.getTask(id)
    task.value = r.data
    // 完成后停止轮询
    if (r.data.taskStatus >= 3 && pollTimer) { clearInterval(pollTimer); pollTimer = null }
  } finally { loading.value = false }
}

async function handleRetry() {
  if (!task.value) return
  await reviewApi.retryTask(task.value.id)
  ElMessage.success('已重新提交')
  // 重新轮询
  if (!pollTimer) pollTimer = setInterval(fetchDetail, 3000)
  await fetchDetail()
}

function statusType(s?: number) { return s === 3 ? 'success' : s === 4 ? 'danger' : 'warning' }
function statusText(s?: number) { return s === 0 ? '待处理' : s === 1 ? 'PDF处理中' : s === 2 ? 'AI审核中' : s === 3 ? '已完成' : '失败' }
function resultType(r: string) { return r === 'PASS' ? 'success' : r === 'FAIL' ? 'danger' : 'warning' }
function resultText(r: string) { return r === 'PASS' ? '通过' : r === 'FAIL' ? '未通过' : '未检测到' }
function ruleTag(t: string) { return t === 'SEMANTIC' ? 'primary' : t === 'FORMULA' ? 'warning' : 'danger' }
function ruleText(t: string) { return t === 'SEMANTIC' ? '语义' : t === 'FORMULA' ? '公式' : 'SQL' }
</script>

<style scoped>
.detail-page { height: calc(100vh - 120px); display: flex; flex-direction: column; }
.detail-header {
  display: flex; align-items: center; gap: 16px; padding: 12px 16px;
  background: #fff; border-radius: 8px; margin-bottom: 12px; box-shadow: 0 1px 4px rgba(0,0,0,.06);
  flex-shrink: 0;
}
.detail-header h3 { flex: 1; margin: 0; font-size: 16px; }
.header-stats { display: flex; gap: 8px; align-items: center; }
.queue-hint { font-size: 13px; color: #909399; }
.detail-body { flex: 1; overflow: hidden; }
.panel { height: 100%; display: flex; flex-direction: column; background: #fff; border-radius: 8px; box-shadow: 0 1px 4px rgba(0,0,0,.06); }
.panel-title { padding: 14px 16px; font-weight: 600; border-bottom: 1px solid #ebeef5; flex-shrink: 0; }
.panel-content { flex: 1; overflow-y: auto; padding: 16px; }
.empty-text { color: #909399; text-align: center; padding: 40px; }
.result-item {
  padding: 12px; margin-bottom: 12px; border-radius: 8px;
  border: 1px solid #e4e7ed; border-left-width: 4px;
}
.result-pass { border-left-color: #67c23a; background: #f0f9eb; }
.result-fail { border-left-color: #e74c3c; background: #fef0f0; }
.result-not_found { border-left-color: #e6a23c; background: #fdf6ec; }
.result-header { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.result-rule-name { font-weight: 600; font-size: 15px; flex: 1; }
.result-body { font-size: 13px; color: #606266; }
.result-field { display: flex; gap: 8px; margin-bottom: 4px; }
.field-label { color: #909399; min-width: 60px; flex-shrink: 0; }
.field-value { word-break: break-all; }
.result-detail { margin-top: 6px; padding: 6px 8px; background: rgba(0,0,0,.03); border-radius: 4px; color: #909399; }
</style>
