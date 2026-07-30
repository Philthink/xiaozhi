"""
文档纠错服务

核心编排逻辑：
1. 接收段落列表
2. 使用TextSplitter切分为chunks（带重叠）
3. 对每个chunk调用LLM纠错
4. 聚合结果并计算全局偏移（段落Index+句子Index+字符偏移）
5. 重叠区域去重（取置信度高的）
"""

import time
import logging
from typing import List, Dict
from concurrent.futures import ThreadPoolExecutor, as_completed

from app.config import settings
from app.utils.text_splitter import TextSplitter
from app.utils.prompt_templates import build_correction_messages
from app.service.llm_service import LLMService

logger = logging.getLogger(__name__)


class CorrectionService:
    """文档纠错服务"""

    def __init__(self):
        self.llm_service = LLMService()
        self.text_splitter = TextSplitter(
            max_chars=settings.CHUNK_MAX_CHARS,
            overlap_sentences=settings.CHUNK_OVERLAP_SENTENCES,
        )

    def correct_document(
        self, paragraphs: List[Dict], document_id: str = ""
    ) -> dict:
        """
        全文档纠错

        Args:
            paragraphs: [{"index": int, "text": str}, ...]
            document_id: 文档ID（透传）

        Returns:
            {
                "corrections": [...],
                "chunks_processed": int,
                "llm_calls": int,
                "total_time_ms": int,
            }
        """
        start_time = time.time()
        logger.info(f"开始处理文档{document_id}, 段落数: {len(paragraphs)}")

        # Step 1: 段落 → 句子 → chunks
        chunks = self.text_splitter.split(paragraphs)
        logger.info(f"文档切分为 {len(chunks)} 个chunks")

        # Step 2: 并发调用LLM处理每个chunk
        all_chunk_results = self._process_chunks_parallel(chunks)

        # Step 3: 聚合结果 + 计算全局偏移 + 去重
        corrections = self._aggregate_results(all_chunk_results)

        elapsed = int((time.time() - start_time) * 1000)
        logger.info(
            f"文档处理完成: {len(corrections)} 处纠错, "
            f"{len(chunks)} chunks, {elapsed}ms"
        )

        return {
            "corrections": corrections,
            "chunks_processed": len(chunks),
            "llm_calls": len(chunks),
            "total_time_ms": elapsed,
        }

    def _process_chunks_parallel(self, chunks: List[Dict]) -> List[List[Dict]]:
        """
        并发处理多个chunk

        每个chunk独立调用LLM，使用线程池控制并发
        """
        all_results = []
        max_workers = min(settings.MAX_CONCURRENT_LLM_CALLS, len(chunks))

        with ThreadPoolExecutor(max_workers=max_workers) as executor:
            future_to_chunk = {
                executor.submit(self._process_single_chunk, chunk): chunk
                for chunk in chunks
            }

            for future in as_completed(future_to_chunk):
                chunk = future_to_chunk[future]
                try:
                    result = future.result()
                    all_results.append({
                        "chunk_id": chunk["chunk_id"],
                        "corrections": result,
                        "sentences": chunk["sentences"],
                    })
                    logger.debug(
                        f"Chunk {chunk['chunk_id']} 完成: {len(result)} 处纠错"
                    )
                except Exception as e:
                    logger.error(f"Chunk {chunk['chunk_id']} 处理失败: {e}")
                    # chunk失败不中止整个流程，记录空结果
                    all_results.append({
                        "chunk_id": chunk["chunk_id"],
                        "corrections": [],
                        "sentences": chunk["sentences"],
                    })

        # 按chunk_id排序，保证结果顺序
        all_results.sort(key=lambda x: x["chunk_id"])
        return all_results

    def _process_single_chunk(self, chunk: Dict) -> List[Dict]:
        """
        处理单个chunk：调用LLM纠错，解析返回

        Returns:
            LLM返回的raw corrections列表（offset是全局的chunk内偏移）
        """
        chunk_text = chunk["text"]
        if not chunk_text.strip():
            return []

        messages = build_correction_messages(chunk_text)
        result = self.llm_service.chat_with_json(messages)

        if not result:
            return []

        corrections = result.get("corrections", [])
        return corrections

    def _aggregate_results(
        self, chunk_results: List[Dict]
    ) -> List[Dict]:
        """
        聚合所有chunk结果

        主要工作：
        1. 将chunk内的offset转换为全局坐标（paragraphIndex, sentenceIndex, offsetInSentence）
        2. 重叠区域去重（相同位置取置信度高的）
        3. 按文档结构排序

        Returns:
            [{
                "paragraph_index": int,
                "sentence_index": int,
                "offset": int,      # 句子内的字符偏移
                "error": str,
                "correct": str,
                "type": str,
                "confidence": float,
                "reason": str,
            }, ...]
        """
        # 构建句子位置索引：[{"para_idx", "sent_idx", "start_offset_in_chunk", "end_offset_in_chunk"}, ...]
        seen_positions = {}  # key: "(para_idx,sent_idx,offset)" → correction

        for chunk_result in chunk_results:
            corrections = chunk_result.get("corrections", [])
            sentences = chunk_result.get("sentences", [])

            # 构建chunk中每句话的起始偏移
            sentence_offsets = []
            chunk_offset = 0
            for sent in sentences:
                sentence_offsets.append({
                    "para_idx": sent["para_idx"],
                    "sent_idx": sent["sent_idx"],
                    "start": chunk_offset,
                    "end": chunk_offset + len(sent["text"]),
                })
                chunk_offset += len(sent["text"])

            # 将每个correction从chunk内offset转换为全局坐标
            for corr in corrections:
                chunk_offset = corr.get("offset", 0)
                error_text = corr.get("error", "")

                # 找到该offset所在的句子
                for so in sentence_offsets:
                    if so["start"] <= chunk_offset < so["end"]:
                        offset_in_sentence = chunk_offset - so["start"]

                        # 创建全局key用于去重
                        position_key = (
                            so["para_idx"],
                            so["sent_idx"],
                            offset_in_sentence,
                            error_text,
                        )

                        confidence = corr.get("confidence", 0.0)

                        # 如果已存在相同位置，取置信度高的
                        if position_key in seen_positions:
                            existing = seen_positions[position_key]
                            if confidence > existing.get("confidence", 0):
                                seen_positions[position_key] = {
                                    "paragraph_index": so["para_idx"],
                                    "sentence_index": so["sent_idx"],
                                    "offset": offset_in_sentence,
                                    "error": error_text,
                                    "correct": corr.get("correct", ""),
                                    "type": corr.get("type", "SPELLING"),
                                    "confidence": confidence,
                                    "reason": corr.get("reason", ""),
                                }
                        else:
                            seen_positions[position_key] = {
                                "paragraph_index": so["para_idx"],
                                "sentence_index": so["sent_idx"],
                                "offset": offset_in_sentence,
                                "error": error_text,
                                "correct": corr.get("correct", ""),
                                "type": corr.get("type", "SPELLING"),
                                "confidence": confidence,
                                "reason": corr.get("reason", ""),
                            }
                        break

        # 按(paragraph_index, sentence_index, offset)排序
        result = sorted(
            seen_positions.values(),
            key=lambda x: (x["paragraph_index"], x["sentence_index"], x["offset"]),
        )

        return result
