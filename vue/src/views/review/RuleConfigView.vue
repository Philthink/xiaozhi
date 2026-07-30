<template>
  <div class="rule-page">
    <div class="page-header">
      <h2>审核规则配置</h2>
      <el-button type="primary" @click="showForm = true; editRule = null">新建规则</el-button>
    </div>

    <el-card v-loading="loading">
      <el-table :data="rules" stripe>
        <el-table-column prop="ruleName" label="规则名称" min-width="160" />
        <el-table-column label="类型" width="140">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.ruleType)" size="small">{{ typeText(row.ruleType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">
              {{ row.enabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="配置摘要" min-width="260">
          <template #default="{ row }">
            <code class="config-preview">{{ row.configJson }}</code>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="editRule = row; showForm = true">编辑</el-button>
            <el-popconfirm title="确认删除？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button link type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新建/编辑弹窗 -->
    <RuleForm v-if="showForm" :rule="editRule" @close="showForm = false" @saved="fetchRules" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { reviewApi, type ReviewRuleVO } from '@/api/review'
import RuleForm from './RuleForm.vue'

const loading = ref(false)
const rules = ref<ReviewRuleVO[]>([])
const showForm = ref(false)
const editRule = ref<ReviewRuleVO | null>(null)

onMounted(() => fetchRules())

async function fetchRules() {
  loading.value = true
  try { const r = await reviewApi.getRules(); rules.value = r.data } finally { loading.value = false }
}

async function handleDelete(id: number) {
  await reviewApi.deleteRule(id)
  await fetchRules()
}

function typeTag(t: string) { return t === 'SEMANTIC' ? 'primary' : t === 'FORMULA' ? 'warning' : 'danger' }
function typeText(t: string) { return t === 'SEMANTIC' ? '语义审核' : t === 'FORMULA' ? '公式计算' : '数据库比对' }
</script>

<style scoped>
.rule-page { max-width: 1200px; margin: 0 auto; }
.page-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.page-header h2 { font-size: 24px; color: #303133; }
.config-preview { font-size: 12px; color: #606266; word-break: break-all; }
</style>
