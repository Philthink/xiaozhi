"""Pydantic 请求/响应模型"""

import re
from pydantic import BaseModel, ConfigDict, Field
from typing import List, Optional


def _to_camel(name: str) -> str:
    """snake_case → camelCase 转换，用于 Pydantic alias_generator"""
    parts = name.split("_")
    return parts[0] + "".join(p.title() for p in parts[1:])


# ========== 请求模型 ==========

class ParagraphItem(BaseModel):
    """段落项"""
    index: int = Field(..., description="段落序号")
    text: str = Field(..., description="段落文本")


class TaskOptions(BaseModel):
    """处理选项"""
    chunk_size: int = Field(default=1000, description="chunk目标大小(字符数)")
    overlap_sentences: int = Field(default=1, description="chunk间重叠的句子数")
    language: str = Field(default="zh-CN", description="语言")


class CorrectionRequest(BaseModel):
    """全文档纠错请求"""
    document_id: str = Field(default="", description="文档ID(透传)")
    paragraphs: List[ParagraphItem] = Field(..., description="段落列表")
    options: TaskOptions = Field(default_factory=TaskOptions, description="处理选项")


# ========== 响应模型 ==========

class CorrectionItem(BaseModel):
    """单条纠错结果"""
    paragraph_index: int = Field(..., description="段落序号")
    sentence_index: int = Field(..., description="句子序号")
    offset: int = Field(..., description="错误在句子内的字符偏移")
    error: str = Field(..., description="错误原文")
    correct: str = Field(..., description="修正文本")
    type: str = Field(default="SPELLING", description="错误类型")
    confidence: float = Field(default=0.0, description="置信度(0-1)")
    reason: str = Field(default="", description="错误原因")


class CorrectionData(BaseModel):
    """纠错数据"""
    corrections: List[CorrectionItem] = Field(default_factory=list)
    chunks_processed: int = Field(default=0, description="处理的chunk数量")
    llm_calls: int = Field(default=0, description="LLM调用次数")
    total_time_ms: int = Field(default=0, description="总处理时间(毫秒)")


class CorrectionResponse(BaseModel):
    """全文档纠错响应"""
    code: int = Field(default=0, description="状态码: 0成功")
    message: str = Field(default="success", description="提示信息")
    data: CorrectionData = Field(default_factory=CorrectionData)


# ========== 审核模块模型 ==========

class ReviewRuleItem(BaseModel):
    """审核规则项"""
    model_config = ConfigDict(populate_by_name=True, alias_generator=_to_camel)

    rule_id: int
    rule_type: str = Field(..., description="SEMANTIC/FORMULA/SQL")
    config_json: str = Field(..., description="规则配置JSON")


class ReviewSubmitRequest(BaseModel):
    """提交审核任务请求"""
    model_config = ConfigDict(populate_by_name=True, alias_generator=_to_camel)

    task_id: int
    callback_url: str
    callback_token: str
    doc_paragraphs: List[dict] = Field(default_factory=list, description="Word段落")
    ref_pdf_path: str = Field("", description="参考PDF文件路径")
    rules: List[ReviewRuleItem]


class ReviewResultItem(BaseModel):
    """单条审核结果"""
    rule_id: int
    rule_type: str
    rule_name: str = ""
    result: str = Field(..., description="PASS/FAIL/NOT_FOUND")
    doc_value: Optional[str] = None
    ref_value: Optional[str] = None
    detail: Optional[str] = None
