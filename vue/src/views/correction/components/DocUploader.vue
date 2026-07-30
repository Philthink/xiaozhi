<template>
  <div class="upload-container">
    <el-upload
      drag
      action="#"
      :auto-upload="false"
      :show-file-list="false"
      :accept="'.docx'"
      :on-change="handleFileChange"
    >
      <el-icon class="upload-icon" :size="60">
        <UploadFilled />
      </el-icon>
      <div class="upload-text">
        <p>拖拽 .docx 文件到此处，或 <em>点击选择</em></p>
        <p class="upload-hint">仅支持 .docx 格式，最大 50MB</p>
      </div>
    </el-upload>
  </div>
</template>

<script setup lang="ts">
import { UploadFilled } from '@element-plus/icons-vue'

const emit = defineEmits<{
  upload: [file: File]
}>()

defineProps<{
  loading: boolean
}>()

function handleFileChange(uploadFile: any) {
  const file = uploadFile.raw as File
  if (!file) return

  // 校验文件类型
  if (!file.name.toLowerCase().endsWith('.docx')) {
    ElMessage.error('仅支持 .docx 格式')
    return
  }

  // 校验大小
  if (file.size > 50 * 1024 * 1024) {
    ElMessage.error('文件大小不能超过 50MB')
    return
  }

  emit('upload', file)
}
</script>

<style scoped>
.upload-container {
  background: #fff;
  border-radius: 12px;
  padding: 60px 40px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
}

.upload-icon {
  color: #409eff;
  margin-bottom: 16px;
}

.upload-text {
  color: #606266;
  font-size: 16px;
}

.upload-text em {
  color: #409eff;
  font-style: normal;
  font-weight: 500;
}

.upload-hint {
  font-size: 13px;
  color: #909399;
  margin-top: 8px;
}
</style>
