<template>
  <div class="correction-progress" v-if="store.currentDoc">
    <el-progress
      :percentage="store.progressPercent"
      :status="progressStatus"
      :stroke-width="6"
      style="width: 200px"
    />
    <span class="progress-text">
      <template v-if="store.currentDoc.taskStatus === 1">
        AI处理中...
      </template>
      <template v-else>
        {{ store.currentDoc.acceptedCount || 0 }}/{{ store.currentDoc.totalCorrections || 0 }} 已处理
      </template>
    </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useCorrectionStore } from '@/stores/correction'

const store = useCorrectionStore()

const progressStatus = computed(() => {
  const s = store.currentDoc?.taskStatus
  if (s === 1) return 'warning' as const
  if (s === 2 || s === 3) return 'success' as const
  return undefined
})
</script>

<style scoped>
.correction-progress {
  display: flex;
  align-items: center;
  gap: 12px;
}

.progress-text {
  font-size: 13px;
  color: #909399;
  white-space: nowrap;
}
</style>
