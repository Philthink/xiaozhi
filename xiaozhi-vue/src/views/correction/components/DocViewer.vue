<template>
  <div class="doc-viewer">
    <div
      v-for="para in paragraphs"
      :key="para.id"
      class="doc-paragraph"
    >
      <p class="para-content">
        <!-- 渲染段落文本：将普通文本和错误标记分段 -->
        <template v-for="(seg, idx) in buildSegments(para)" :key="idx">
          <ErrorMarker
            v-if="seg.type === 'error'"
            :text="seg.text"
            :correction="seg.correction"
            @accept="emit('accept', seg.correction!.id)"
            @ignore="emit('ignore', seg.correction!.id)"
          />
          <span v-else class="normal-text">{{ seg.text }}</span>
        </template>
      </p>
    </div>

    <!-- 空状态 -->
    <el-empty v-if="!paragraphs || paragraphs.length === 0" description="暂无文档内容" />
  </div>
</template>

<script setup lang="ts">
import type { ParagraphVO, CorrectionVO } from '@/api/correction'
import ErrorMarker from './ErrorMarker.vue'

interface TextSegment {
  type: 'normal' | 'error'
  text: string
  correction?: CorrectionVO
}

const props = defineProps<{
  paragraphs: ParagraphVO[]
}>()

const emit = defineEmits<{
  accept: [correctionId: number]
  ignore: [correctionId: number]
}>()

/**
 * 构建文本展示片段
 * 将段落文本按纠错位置切割为 [普通文本, 错误标记, 普通文本, ...]
 */
function buildSegments(para: ParagraphVO): TextSegment[] {
  const segments: TextSegment[] = []
  const text = para.content
  const corrections = (para.corrections || [])
    .filter(c => c.userDecision === 0) // 只展示未处理的
    .sort((a, b) => a.offsetStart - b.offsetStart)

  if (!corrections || corrections.length === 0) {
    segments.push({ type: 'normal', text })
    return segments
  }

  let cursor = 0
  for (const cor of corrections) {
    if (cor.offsetStart > cursor) {
      segments.push({ type: 'normal', text: text.slice(cursor, cor.offsetStart) })
    }
    segments.push({
      type: 'error',
      text: text.slice(cor.offsetStart, cor.offsetEnd),
      correction: cor,
    })
    cursor = cor.offsetEnd
  }

  if (cursor < text.length) {
    segments.push({ type: 'normal', text: text.slice(cursor) })
  }

  return segments
}
</script>

<style scoped>
.doc-viewer {
  background: #fff;
  border-radius: 8px;
  padding: 32px 40px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  min-height: 400px;
}

.doc-paragraph {
  margin-bottom: 16px;
  line-height: 1.8;
}

.para-content {
  font-size: 16px;
  color: #303133;
  line-height: 1.8;
  white-space: pre-wrap;
  word-wrap: break-word;
}

.normal-text {
  /* 普通文本样式 */
}
</style>
