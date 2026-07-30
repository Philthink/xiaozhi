package com.xiaozhi.web.module.correction.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaozhi.common.constant.CorrectionConstant;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.module.correction.entity.DocCorrection;
import com.xiaozhi.web.module.correction.entity.DocDocument;
import com.xiaozhi.web.module.correction.mapper.DocCorrectionMapper;
import com.xiaozhi.web.module.correction.mapper.DocDocumentMapper;
import com.xiaozhi.web.module.correction.service.CorrectionResultService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 纠错结果处理实现
 */
@Slf4j
@Service
public class CorrectionResultServiceImpl implements CorrectionResultService {

    @Resource
    private DocCorrectionMapper docCorrectionMapper;

    @Resource
    private DocDocumentMapper docDocumentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleUserDecision(Long correctionId, Integer decision, Long userId) {
        // 查询纠错记录
        DocCorrection correction = docCorrectionMapper.selectById(correctionId);
        if (correction == null) {
            throw new BusinessException(ErrorCode.CORRECTION_NOT_FOUND);
        }

        if (decision != CorrectionConstant.USER_DECISION_ACCEPTED
                && decision != CorrectionConstant.USER_DECISION_IGNORED) {
            throw new BusinessException(ErrorCode.PARAM_ERROR);
        }

        // 更新用户决定
        correction.setUserDecision(decision);
        docCorrectionMapper.updateById(correction);

        // 更新文档计数
        DocDocument document = docDocumentMapper.selectById(correction.getDocumentId());
        if (document != null) {
            if (decision == CorrectionConstant.USER_DECISION_ACCEPTED) {
                docDocumentMapper.incrementAccepted(document.getId());
            } else {
                docDocumentMapper.incrementIgnored(document.getId());
            }

            // 检查是否所有纠错都已处理
            long totalPending = docCorrectionMapper.selectCount(
                    Wrappers.lambdaQuery(DocCorrection.class)
                            .eq(DocCorrection::getDocumentId, document.getId())
                            .eq(DocCorrection::getUserDecision, 0));

            if (totalPending == 0 && document.getTotalCorrections() > 0) {
                document.setTaskStatus(CorrectionConstant.TASK_STATUS_FINISHED);
                docDocumentMapper.updateById(document);
                log.info("文档纠错已完结: documentId={}", document.getId());
            }
        }

        log.info("用户处理纠错: correctionId={}, decision={}", correctionId, decision);
    }
}
