import request from './request'
import type { ApiResult } from './request'

/** 纠错视图对象 */
export interface CorrectionVO {
  id: number
  paragraphIndex: number
  sentenceIndex: number
  offsetStart: number
  offsetEnd: number
  originalText: string
  correctedText: string
  errorType: string
  confidence: number
  validated: number
  userDecision: number
}

/** 句子视图对象 */
export interface SentenceVO {
  id: number
  sentenceIndex: number
  content: string
  startOffset: number
  endOffset: number
  charCount: number
}

/** 段落视图对象 */
export interface ParagraphVO {
  id: number
  paragraphIndex: number
  content: string
  charCount: number
  sentences: SentenceVO[]
  corrections: CorrectionVO[]
}

/** 文档列表视图 */
export interface DocumentListVO {
  id: number
  title: string
  totalParagraphs: number
  totalCorrections: number
  acceptedCount: number
  ignoredCount: number
  pendingCount: number
  taskStatus: number
  createTime: string
}

/** 文档详情视图 */
export interface DocumentDetailVO {
  id: number
  title: string
  fileName: string
  totalParagraphs: number
  totalSentences: number
  totalCorrections: number
  acceptedCount: number
  ignoredCount: number
  taskStatus: number
  paragraphs: ParagraphVO[]
  createTime: string
}

/** 纠错API */
export const correctionApi = {
  /** 获取文档历史列表 */
  getList(): Promise<ApiResult<DocumentListVO[]>> {
    return request.get('/correction/list').then(res => res.data)
  },

  /** 上传并解析文档 */
  /** 上传并解析文档 */
  upload(file: File): Promise<ApiResult<DocumentDetailVO>> {
    const formData = new FormData()
    formData.append('file', file)
    return request.post('/correction/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then(res => res.data)
  },

  /** 提交纠错任务 */
  submit(docId: number): Promise<ApiResult<void>> {
    return request.post(`/correction/${docId}/submit`).then(res => res.data)
  },

  /** 获取文档详情 */
  getDetail(docId: number): Promise<ApiResult<DocumentDetailVO>> {
    return request.get(`/correction/${docId}/detail`).then(res => res.data)
  },

  /** 获取文档状态 */
  getStatus(docId: number): Promise<ApiResult<DocumentDetailVO>> {
    return request.get(`/correction/${docId}/status`).then(res => res.data)
  },

  /** 确认/忽略纠错 */
  confirm(correctionId: number, decision: number): Promise<ApiResult<void>> {
    return request.post('/correction/confirm', {
      correctionId,
      decision,
    }).then(res => res.data)
  },

  /** 下载修正版文档 */
  getExportUrl(docId: number): string {
    return `/api/correction/${docId}/export`
  },
}
