import request from './request'
import type { ApiResult } from './request'

/** 审核规则 */
export interface ReviewRuleVO {
  id: number
  ruleName: string
  ruleType: string   // SEMANTIC/FORMULA/SQL
  enabled: number
  configJson: string
  sortOrder: number
  createTime: string
}

/** 审核任务列表项 */
export interface ReviewTaskListVO {
  id: number
  taskName: string
  totalRules: number
  passedRules: number
  failedRules: number
  notFoundRules: number
  taskStatus: number
  errorMessage: string
  createTime: string
}

/** 审核结果 */
export interface ReviewResultVO {
  id: number
  ruleId: number
  ruleName: string
  ruleType: string
  result: string       // PASS/FAIL/NOT_FOUND
  docValue: string
  refValue: string
  detail: string
}

/** 审核任务详情 */
export interface ReviewTaskVO {
  id: number
  taskName: string
  totalRules: number
  passedRules: number
  failedRules: number
  notFoundRules: number
  taskStatus: number
  errorMessage: string
  createTime: string
  docContent: string
  results: ReviewResultVO[]
}

export const reviewApi = {
  // === 规则配置 ===
  getRules(enabledOnly?: boolean): Promise<ApiResult<ReviewRuleVO[]>> {
    const params = enabledOnly ? '?enabledOnly=true' : ''
    return request.get(`/review/rule/list${params}`).then(r => r.data)
  },
  createRule(data: { ruleName: string; ruleType: string; configJson: string }): Promise<ApiResult<ReviewRuleVO>> {
    return request.post('/review/rule/create', data).then(r => r.data)
  },
  updateRule(id: number, data: any): Promise<ApiResult<ReviewRuleVO>> {
    return request.put(`/review/rule/${id}`, data).then(r => r.data)
  },
  deleteRule(id: number): Promise<ApiResult<void>> {
    return request.delete(`/review/rule/${id}`).then(r => r.data)
  },

  // === 审核任务 ===
  createTask(docFile: File, refFile: File, taskName?: string, ruleIds?: string): Promise<ApiResult<ReviewTaskVO>> {
    const fd = new FormData()
    fd.append('docFile', docFile)
    fd.append('refFile', refFile)
    if (taskName) fd.append('taskName', taskName)
    if (ruleIds) fd.append('ruleIds', ruleIds)
    return request.post('/review/task/create', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then(r => r.data)
  },
  submitTask(id: number): Promise<ApiResult<void>> {
    return request.post(`/review/task/${id}/submit`).then(r => r.data)
  },
  retryTask(id: number): Promise<ApiResult<void>> {
    return request.post(`/review/task/${id}/retry`).then(r => r.data)
  },
  listTasks(): Promise<ApiResult<ReviewTaskListVO[]>> {
    return request.get('/review/task/list').then(r => r.data)
  },
  getTask(id: number): Promise<ApiResult<ReviewTaskVO>> {
    return request.get(`/review/task/${id}`).then(r => r.data)
  },
}
