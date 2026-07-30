"""应用配置，从 .env 文件和环境变量读取"""

import os
from dotenv import load_dotenv

load_dotenv()


class Settings:
    """应用配置类"""

    # LLM 配置
    LLM_API_KEY: str = os.getenv("OPENROUTER_API_KEY", "LLM_API_KEY")
    LLM_BASE_URL: str = os.getenv("LLM_BASE_URL", "https://api.openai.com/v1")
    LLM_MODEL: str = os.getenv("LLM_MODEL", "gpt-4o-mini")
    LLM_TEMPERATURE: float = float(os.getenv("LLM_TEMPERATURE", "0.1"))
    LLM_MAX_TOKENS: int = int(os.getenv("LLM_MAX_TOKENS", "2048"))
    LLM_REQUEST_TIMEOUT: int = int(os.getenv("LLM_REQUEST_TIMEOUT", "60"))

    # 服务配置
    SERVICE_HOST: str = os.getenv("SERVICE_HOST", "0.0.0.0")
    SERVICE_PORT: int = int(os.getenv("SERVICE_PORT", "8000"))

    # Chunk 切分配置
    CHUNK_MAX_CHARS: int = int(os.getenv("CHUNK_MAX_CHARS", "1000"))
    CHUNK_OVERLAP_SENTENCES: int = int(os.getenv("CHUNK_OVERLAP_SENTENCES", "1"))
    MAX_CONCURRENT_LLM_CALLS: int = int(os.getenv("MAX_CONCURRENT_LLM_CALLS", "3"))

    # Worker Pool 配置
    OCR_WORKERS: int = int(os.getenv("OCR_WORKERS", "4"))
    REVIEW_WORKERS: int = int(os.getenv("REVIEW_WORKERS", "8"))

    # 请求校验
    MAX_TEXT_LENGTH: int = 50000  # 单文档最大字符数


settings = Settings()
