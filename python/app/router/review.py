"""
审核路由
POST /ai/review/submit — 提交审核任务（异步，Worker Pool处理，完成后回调Java）
"""

import logging
from fastapi import APIRouter

from app.model.schemas import ReviewSubmitRequest
from app.service.review_service import worker_pool

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai", tags=["审核"])


@router.post("/review/submit")
async def submit_review(request: ReviewSubmitRequest):
    """
    提交审核任务

    Java将Word段落、PDF文件路径、审核规则一并发送。
    Python的Worker Pool异步处理PDF OCR和LLM审核，
    完成后通过callback_url回调Java接口。
    """
    # 转换为内部格式
    task_data = {
        "task_id": request.task_id,
        "callback_url": request.callback_url,
        "callback_token": request.callback_token,
        "doc_paragraphs": request.doc_paragraphs,
        "ref_pdf_path": request.ref_pdf_path,
        "rules": [
            {
                "rule_id": r.rule_id,
                "rule_type": r.rule_type,
                "config_json": r.config_json,
            }
            for r in request.rules
        ],
    }

    result = worker_pool.submit_task(task_data)

    return {
        "code": 0,
        "message": "success" if result.get("accepted") else "队列已满",
        "data": result,
    }
