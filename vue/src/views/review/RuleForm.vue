<template>
  <el-dialog :model-value="true" :title="rule ? '编辑规则' : '新建规则'" width="600px" @close="emit('close')">
    <el-form :model="form" label-width="100px" size="default">
      <el-form-item label="规则名称" required>
        <el-input v-model="form.ruleName" placeholder="如：公司名称审核" />
      </el-form-item>
      <el-form-item label="规则类型" required>
        <el-select v-model="form.ruleType" style="width:100%">
          <el-option label="语义信息审核" value="SEMANTIC" />
          <el-option label="公式计算审核" value="FORMULA" />
          <el-option label="数据库比对审核" value="SQL" />
        </el-select>
      </el-form-item>

      <!-- 语义审核配置 -->
      <template v-if="form.ruleType === 'SEMANTIC'">
        <el-form-item label="字段名称" required>
          <el-input v-model="semantic.field_name" placeholder="如：公司名称" />
        </el-form-item>
        <el-form-item label="参考来源">
          <el-select v-model="semantic.source" style="width:100%">
            <el-option label="PDF参考文档" value="pdf" />
          </el-select>
        </el-form-item>
      </template>

      <!-- 公式计算配置 -->
      <template v-if="form.ruleType === 'FORMULA'">
        <el-form-item label="结果字段" required>
          <el-input v-model="formula.variable" placeholder="如：利润" />
        </el-form-item>
        <el-form-item label="公式表达式" required>
          <el-input v-model="formula.expression" placeholder="如：收入-支出" />
        </el-form-item>
        <el-form-item label="变量列表" required>
          <div v-for="(v, i) in formula.variables" :key="i" class="var-row">
            <el-input v-model="v.name" placeholder="变量名" style="width:200px" />
            <el-button v-if="formula.variables.length > 1" type="danger" :icon="Delete" circle size="small" @click="formula.variables.splice(i,1)" />
          </div>
          <el-button size="small" @click="formula.variables.push({name:''})">+ 添加变量</el-button>
        </el-form-item>
      </template>

      <!-- SQL比对配置 -->
      <template v-if="form.ruleType === 'SQL'">
        <el-form-item label="字段名称" required>
          <el-input v-model="sql.field_name" placeholder="如：合同金额" />
        </el-form-item>
        <el-form-item label="SQL语句" required>
          <el-input v-model="sql.sql" type="textarea" :rows="3" placeholder="SELECT amount FROM contract WHERE id = 1" />
        </el-form-item>
      </template>
    </el-form>

    <template #footer>
      <el-button @click="emit('close')">取消</el-button>
      <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import { reviewApi, type ReviewRuleVO } from '@/api/review'

const props = defineProps<{ rule: ReviewRuleVO | null }>()
const emit = defineEmits<{ close: []; saved: [] }>()

const saving = ref(false)
const form = reactive({ ruleName: '', ruleType: 'SEMANTIC' })
const semantic = reactive({ field_name: '', source: 'pdf' })
const formula = reactive({ variable: '', expression: '', variables: [{ name: '' }] })
const sql = reactive({ field_name: '', sql: '' })

// 编辑时回填
watch(() => props.rule, (r) => {
  if (!r) return
  form.ruleName = r.ruleName
  form.ruleType = r.ruleType
  try {
    const cfg = JSON.parse(r.configJson)
    if (r.ruleType === 'SEMANTIC') { semantic.field_name = cfg.field_name || ''; semantic.source = cfg.source || 'pdf' }
    else if (r.ruleType === 'FORMULA') {
      formula.variable = cfg.variable || ''; formula.expression = cfg.expression || ''
      formula.variables = cfg.variables || [{ name: '' }]
    } else if (r.ruleType === 'SQL') { sql.field_name = cfg.field_name || ''; sql.sql = cfg.sql || '' }
  } catch {}
}, { immediate: true })

function buildConfigJson(): string {
  if (form.ruleType === 'SEMANTIC') return JSON.stringify(semantic)
  if (form.ruleType === 'FORMULA') return JSON.stringify(formula)
  return JSON.stringify(sql)
}

async function handleSave() {
  saving.value = true
  try {
    const data = { ruleName: form.ruleName, ruleType: form.ruleType, configJson: buildConfigJson() }
    if (props.rule) await reviewApi.updateRule(props.rule.id, data)
    else await reviewApi.createRule(data)
    ElMessage.success('保存成功')
    emit('saved')
    emit('close')
  } catch { /* error in interceptor */ }
  finally { saving.value = false }
}
</script>

<style scoped>
.var-row { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
</style>
