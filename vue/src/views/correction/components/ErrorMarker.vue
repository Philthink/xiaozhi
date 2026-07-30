<template>
  <el-popover
    :visible="visible"
    placement="bottom"
    :width="280"
    trigger="manual"
    @hide="visible = false"
  >
    <template #reference>
      <span
        class="error-marker"
        @click="showPopover"
        :title="`建议: ${correction?.correctedText}`"
      >
        {{ text }}
      </span>
    </template>

    <div class="suggest-card">
      <div class="suggest-header">
        <el-tag size="small" :type="tagType" effect="plain">
          {{ errorTypeText }}
        </el-tag>
        <span class="suggest-confidence">
          置信度: {{ (correction?.confidence || 0) * 100 }}%
        </span>
      </div>

      <div class="suggest-body">
        <div class="suggest-original">
          原词: <del class="error-text">{{ text }}</del>
        </div>
        <div class="suggest-correct">
          建议: <strong class="correct-text">{{ correction?.correctedText }}</strong>
        </div>
      </div>

      <div class="suggest-footer">
        <el-button size="small" type="primary" @click="handleAccept">
          接受修改
        </el-button>
        <el-button size="small" @click="handleIgnore">
          忽略
        </el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import type { CorrectionVO } from '@/api/correction'

const props = defineProps<{
  text: string
  correction?: CorrectionVO
}>()

const emit = defineEmits<{
  accept: []
  ignore: []
}>()

const visible = ref(false)

const tagType = computed(() => {
  const type = props.correction?.errorType
  if (type === 'GRAMMAR') return 'warning'
  if (type === 'TYPO') return 'info'
  return 'danger'
})

const errorTypeText = computed(() => {
  const type = props.correction?.errorType
  if (type === 'SPELLING') return '错别字'
  if (type === 'GRAMMAR') return '语法错误'
  if (type === 'TYPO') return '打字错误'
  return '错误'
})

function showPopover() {
  visible.value = true
}

function handleAccept() {
  visible.value = false
  emit('accept')
}

function handleIgnore() {
  visible.value = false
  emit('ignore')
}
</script>

<style scoped>
.error-marker {
  text-decoration: underline wavy #e74c3c 2px;
  text-underline-offset: 3px;
  cursor: pointer;
  background-color: rgba(231, 76, 60, 0.06);
  border-radius: 2px;
  padding: 0 2px;
  transition: background-color 0.2s;
}

.error-marker:hover {
  background-color: rgba(231, 76, 60, 0.15);
}

.suggest-card {
  font-size: 14px;
}

.suggest-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.suggest-confidence {
  font-size: 12px;
  color: #909399;
}

.suggest-body {
  margin-bottom: 12px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 6px;
}

.suggest-original {
  margin-bottom: 4px;
  color: #606266;
}

.error-text {
  color: #e74c3c;
  font-weight: 500;
}

.suggest-correct {
  color: #606266;
}

.correct-text {
  color: #67c23a;
  font-size: 15px;
}

.suggest-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}
</style>
