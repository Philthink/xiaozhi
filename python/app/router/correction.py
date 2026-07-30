"""
纠错路由 - REST API
POST /ai/correct-document  全文档纠错
"""

import logging
from fastapi import APIRouter

from app.model.schemas import CorrectionRequest, CorrectionResponse, CorrectionData, CorrectionItem
from app.service.correction_service import CorrectionService

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai", tags=["纠错"])
correction_service = CorrectionService()


@router.post("/correct-document", response_model=CorrectionResponse)
async def correct_document(request: CorrectionRequest):
    """
    全文档纠错接口

    接收Java服务发来的完整文档段落列表，
    内部切分为chunks后调用LLM进行纠错，
    返回包含位置信息的纠错结果列表。
    """
    paragraphs = [
        {"index": p.index, "text": p.text}
        for p in request.paragraphs
    ]

    result = correction_service.correct_document(
        paragraphs=paragraphs,
        document_id=request.document_id,
    )

    # 转换为响应模型
    corrections = [
        CorrectionItem(
            paragraph_index=c["paragraph_index"],
            sentence_index=c["sentence_index"],
            offset=c["offset"],
            error=c["error"],
            correct=c["correct"],
            type=c.get("type", "SPELLING"),
            confidence=c.get("confidence", 0.0),
            reason=c.get("reason", ""),
        )
        for c in result.get("corrections", [])
    ]

    return CorrectionResponse(
        code=0,
        message="success",
        data=CorrectionData(
            corrections=corrections,
            chunks_processed=result.get("chunks_processed", 0),
            llm_calls=result.get("llm_calls", 0),
            total_time_ms=result.get("total_time_ms", 0),
        ),
    )
