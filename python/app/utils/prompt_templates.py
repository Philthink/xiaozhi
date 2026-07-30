"""
Prompt 模板管理
集中管理所有LLM调用的提示词模板，便于维护和优化
"""

# ========== 中文文本纠错 Prompt ==========

CORRECTION_SYSTEM_PROMPT = """你是一位专业的中文文本纠错专家。
你的任务是找出用户输入文本中的所有错别字、语法错误和用词不当之处。
请严格按照JSON格式输出，不要添加任何解释或额外内容。"""

CORRECTION_USER_PROMPT = """请找出下面文本中的所有错误（错别字、语法错误、用词不当等）。

文本内容：
{text}

要求：
1. 错误必须以"词"为单位，不是单字
2. offset以字符数为单位（从0开始），在原文中定位
3. 每个错误独立一条记录
4. 置信度confidence在0-1之间
5. 如果没有错误，返回空数组

请严格按照以下JSON格式返回（不要包含其他内容）：
```json
{{
    "corrections": [
        {{
            "error": "错误的词",
            "correct": "正确的词",
            "offset": 错误在原文中的字符偏移位置,
            "type": "错误类型: SPELLING|GRAMMAR|TYPO",
            "confidence": 置信度(0-1),
            "reason": "错误原因简要说明"
        }}
    ]
}}
```"""


def build_correction_messages(text: str) -> list:
    """构建纠错LLM的消息列表"""
    return [
        {"role": "system", "content": CORRECTION_SYSTEM_PROMPT},
        {"role": "user", "content": CORRECTION_USER_PROMPT.format(text=text)},
    ]
