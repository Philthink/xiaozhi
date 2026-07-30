<template>
  <div class="history-page">
    <div class="page-header">
      <h2>审核历史</h2>
      <p class="page-desc">查看所有已上传的文档及纠错审核状态</p>
    </div>

    <el-card v-loading="loading" class="history-card">
      <el-table :data="docList" stripe style="width: 100%" @row-click="goReview">
        <el-table-column prop="title" label="文档名称" min-width="200" />
        <el-table-column prop="totalParagraphs" label="段落数" width="80" align="center" />
        <el-table-column label="纠错概览" width="260">
          <template #default="{ row }">
            <div class="correction-summary">
              <el-tag size="small" type="danger" v-if="row.pendingCount > 0">
                待处理 {{ row.pendingCount }}
              </el-tag>
              <el-tag size="small" type="success" v-if="row.acceptedCount > 0">
                已接受 {{ row.acceptedCount }}
              </el-tag>
              <el-tag size="small" v-if="row.ignoredCount > 0">
                已忽略 {{ row.ignoredCount }}
              </el-tag>
              <span v-if="row.totalCorrections === 0" class="no-errors">无错误</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="140" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.taskStatus)" size="small">
              {{ statusText(row.taskStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="上传时间" width="180" />
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click.stop="goReview(row)">
              审核
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-empty v-if="!loading && docList.length === 0" description="暂无审核记录" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { correctionApi, type DocumentListVO } from '@/api/correction'

const router = useRouter()
const loading = ref(false)
const docList = ref<DocumentListVO[]>([])

onMounted(async () => {
  loading.value = true
  try {
    const res = await correctionApi.getList()
    docList.value = res.data
  } finally {
    loading.value = false
  }
})

function goReview(row: DocumentListVO) {
  router.push(`/correction/review/${row.id}`)
}

function statusType(status: number) {
  if (status === 0) return 'info'
  if (status === 1) return 'warning'
  if (status === 2 || status === 3) return 'success'
  return 'info'
}

function statusText(status: number) {
  if (status === 0) return '待提交'
  if (status === 1) return 'AI处理中'
  if (status === 2) return '待审核'
  if (status === 3) return '已完结'
  return '未知'
}
</script>

<style scoped>
.history-page {
  max-width: 1200px;
  margin: 0 auto;
}
.page-header { margin-bottom: 20px; }
.page-header h2 { font-size: 24px; color: #303133; margin-bottom: 6px; }
.page-desc { color: #909399; font-size: 14px; }
.history-card :deep(.el-table__row) { cursor: pointer; }
.correction-summary { display: flex; gap: 6px; flex-wrap: wrap; }
.no-errors { color: #909399; font-size: 13px; }
</style>
