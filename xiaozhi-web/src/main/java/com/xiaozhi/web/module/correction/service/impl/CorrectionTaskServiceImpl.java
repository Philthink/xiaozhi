package com.xiaozhi.web.module.correction.service.impl;

import com.xiaozhi.common.constant.CorrectionConstant;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskDTO;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskResultDTO;
import com.xiaozhi.web.module.correction.entity.DocCorrection;
import com.xiaozhi.web.module.correction.entity.DocDocument;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import com.xiaozhi.web.module.correction.entity.DocSentence;
import com.xiaozhi.web.module.correction.mapper.DocCorrectionMapper;
import com.xiaozhi.web.module.correction.mapper.DocDocumentMapper;
import com.xiaozhi.web.module.correction.mapper.DocParagraphMapper;
import com.xiaozhi.web.module.correction.mapper.DocSentenceMapper;
import com.xiaozhi.web.module.correction.parse.PositionValidator;
import com.xiaozhi.web.module.correction.service.AiCorrectionClient;
import com.xiaozhi.web.module.correction.service.CorrectionTaskService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

/**
 * 纠错任务编排实现
 * <p>
 * 使用信号量控制并发：
 * - 同一时间最多 max-concurrent-tasks 个文档在AI处理中
 * - 超出限制直接返回"系统繁忙"
 */
@Slf4j
@Service
public class CorrectionTaskServiceImpl implements CorrectionTaskService {

    /** 限流信号量 */
    private final Semaphore taskSemaphore;

    @Value("${correction.max-concurrent-tasks:3}")
    private int maxConcurrentTasks;

    @Resource
    private AiCorrectionClient aiCorrectionClient;

    @Resource
    private DocDocumentMapper docDocumentMapper;

    @Resource
    private DocParagraphMapper docParagraphMapper;

    @Resource
    private DocSentenceMapper docSentenceMapper;

    @Resource
    private DocCorrectionMapper docCorrectionMapper;

    @Resource
    private PositionValidator positionValidator;

    public CorrectionTaskServiceImpl() {
        this.taskSemaphore = new Semaphore(3, true);
    }

    @Override
    public void submitCorrectionTask(Long documentId) {
        // 1. 限流检查
        if (!taskSemaphore.tryAcquire()) {
            log.warn("纠错任务达到上限，拒绝提交: documentId={}", documentId);
            throw new BusinessException(ErrorCode.DOC_TASK_BUSY);
        }

        try {
            // 2. 更新文档状态为"AI处理中"
            DocDocument document = docDocumentMapper.selectById(documentId);
            if (document == null) {
                throw new BusinessException(ErrorCode.DOC_NOT_FOUND);
            }
            document.setTaskStatus(CorrectionConstant.TASK_STATUS_PROCESSING);
            docDocumentMapper.updateById(document);

            // 3. 获取段落列表
            List<DocParagraph> paragraphs = docParagraphMapper.selectByDocumentId(documentId);
            if (paragraphs.isEmpty()) {
                log.warn("文档没有段落: documentId={}", documentId);
                document.setTaskStatus(CorrectionConstant.TASK_STATUS_COMPLETED);
                docDocumentMapper.updateById(document);
                return;
            }

            // 4. 构建发送给Python的文档结构
            List<CorrectionTaskDTO.ParagraphItem> paragraphItems = paragraphs.stream()
                    .map(p -> new CorrectionTaskDTO.ParagraphItem(p.getParagraphIndex(), p.getContent()))
                    .collect(Collectors.toList());

            CorrectionTaskDTO task = CorrectionTaskDTO.build(
                    String.valueOf(documentId), paragraphItems);

            // 5. 调用Python AI服务（同步调用，内部分chunk并发处理）
            log.info("开始提交文档纠错任务: documentId={}, 段落数={}", documentId, paragraphItems.size());
            CorrectionTaskResultDTO result = aiCorrectionClient.correctDocument(task);

            // 6. 处理返回结果（二次校验、存储）
            processAiResult(document, result);

        } catch (BusinessException e) {
            // 更新文档状态为失败
            DocDocument doc = docDocumentMapper.selectById(documentId);
            if (doc != null) {
                doc.setTaskStatus(CorrectionConstant.TASK_STATUS_COMPLETED);
                docDocumentMapper.updateById(doc);
            }
            throw e;
        } catch (Exception e) {
            log.error("纠错任务处理异常: documentId={}", documentId, e);
            DocDocument doc = docDocumentMapper.selectById(documentId);
            if (doc != null) {
                doc.setTaskStatus(CorrectionConstant.TASK_STATUS_COMPLETED);
                docDocumentMapper.updateById(doc);
            }
            throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
        } finally {
            taskSemaphore.release();
        }
    }

