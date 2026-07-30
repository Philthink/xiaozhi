"""
LLM 服务封装
统一管理LLM调用，支持多种模型后端
"""

import json
import time
import logging
from typing import Optional

from langchain_openai import ChatOpenAI
from langchain_core.messages import HumanMessage, SystemMessage

from app.config import settings

logger = logging.getLogger(__name__)


class LLMService:
    """LLM调用服务"""

    def __init__(self):
        self._llm = None

    def _get_llm(self) -> ChatOpenAI:
        """延迟初始化LLM客户端"""
        if self._llm is None:
            self._llm = ChatOpenAI(
                model=settings.LLM_MODEL,
                temperature=settings.LLM_TEMPERATURE,
                max_tokens=settings.LLM_MAX_TOKENS,
                timeout=settings.LLM_REQUEST_TIMEOUT,
                api_key=settings.LLM_API_KEY,
                base_url=settings.LLM_BASE_URL,
            )
        return self._llm

    def chat(self, messages: list) -> str:
        """
        调用LLM进行对话

        Args:
            messages: [{"role": "system", "content": "..."},
                       {"role": "user", "content": "..."}]

        Returns:
            模型返回的文本内容
        """
        llm = self._get_llm()
        try:
            # 转换消息格式
            langchain_messages = []
            for msg in messages:
                role = msg.get("role", "user")
                content = msg.get("content", "")
                if role == "system":
                    langchain_messages.append(SystemMessage(content=content))
                else:
                    langchain_messages.append(HumanMessage(content=content))

            response = llm.invoke(langchain_messages)
            return response.content

        except Exception as e:
            logger.error(f"LLM调用失败: {e}")
            raise

    def chat_with_json(self, messages: list) -> Optional[dict]:
        """
        调用LLM并解析JSON返回

        Args:
            messages: 消息列表

        Returns:
            解析后的JSON字典，解析失败返回None
        """
        content = self.chat(messages)
        return self._parse_json(content)

    def _parse_json(self, content: str) -> Optional[dict]:
        """从LLM返回文本中提取并解析JSON"""
        if not content:
            return None

        # 尝试直接解析
        try:
            return json.loads(content)
        except json.JSONDecodeError:
            pass

        # 尝试提取 ```json ... ``` 块
        import re
        json_pattern = re.compile(r'```(?:json)?\s*\n?(.*?)\n?```', re.DOTALL)
        match = json_pattern.search(content)
        if match:
            try:
                return json.loads(match.group(1).strip())
            except json.JSONDecodeError:
                pass

        # 尝试找 { ... } 最外层
        brace_pattern = re.compile(r'\{.*\}', re.DOTALL)
        match = brace_pattern.search(content)
        if match:
            try:
                return json.loads(match.group(0))
            except json.JSONDecodeError:
                pass

        logger.error(f"无法解析LLM返回的JSON: content={content[:200]}")
        return None
