"""
智能文档审核服务 — 双线程池架构（OCR + Review 分离）

架构：
1. OCR 线程池（ocr_workers=4）：仅处理 PDF OCR（pdfplumber/pytesseract），CPU/内存敏感
2. Review 线程池（review_workers=8）：仅处理 LLM 逐规则审核，网络 I/O 为主
3. 链式执行：OCR 完成 → 自动提交到 Review 线程池 → 全部完成 → 回调 Java

这样 OCR 不会被 LLM 调用阻塞，LLM 审核也不占用有限的 OCR Worker。
"""

import json
import logging
import time
import traceback
from concurrent.futures import ThreadPoolExecutor
from typing import List, Dict, Optional
from uuid import uuid4

import httpx

from app.config import settings
from app.service.llm_service import LLMService

logger = logging.getLogger(__name__)


class ReviewWorkerPool:
    """审核Worker池：拆分为 OCR 和 Review 两个线程池"""

    def __init__(self, ocr_workers: int = 4, review_workers: int = 8, max_queue: int = 8):
        self.ocr_workers = ocr_workers
        self.review_workers = review_workers
        self.max_queue = max_queue

        # 两个独立的线程池
        self.ocr_executor = ThreadPoolExecutor(max_workers=ocr_workers, thread_name_prefix="ocr")
        self.review_executor = ThreadPoolExecutor(max_workers=review_workers, thread_name_prefix="review")
        self.active_jobs: Dict[str, object] = {}  # job_id -> OCR future
        self.llm_service = LLMService()

        logger.info(f"ReviewWorkerPool 初始化: ocr_workers={ocr_workers}, review_workers={review_workers}, max_queue={max_queue}")

    def submit_task(self, task_data: dict) -> dict:
        """
        提交审核任务：先 OCR（ocr_executor），完成后自动 Review（review_executor）

        Args:
            task_data: {
                "task_id": int,
                "callback_url": str,
                "callback_token": str,
                "doc_paragraphs": [{"index":0, "text":"..."}],
                "ref_pdf_path": str,
                "rules": [{"rule_id":1, "rule_type":"SEMANTIC", "config_json":"{...}"}]
            }

        Returns:
            {"job_id": str, "accepted": bool}
        """
        # 检查队列是否已满（活跃的OCR任务数）
        if len(self.active_jobs) >= self.max_queue:
            return {"accepted": False, "reason": "队列已满"}

        job_id = f"rev_{uuid4().hex[:12]}"

        # Step 1: 提交OCR任务（受限 ocr_workers 个线程）
        ocr_future = self.ocr_executor.submit(self._do_ocr, task_data, job_id)
        self.active_jobs[job_id] = ocr_future

        # Step 1.5: OCR完成后的回调——自动提交到Review线程池
        def on_ocr_done(f):
            try:
                ref_texts = f.result(timeout=600)  # 最长等10分钟
                # Step 2: 提交到Review线程池（不限 ocr_workers）
                review_future = self.review_executor.submit(
                    self._do_review, task_data, ref_texts, job_id
                )
                review_future.add_done_callback(
                    lambda rf: self._on_worker_done(job_id, rf, task_data)
                )
            except Exception as e:
                logger.error(f"[{job_id}] OCR 阶段失败: {e}")
                logger.error(traceback.format_exc())
                # OCR失败时，直接回调Java报告失败
                self._callback_error(task_data, f"OCR处理失败: {str(e)}")
                self.active_jobs.pop(job_id, None)

        ocr_future.add_done_callback(on_ocr_done)

        logger.info(f"审核任务已提交: job_id={job_id}, task_id={task_data['task_id']}, ocr_active={len(self.active_jobs)}")
        return {"job_id": job_id, "accepted": True}

    # ==================== Step 1: OCR Worker ====================

    def _do_ocr(self, task_data: dict, job_id: str) -> List[Dict]:
        """仅做PDF OCR，返回按页的文本列表"""
        pdf_path = task_data.get("ref_pdf_path", "")
        if not pdf_path:
            logger.info(f"[{job_id}] 无参考PDF，跳过OCR")
            return []

        logger.info(f"[{job_id}] 开始PDF OCR: path={pdf_path}")
        return self._ocr_pdf_with_retry(pdf_path, job_id)

    def _ocr_pdf_with_retry(self, pdf_path: str, job_id: str, max_retries: int = 3) -> List[Dict]:
        """PDF OCR with retry"""
        for attempt in range(max_retries):
            try:
                texts = self._do_ocr_internal(pdf_path)
                if texts:
                    return texts
            except Exception as e:
                logger.warning(f"[{job_id}] PDF OCR第{attempt+1}次失败: {e}")
                if attempt < max_retries - 1:
                    time.sleep(5)
        logger.error(f"[{job_id}] PDF OCR全部重试失败: {pdf_path}")
        return []

    def _do_ocr_internal(self, pdf_path: str) -> List[Dict]:
        """
        PDF OCR策略：
        1. 先用pdfplumber提取文本
        2. 如果提取文本太少(<100字符)，降级到pytesseract OCR
        """
        pages = []

        # 策略1: pdfplumber 提取
        try:
            import pdfplumber
            with pdfplumber.open(pdf_path) as pdf:
                for i, page in enumerate(pdf.pages):
                    text = page.extract_text() or ""
                    if text.strip():
                        pages.append({"index": i, "text": text.strip()})
        except Exception as e:
            # Fallback: 尝试 PyPDF2
            try:
                from PyPDF2 import PdfReader
                reader = PdfReader(pdf_path)
                for i, page in enumerate(reader.pages):
                    text = page.extract_text() or ""
                    if text.strip():
                        pages.append({"index": i, "text": text.strip()})
            except Exception as e2:
                logger.warning(f"PDF文本提取失败，尝试OCR: {e2}")

        # 检查是否提取到足够文本
        all_text = " ".join(p.get("text", "") for p in pages)
        if len(all_text.strip()) < 100:
            logger.info("PDF文本不足，尝试OCR...")
            try:
                from pdf2image import convert_from_path
                import pytesseract
                images = convert_from_path(pdf_path, dpi=200)
                ocr_pages = []
                for i, img in enumerate(images):
                    text = pytesseract.image_to_string(img, lang='chi_sim+eng')
                    if text.strip():
                        ocr_pages.append({"index": i, "text": text.strip()})
                if ocr_pages:
                    pages = ocr_pages
            except Exception as e:
                logger.error(f"PDF OCR失败: {e}")

        return pages

    # ==================== Step 2: Review Worker ====================

    def _do_review(self, task_data: dict, ref_texts: List[Dict], job_id: str) -> List[dict]:
        """仅做LLM审核（不涉及OCR），接收OCR结果"""
        task_id = task_data["task_id"]
        logger.info(f"[{job_id}] 开始审核: task_id={task_id}, rules={len(task_data.get('rules', []))}")

        # 获取Word段落文本
        doc_texts = []
        for p in task_data.get("doc_paragraphs", []):
            text = p.get("text", "")
            if text:
                doc_texts.append({"index": p.get("index", 0), "text": text})

        # 逐规则执行
        results = []
        rules = task_data.get("rules", [])
        for rule in rules:
            try:
                result = self._execute_rule(rule, doc_texts, ref_texts, job_id)
                results.append(result)
            except Exception as e:
                logger.error(f"[{job_id}] 规则执行失败: rule_id={rule['rule_id']}, error={e}")
                results.append({
                    "rule_id": rule["rule_id"],
                    "rule_type": rule["rule_type"],
                    "rule_name": "",
                    "result": "NOT_FOUND",
                    "doc_value": None,
                    "ref_value": None,
                    "detail": f"审核异常: {str(e)}",
                })

        logger.info(f"[{job_id}] 审核完成: {len(results)} 条规则")
        return results

    def _execute_rule(self, rule: dict, doc_texts: List[Dict], ref_texts: List[Dict], job_id: str) -> dict:
        """执行单条审核规则"""
        rule_type = rule["rule_type"]
        config = json.loads(rule.get("config_json", "{}"))

        doc_full = "\n".join(p["text"] for p in doc_texts) if doc_texts else ""
        ref_full = "\n".join(p["text"] for p in ref_texts) if ref_texts else ""

        if rule_type == "SEMANTIC":
            return self._review_semantic(rule, config, doc_full, ref_full)
        elif rule_type == "FORMULA":
            return self._review_formula(rule, config, doc_full)
        elif rule_type == "SQL":
            return self._review_sql(rule, config, doc_full)
        else:
            return {
                "rule_id": rule["rule_id"],
                "rule_type": rule_type,
                "rule_name": config.get("field_name", ""),
                "result": "NOT_FOUND",
                "doc_value": None,
                "ref_value": None,
                "detail": f"不支持的规则类型: {rule_type}",
            }

    def _review_semantic(self, rule: dict, config: dict, doc_text: str, ref_text: str) -> dict:
        """语义信息审核：LLM从Word和PDF提取字段值，比对是否一致"""
        field_name = config.get("field_name", "")

        if not doc_text:
            return self._not_found(rule, config, "Word文档为空")

        # Prompt: 从Word提取该字段值
        word_prompt = f"""从以下文档内容中，找出"{field_name}"的值。
如果找到，返回该值；如果找不到，返回"NOT_FOUND"。
只返回值本身，不要解释。

文档内容：
{doc_text[:3000]}"""

        doc_value = self._llm_extract(word_prompt)

        if doc_value == "NOT_FOUND" or not doc_value:
            return self._not_found(rule, config, f"LLM未在Word中找到'{field_name}'")

        # 如果有PDF参考文档，也从PDF提取
        ref_value = ""
        if ref_text:
            ref_prompt = f"""从以下PDF文档内容中，找出"{field_name}"的值。
如果找到，返回该值；如果找不到，返回"NOT_FOUND"。
只返回值本身，不要解释。

文档内容：
{ref_text[:3000]}"""
            ref_value = self._llm_extract(ref_prompt)

        # 对比
        if ref_value and ref_value != "NOT_FOUND":
            if doc_value.strip() == ref_value.strip():
                return {
                    "rule_id": rule["rule_id"],
                    "rule_type": "SEMANTIC",
                    "rule_name": field_name,
                    "result": "PASS",
                    "doc_value": doc_value,
                    "ref_value": ref_value,
                    "detail": f"Word中的'{field_name}'与PDF参考文档一致",
                }
            else:
                return {
                    "rule_id": rule["rule_id"],
                    "rule_type": "SEMANTIC",
                    "rule_name": field_name,
                    "result": "FAIL",
                    "doc_value": doc_value,
                    "ref_value": ref_value,
                    "detail": f"Word中的'{field_name}'与PDF参考文档不一致",
                }
        else:
            return {
                "rule_id": rule["rule_id"],
                "rule_type": "SEMANTIC",
                "rule_name": field_name,
                "result": "PASS",
                "doc_value": doc_value,
                "ref_value": "未提供参考文档",
                "detail": f"Word中的'{field_name}'已提取({doc_value})，无参考文档可对比",
            }

    def _review_formula(self, rule: dict, config: dict, doc_text: str) -> dict:
        """公式计算审核：LLM提取变量值 → Python计算 → 对比文档结果"""
        variable = config.get("variable", "")
        expression = config.get("expression", "")
        variables = config.get("variables", [])

        if not doc_text:
            return self._not_found(rule, config, "Word文档为空")

        # LLM从文档提取各变量值
        var_names = ", ".join(v["name"] for v in variables)
        extract_prompt = f"""从以下文档内容中，找出以下字段的值：{var_names}
同时找出"{variable}"的值。

对于每个字段，返回格式：
字段名: 值

如果找不到某个字段，写"字段名: NOT_FOUND"
只返回上述格式内容，不要解释。

文档内容：
{doc_text[:4000]}"""

        llm_result = self._llm_extract(extract_prompt)
        if not llm_result:
            return self._not_found(rule, config, f"LLM未找到公式相关变量({var_names})")

        # 解析LLM返回提取各变量值
        parsed = self._parse_key_values(llm_result)

        # 检查是否提取到结果值
        doc_result = parsed.get(variable, "")
        if not doc_result or doc_result == "NOT_FOUND":
            return self._not_found(rule, config, f"LLM未在文档中找到'{variable}'的值")

        # 检查变量是否完整
        var_values = []
        for v in variables:
            val = parsed.get(v["name"], "NOT_FOUND")
            if val == "NOT_FOUND":
                return self._not_found(rule, config, f"LLM未找到变量'{v['name']}'的值")
            var_values.append(val)

        # Python公式计算（简化：提取数字后计算）
        try:
            import re
            nums = [float(re.search(r'[\d.]+', str(v)).group()) for v in var_values if re.search(r'[\d.]+', str(v))]
            if expression == "收入-支出" and len(nums) >= 2:
                calculated = nums[0] - nums[1]
            elif expression == "收入+支出" and len(nums) >= 2:
                calculated = nums[0] + nums[1]
            elif "*" in expression:
                parts = expression.split("*")
                calculated = 1
                for n in nums:
                    calculated *= n
            elif "/" in expression:
                calculated = nums[0] / nums[1] if len(nums) >= 2 and nums[1] != 0 else 0
            else:
                calculated = nums[0] if nums else 0

            # 对比
            try:
                doc_num = float(re.search(r'[\d.]+', str(doc_result)).group())
            except:
                return self._not_found(rule, config, f"无法从文档结果'{doc_result}'中提取数字")

            if abs(calculated - doc_num) < 0.01:
                return {
                    "rule_id": rule["rule_id"],
                    "rule_type": "FORMULA",
                    "rule_name": variable,
                    "result": "PASS",
                    "doc_value": doc_result,
                    "ref_value": f"计算过程: {'、'.join(f'{k}={v}' for k,v in parsed.items() if k != variable)} → 结果={calculated}",
                    "detail": f"公式{expression}计算结果({calculated})与文档中{variable}({doc_result})一致",
                }
            else:
                return {
                    "rule_id": rule["rule_id"],
                    "rule_type": "FORMULA",
                    "rule_name": variable,
                    "result": "FAIL",
                    "doc_value": doc_result,
                    "ref_value": f"计算过程: {'、'.join(f'{k}={v}' for k,v in parsed.items() if k != variable)} → 结果={calculated}",
                    "detail": f"公式计算结果({calculated})与文档中'{variable}'({doc_result})不一致",
                }
        except Exception as e:
            return self._not_found(rule, config, f"公式计算异常: {e}")

    def _review_sql(self, rule: dict, config: dict, doc_text: str) -> dict:
        """数据库比对审核：从Word提取字段值 → 执行SQL → 对比"""
        field_name = config.get("field_name", "")
        sql_query = config.get("sql", "")

        if not doc_text:
            return self._not_found(rule, config, "Word文档为空")

        # LLM从Word提取字段值
        extract_prompt = f"""从以下文档内容中，找出"{field_name}"的值。
如果找到，返回该值；如果找不到，返回"NOT_FOUND"。
只返回值本身，不要解释。

文档内容：
{doc_text[:3000]}"""

        doc_value = self._llm_extract(extract_prompt)
        if not doc_value or doc_value == "NOT_FOUND":
            return self._not_found(rule, config, f"LLM未在文档中找到'{field_name}'")

        # 执行SQL查询
        import os
        import mysql.connector
        db_value = None
        try:
            conn = mysql.connector.connect(
                host=os.getenv("MYSQL_HOST", "localhost"),
                port=int(os.getenv("MYSQL_PORT", "3306")),
                user=os.getenv("MYSQL_USER", "root"),
                password=os.getenv("MYSQL_PASSWORD", "root123"),
                database=os.getenv("MYSQL_DATABASE", "xiaozhi"),
            )
            cursor = conn.cursor()
            cursor.execute(sql_query)
            row = cursor.fetchone()
            if row:
                db_value = str(row[0])
            cursor.close()
            conn.close()
        except Exception as e:
            logger.warning(f"SQL查询执行失败: {e}")
            return {
                "rule_id": rule["rule_id"],
                "rule_type": "SQL",
                "rule_name": field_name,
                "result": "NOT_FOUND",
                "doc_value": doc_value,
                "ref_value": None,
                "detail": f"数据库查询失败: {e}",
            }

        if db_value is None:
            return {
                "rule_id": rule["rule_id"],
                "rule_type": "SQL",
                "rule_name": field_name,
                "result": "NOT_FOUND",
                "doc_value": doc_value,
                "ref_value": "数据库查询无结果",
                "detail": f"SQL查询无返回结果",
            }

        # 对比
        if doc_value.strip() == db_value.strip():
            return {
                "rule_id": rule["rule_id"],
                "rule_type": "SQL",
                "rule_name": field_name,
                "result": "PASS",
                "doc_value": doc_value,
                "ref_value": db_value,
                "detail": f"Word中的'{field_name}'({doc_value})与数据库查询结果一致",
            }
        else:
            return {
                "rule_id": rule["rule_id"],
                "rule_type": "SQL",
                "rule_name": field_name,
                "result": "FAIL",
                "doc_value": doc_value,
                "ref_value": db_value,
                "detail": f"Word中的'{field_name}'({doc_value})与数据库查询结果({db_value})不一致",
            }

    def _llm_extract(self, prompt: str) -> Optional[str]:
        """调用LLM提取信息（带重试）"""
        for attempt in range(3):
            try:
                messages = [
                    {"role": "system", "content": "你是一个结构化信息提取助手。只返回提取到的值，不要多余解释。"},
                    {"role": "user", "content": prompt},
                ]
                result = self.llm_service.chat(messages)
                if result and result.strip():
                    return result.strip()
            except Exception as e:
                logger.warning(f"LLM提取第{attempt+1}次失败: {e}")
                if attempt < 2:
                    time.sleep(3)
        return None

    def _parse_key_values(self, text: str) -> dict:
        """解析LLM返回的键值对文本"""
        result = {}
        for line in text.strip().split("\n"):
            if ":" in line:
                key, val = line.split(":", 1)
                result[key.strip()] = val.strip()
        return result

    def _not_found(self, rule: dict, config: dict, reason: str) -> dict:
        return {
            "rule_id": rule["rule_id"],
            "rule_type": rule["rule_type"],
            "rule_name": config.get("field_name", config.get("variable", "")),
            "result": "NOT_FOUND",
            "doc_value": None,
            "ref_value": None,
            "detail": reason,
        }

    # ==================== 回调相关 ====================

    def _on_worker_done(self, job_id: str, future, task_data: dict):
        """Review Worker完成 → 回调Java"""
        try:
            results = future.result()
            callback_url = task_data.get("callback_url", "")
            callback_token = task_data.get("callback_token", "")

            if callback_url:
                body = {
                    "task_id": task_data["task_id"],
                    "status": "completed",
                    "results": results,
                }
                resp = httpx.post(
                    callback_url,
                    json=body,
                    headers={
                        "X-Internal-Token": callback_token,
                        "Content-Type": "application/json",
                    },
                    timeout=30,
                )
                logger.info(f"回调Java完成: task_id={task_data['task_id']}, status={resp.status_code}")
            else:
                logger.warning(f"无回调URL: task_id={task_data['task_id']}")
        except Exception as e:
            logger.error(f"Worker回调失败: job_id={job_id}, error={traceback.format_exc()}")
        finally:
            self.active_jobs.pop(job_id, None)

    def _callback_error(self, task_data: dict, error_msg: str):
        """OCR阶段失败时回调Java，让Java标记任务失败"""
        callback_url = task_data.get("callback_url", "")
        if not callback_url:
            return
        try:
            resp = httpx.post(
                callback_url,
                json={
                    "task_id": task_data["task_id"],
                    "status": "failed",
                    "error_message": error_msg,
                },
                headers={
                    "X-Internal-Token": task_data.get("callback_token", ""),
                    "Content-Type": "application/json",
                },
                timeout=10,
            )
            logger.info(f"OCR失败回调Java: task_id={task_data['task_id']}, status={resp.status_code}")
        except Exception:
            logger.exception(f"错误回调失败: task_id={task_data.get('task_id')}")


# 全局单例 —— 从配置读取Worker数量
worker_pool = ReviewWorkerPool(
    ocr_workers=settings.OCR_WORKERS,
    review_workers=settings.REVIEW_WORKERS,
)
