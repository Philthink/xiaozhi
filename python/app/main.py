"""
小智AI服务 - FastAPI 入口

启动: uvicorn app.main:app --reload --port 8000
"""

import logging
from fastapi import FastAPI

from app.config import settings
from app.router.correction import router as correction_router
from app.router.review import router as review_router

# 日志配置
logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s | %(name)s | %(levelname)s | %(message)s",
)
logger = logging.getLogger(__name__)

# 创建应用
app = FastAPI(
    title="小智AI服务",
    description="小智办公助手 - AI微服务（LLM纠错、聊天、文档处理）",
    version="1.0.0",
)

# 注册路由
app.include_router(correction_router)
app.include_router(review_router)


@app.get("/health")
async def health():
    """健康检查"""
    return {"status": "ok", "service": "xiaozhi-ai-python"}


@app.on_event("startup")
async def startup():
    """服务启动事件"""
    logger.info(
        f"小智AI服务启动 | 模型: {settings.LLM_MODEL} | "
        f"端口: {settings.SERVICE_PORT}"
    )


if __name__ == "__main__":
    import uvicorn
    uvicorn.run(
        "app.main:app",
        host=settings.SERVICE_HOST,
        port=settings.SERVICE_PORT,
        reload=True,
    )
