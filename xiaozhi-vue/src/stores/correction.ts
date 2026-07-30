import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { correctionApi, type DocumentDetailVO, type ParagraphVO } from '@/api/correction'

/**
 * 纠错状态管理
 */
export const useCorrectionStore = defineStore('correction', () => {
  const currentDoc = ref<DocumentDetailVO | null>(null)
  const loading = ref(false)
  const polling = ref(false)

  /** 是否已上传文档 */
  const hasDoc = computed(() => currentDoc.value !== null)

  /** 任务状态文本 */
  const taskStatusText = computed(() => {
    const status = currentDoc.value?.taskStatus
    if (status === 0) return '待提交纠错'
    if (status === 1) return 'AI处理中...'
    if (status === 2) return '纠错已完成'
    if (status === 3) return '已完结'
    return '未知'
  })

  /** 进度百分比 */
  const progressPercent = computed(() => {
    const doc = currentDoc.value
    if (!doc || doc.totalCorrections === 0) return 0
    const handled = (doc.acceptedCount || 0) + (doc.ignoredCount || 0)
    return Math.round((handled / doc.totalCorrections) * 100)
  })

  /** 上传文档 */
  async function uploadDocument(file: File) {
    loading.value = true
    try {
      const res = await correctionApi.upload(file)
      currentDoc.value = res.data
      return res.data
    } finally {
      loading.value = false
    }
  }

  /** 提交纠错任务 */
  async function submitTask() {
    if (!currentDoc.value) return
    const docId = currentDoc.value.id
    await correctionApi.submit(docId)
    currentDoc.value.taskStatus = 1
    startPolling()
  }

  /** 刷新文档状态 */
  async function refreshStatus() {
    if (!currentDoc.value) return
    const res = await correctionApi.getDetail(currentDoc.value.id)
    currentDoc.value = res.data
    return res.data
  }

  /** 开始轮询（每2秒查一次状态） */
  let pollTimer: ReturnType<typeof setInterval> | null = null
  function startPolling() {
    if (pollTimer) return
    polling.value = true
    pollTimer = setInterval(async () => {
      const doc = await refreshStatus()
      if (doc && (doc.taskStatus === 2 || doc.taskStatus === 3)) {
        stopPolling()
      }
    }, 2000)
  }

  function stopPolling() {
    if (pollTimer) {
      clearInterval(pollTimer)
      pollTimer = null
    }
    polling.value = false
  }

  /** 确认/忽略 */
  async function handleDecision(correctionId: number, decision: number) {
    await correctionApi.confirm(correctionId, decision)
    await refreshStatus()
  }

  return {
    currentDoc,
    loading,
    polling,
    hasDoc,
    taskStatusText,
    progressPercent,
    uploadDocument,
    submitTask,
    refreshStatus,
    startPolling,
    stopPolling,
    handleDecision,
  }
})
