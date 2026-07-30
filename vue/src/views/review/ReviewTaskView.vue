<template>
  <div class="review-page">
    <div class="page-header">
      <h2>智能文档审核</h2>
      <p class="page-desc">上传待审核Word和参考PDF，系统自动对比审核</p>
    </div>

    <!-- 新建审核任务 -->
    <el-card class="create-card" v-loading="creating">
      <div class="upload-row">
        <el-upload
          drag :auto-upload="false" :show-file-list="true" :limit="1"
          accept=".docx,.doc" :on-change="(f)=>docFile=f.raw"
          :file-list="docList" @remove="docFile=null"
        >
          <el-icon :size="40"><UploadFilled /></el-icon>
          <div><p>拖拽或选择 <b>待审核Word</b></p><p class="hint">.docx / .doc</p></div>
        </el-upload>
        <el-upload
          drag :auto-upload="false" :show-file-list="true" :limit="1"
          accept=".pdf" :on-change="(f)=>refFile=f.raw"
          :file-list="refList" @remove="refFile=null"
        >
          <el-icon :size="40"><UploadFilled /></el-icon>
          <div><p>拖拽或选择 <b>参考PDF</b></p><p class="hint">.pdf</p></div>
        </el-upload>
      </div>
      <div style="margin-top:12px;display:flex;gap:12px">
        <el-input v-model="taskName" placeholder="任务名称（可选）" style="width:300px" />
        <el-button type="primary" :disabled="!docFile || !refFile" @click="handleCreate">
          创建审核任务
        </el-button>
      </div>
    </el-card>

    <!-- 任务列表 -->
    <el-card class="list-card" v-loading="loading">
      <template #header><span>审核记录</span></template>
      <el-table :data="tasks" stripe @row-click="goDetail">
        <el-table-column prop="taskName" label="任务名称" min-width="160" />
        <el-table-column label="状态" width="140" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.taskStatus)" size="small">{{ statusText(row.taskStatus) }}</el-tag>
            <span v-if="row.taskStatus === 0 && row.queuePosition" class="queue-pos">
              第{{ row.queuePosition }}位
            </span>
          </template>
        </el-table-column>
        <el-table-column label="规则数" prop="totalRules" width="70" align="center" />
        <el-table-column label="通过" width="70" align="center">
          <template #default="{ row }"><span class="pass">{{ row.passedRules }}</span></template>
        </el-table-column>
        <el-table-column label="未通过" width="70" align="center">
          <template #default="{ row }"><span class="fail">{{ row.failedRules }}</span></template>
        </el-table-column>
        <el-table-column label="未检测" width="70" align="center">
          <template #default="{ row }"><span class="warn">{{ row.notFoundRules }}</span></template>
        </el-table-column>
        <el-table-column prop="createTime" label="时间" width="170" />
        <el-table-column label="操作" width="100" align="center">
          <template #default="{ row }">
            <el-button v-if="row.taskStatus === 4" type="warning" link size="small" @click.stop="handleRetry(row.id)">重试</el-button>
            <el-button type="primary" link size="small" @click.stop="goDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { reviewApi, type ReviewTaskListVO } from '@/api/review'

const router = useRouter()
const loading = ref(false)
const creating = ref(false)
const tasks = ref<ReviewTaskListVO[]>([])
const docFile = ref<File | null>(null)
const refFile = ref<File | null>(null)
const taskName = ref('')
const docList = reactive<any[]>([])
const refList = reactive<any[]>([])

onMounted(() => fetchTasks())

async function fetchTasks() {
  loading.value = true
  try { const r = await reviewApi.listTasks(); tasks.value = r.data } finally { loading.value = false }
}

async function handleCreate() {
  if (!docFile.value || !refFile.value) return
  creating.value = true
  try {
    await reviewApi.createTask(docFile.value, refFile.value, taskName.value || undefined)
    ElMessage.success('任务创建成功')
    docFile.value = null; refFile.value = null; docList.length = 0; refList.length = 0
    await fetchTasks()
  } finally { creating.value = false }
}

async function handleRetry(id: number) {
  await reviewApi.retryTask(id)
  ElMessage.success('已重新提交')
  await fetchTasks()
}

function goDetail(row: any) { router.push(`/review/task/${row.id}`) }
function statusType(s: number) { return s === 0 ? 'info' : s === 1 || s === 2 ? 'warning' : s === 3 ? 'success' : 'danger' }
function statusText(s: number) { return s === 0 ? '排队中' : s === 1 ? '提交中' : s === 2 ? '审核中' : s === 3 ? '已完成' : '失败' }
</script>

<style scoped>
.review-page { max-width: 1200px; margin: 0 auto; }
.page-header { margin-bottom: 20px; }
.page-header h2 { font-size: 24px; margin-bottom: 6px; }
.page-desc { color: #909399; font-size: 14px; }
.create-card { margin-bottom: 20px; }
.upload-row { display: flex; gap: 20px; }
.upload-row :deep(.el-upload-dragger) { width: 280px; padding: 20px; }
.hint { font-size: 12px; color: #909399; margin-top: 4px; }
.list-card { }
.pass { color: #67c23a; font-weight: 600; }
.fail { color: #e74c3c; font-weight: 600; }
.warn { color: #e6a23c; font-weight: 600; }
.queue-pos { font-size: 12px; color: #909399; margin-left: 4px; }
</style>