    /**
     * 处理AI返回结果：二次校验 + 存储
     */
    @Transactional(rollbackFor = Exception.class)
    public void processAiResult(DocDocument document, CorrectionTaskResultDTO result) {
        if (result.getData() == null || result.getData().getCorrections().isEmpty()) {
            log.info("文档纠错完成，无错误: documentId={}", document.getId());
            document.setTaskStatus(CorrectionConstant.TASK_STATUS_COMPLETED);
            docDocumentMapper.updateById(document);
            return;
        }

        List<CorrectionTaskResultDTO.CorrectionItem> aiItems = result.getData().getCorrections();

        // 获取段落/句子映射（用于校验）
        List<DocParagraph> paragraphs = docParagraphMapper.selectByDocumentId(document.getId());
        Map<Integer, DocParagraph> paraMap = paragraphs.stream()
                .collect(Collectors.toMap(DocParagraph::getParagraphIndex, p -> p));

        List<DocSentence> sentences = docSentenceMapper.selectByDocumentId(document.getId());
        // key: "paragraphId:sentenceIndex"
        Map<String, List<DocSentence>> sentMap = sentences.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getParagraphId() + ":" + s.getSentenceIndex()));

        // 已有纠错记录（用于重叠检测）
        List<DocCorrection> existingCorrections = docCorrectionMapper.selectByDocumentId(document.getId());

        // 二次校验并构建实体
        List<DocCorrection> toSave = new ArrayList<>();
        for (CorrectionTaskResultDTO.CorrectionItem item : aiItems) {
            // 查找对应的段落和句子
            DocParagraph para = paraMap.get(item.getParagraphIndex());
            if (para == null) {
                log.warn("AI返回的段落序号不存在: paragraphIndex={}", item.getParagraphIndex());
                continue;
            }

            List<DocSentence> sentList = sentMap.get(para.getId() + ":" + item.getSentenceIndex());
            if (sentList == null || sentList.isEmpty()) {
                log.warn("AI返回的句子序号不存在: paraId={}, sentenceIndex={}",
                        para.getId(), item.getSentenceIndex());
                continue;
            }
            DocSentence sentence = sentList.get(0);

            // 校验位置
            PositionValidator.ValidationResult validation = positionValidator.validate(
                    item.getOffset(), item.getError(), sentence, existingCorrections);

            // 构建纠错记录
            DocCorrection correction = new DocCorrection();
            correction.setDocumentId(document.getId());
            correction.setParagraphId(para.getId());
            correction.setSentenceId(sentence.getId());
            correction.setParagraphIndex(item.getParagraphIndex());
            correction.setSentenceIndex(item.getSentenceIndex());
            correction.setOffsetStart(item.getOffset());
            correction.setOffsetEnd(item.getOffset() + item.getError().length());
            correction.setOriginalText(item.getError());
            correction.setCorrectedText(item.getCorrect());
            correction.setErrorType(item.getType() != null ? item.getType() : "SPELLING");
            correction.setConfidence(item.getConfidence() != null ? item.getConfidence() : BigDecimal.ZERO);
            correction.setValidated(validation.isPassed() ? 1 : 2); // 1通过 2不通过
            correction.setUserDecision(0); // 未处理

            toSave.add(correction);
        }

        // 批量插入
        if (!toSave.isEmpty()) {
            docCorrectionMapper.batchInsert(toSave);
        }

        // 更新文档状态
        document.setTotalCorrections(toSave.size());
        document.setTaskStatus(CorrectionConstant.TASK_STATUS_COMPLETED);
        docDocumentMapper.updateById(document);

        log.info("文档纠错结果处理完成: documentId={}, 存储{}条纠错",
                document.getId(), toSave.size());
    }
}
