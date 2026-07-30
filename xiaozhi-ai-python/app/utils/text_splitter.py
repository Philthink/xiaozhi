"""
文本切分器

核心职责：将段落列表按语义切分为chunks
每个chunk约800-1200中文字符，相邻chunk之间保留一句话的重叠

切分策略：
1. 每个段落按句号/问号/感叹号等拆分为句子
2. 将所有句子线性排列，构建扁平句子列表
3. 按max_chars聚合为chunks
4. 相邻chunk之间保留overlap_sentences个句子的重叠
5. 返回每个chunk包含的原始句子引用（用于计算全局偏移）
"""

import re
import time
from typing import List, Tuple, Dict, Optional


class TextSplitter:
    """智能文本切分器"""

    # 中英文句子终止符
    SENTENCE_PATTERN = re.compile(
        r'[^。！？…\n\r.!?]+[。！？…\n\r.!?]?'
    )

    def __init__(self, max_chars: int = 1000, overlap_sentences: int = 1):
        """
        Args:
            max_chars: chunk目标字符数
            overlap_sentences: chunk间重叠的句子数
        """
        self.max_chars = max_chars
        self.overlap_sentences = overlap_sentences

    def split_paragraphs_into_sentences(
        self, paragraphs: List[Dict]
    ) -> List[Dict]:
        """
        将段落列表拆分为扁平句子列表

        Args:
            paragraphs: [{"index": int, "text": str}, ...]

        Returns:
            [{"para_idx": int, "sent_idx": int, "text": str}, ...]
        """
        sentences = []
        for para in paragraphs:
            para_idx = para["index"]
            text = para.get("text", "")

            # 按句子拆分
            sent_texts = self._split_sentences(text)

            for sent_idx, sent_text in enumerate(sent_texts):
                if sent_text.strip():
                    sentences.append({
                        "para_idx": para_idx,
                        "sent_idx": sent_idx,
                        "text": sent_text,
                    })

        return sentences

    def _split_sentences(self, text: str) -> List[str]:
        """
        将段落文本拆分为句子列表
        使用正则匹配中英文句子边界
        """
        if not text:
            return []

        # 使用正则匹配句子
        matches = self.SENTENCE_PATTERN.findall(text)
        if not matches:
            return [text]

        # 过滤空句子
        result = [s.strip() for s in matches if s.strip()]
        return result if result else [text]

    def build_chunks(
        self, sentences: List[Dict]
    ) -> List[Dict]:
        """
        将句子列表构建为chunks（带重叠）

        Args:
            sentences: [{"para_idx", "sent_idx", "text"}, ...]

        Returns:
            [{
                "chunk_id": int,
                "sentences": [{"para_idx", "sent_idx", "text"}, ...],
                "text": str,
                "sentence_range": (start_idx, end_idx),  # 在sentences列表中的范围
            }, ...]
        """
        if not sentences:
            return []

        chunks = []
        current_start = 0

        while current_start < len(sentences):
            chunk_end = current_start
            char_count = 0

            # 累计字符直到达到max_chars
            while chunk_end < len(sentences):
                sent_text = sentences[chunk_end]["text"]
                if char_count + len(sent_text) > self.max_chars and char_count > 0:
                    # 当前chunk已有内容，且再加一句就超了 → 结束此chunk
                    break
                char_count += len(sent_text)
                chunk_end += 1

            # 如果chunk没有任何内容，强制包含当前句子
            if chunk_end == current_start:
                chunk_end = current_start + 1

            # 提取chunk包含的句子
            chunk_sentences = sentences[current_start:chunk_end]
            chunk_text = "".join(s["text"] for s in chunk_sentences)

            chunks.append({
                "chunk_id": len(chunks),
                "sentences": chunk_sentences,
                "text": chunk_text,
                "sentence_range": (current_start, chunk_end - 1),
            })

            # 计算下一个chunk的起始位置（重叠）
            next_start = chunk_end - self.overlap_sentences
            if next_start <= current_start:
                # 防止原地踏步
                next_start = current_start + 1
            current_start = next_start

        return chunks

    def split(self, paragraphs: List[Dict]) -> List[Dict]:
        """
        完整的分段->句子->chunk流程

        Args:
            paragraphs: [{"index": int, "text": str}, ...]

        Returns:
            chunks列表
        """
        sentences = self.split_paragraphs_into_sentences(paragraphs)
        return self.build_chunks(sentences)
