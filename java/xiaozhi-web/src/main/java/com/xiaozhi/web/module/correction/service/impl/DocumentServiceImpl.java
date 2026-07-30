package com.xiaozhi.web.module.correction.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.FileUploadConfig;
import com.xiaozhi.web.module.correction.entity.DocCorrection;
import com.xiaozhi.web.module.correction.entity.DocDocument;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import com.xiaozhi.web.module.correction.entity.DocSentence;
import com.xiaozhi.web.module.correction.mapper.DocCorrectionMapper;
import com.xiaozhi.web.module.correction.mapper.DocDocumentMapper;
import com.xiaozhi.web.module.correction.mapper.DocParagraphMapper;
import com.xiaozhi.web.module.correction.mapper.DocSentenceMapper;
import com.xiaozhi.web.module.correction.parse.WordParser;
import com.xiaozhi.web.module.correction.service.DocumentService;
import com.xiaozhi.web.module.correction.vo.*;
import com.xiaozhi.web.module.file.entity.SysFile;
import com.xiaozhi.web.module.file.service.FileService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档服务实现
 */
@Slf4j
@Service
public class DocumentServiceImpl implements DocumentService {

    @Resource
    private FileService fileService;

    @Resource
    private WordParser wordParser;

    @Resource
    private DocDocumentMapper docDocumentMapper;

    @Resource
    private DocParagraphMapper docParagraphMapper;

    @Resource
    private DocSentenceMapper docSentenceMapper;

    @Resource
    private DocCorrectionMapper docCorrectionMapper;

    @Resource
    private FileUploadConfig fileUploadConfig;

    @Override
    public List<DocumentListVO> listUserDocuments(Long userId) {
        List<DocDocument> docs = docDocumentMapper.selectList(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery(DocDocument.class)
                        .eq(DocDocument::getUserId, userId)
                        .orderByDesc(DocDocument::getCreateTime));
        return docs.stream().map(d -> {
            DocumentListVO vo = new DocumentListVO();
            vo.setId(d.getId());
            vo.setTitle(d.getTitle());
            vo.setTotalParagraphs(d.getTotalParagraphs());
            vo.setTotalCorrections(d.getTotalCorrections());
            vo.setAcceptedCount(d.getAcceptedCount());
            vo.setIgnoredCount(d.getIgnoredCount());
            vo.setPendingCount(d.getTotalCorrections() - d.getAcceptedCount() - d.getIgnoredCount());
            vo.setTaskStatus(d.getTaskStatus());
            vo.setCreateTime(d.getCreateTime() != null ? d.getCreateTime().toString() : "");
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DocumentDetailVO uploadAndParse(MultipartFile file, Long userId) {
        // 1. 保存文件
        SysFile sysFile = fileService.uploadFile(file, userId);

        // 2. POI解析Word文档
        WordParser.ParseResult parseResult;
        try(InputStream inputStream =
                    Files.newInputStream(
                            Paths.get(fileUploadConfig.getPath() + "/" + sysFile.getFilePath())
                    )) {
            // POI解析段落（句子拆分在段落落库后执行）
            parseResult = wordParser.parse(inputStream, file.getSize());
        } catch (IOException e) {
            log.error("文档解析失败", e);
            throw new BusinessException(ErrorCode.DOC_PARSE_FAILED);
        }

        List<DocParagraph> paragraphs = parseResult.getParagraphs();

        // 3. 创建文档任务记录
        String title = sysFile.getOriginalName();
        if (title != null && title.contains(".")) {
            title = title.substring(0, title.lastIndexOf("."));
        }

        DocDocument document = new DocDocument();
        document.setUserId(userId);
        document.setFileId(sysFile.getId());
        document.setTitle(title);
        document.setTotalParagraphs(paragraphs.size());
        document.setTotalSentences(0);
        document.setTotalCorrections(0);
        document.setAcceptedCount(0);
        document.setIgnoredCount(0);
        document.setTaskStatus(0); // 待提交
        document.setCreateTime(LocalDateTime.now());
        document.setUpdateTime(LocalDateTime.now());

        docDocumentMapper.insert(document);
        Long documentId = document.getId();

        // 4. 插入段落，设置documentId
        for (DocParagraph para : paragraphs) {
            para.setDocumentId(documentId);
        }
        if (!paragraphs.isEmpty()) {
            docParagraphMapper.batchInsert(paragraphs);
        }

        // 5. 对每个段落拆分为句子
        List<DocSentence> allSentences = new ArrayList<>();
        for (DocParagraph para : paragraphs) {
            List<DocSentence> sentences = wordParser.splitSentences(para);
            allSentences.addAll(sentences);
        }

        // 6. 批量插入句子
        if (!allSentences.isEmpty()) {
            docSentenceMapper.batchInsert(allSentences);
        }

        // 7. 更新文档的句子数
        document.setTotalSentences(allSentences.size());
        docDocumentMapper.updateById(document);

        log.info("文档解析入库完成: id={}, title={}, 段落={}, 句子={}",
                documentId, title, paragraphs.size(), allSentences.size());

        return buildDocumentDetail(document, paragraphs, allSentences, List.of());
    }

    @Override
    public DocumentDetailVO getDocumentDetail(Long documentId, Long userId) {
        // 查询文档
        DocDocument document = docDocumentMapper.selectById(documentId);
        if (document == null) {
            throw new BusinessException(ErrorCode.DOC_NOT_FOUND);
        }

        // 查询段落
        List<DocParagraph> paragraphs = docParagraphMapper.selectByDocumentId(documentId);

        // 查询句子
        List<DocSentence> sentences = docSentenceMapper.selectByDocumentId(documentId);

        // 查询纠错
        List<DocCorrection> corrections = docCorrectionMapper.selectByDocumentId(documentId);

        return buildDocumentDetail(document, paragraphs, sentences, corrections);
    }

    /**
     * 构建文档详情视图
     */
    private DocumentDetailVO buildDocumentDetail(
            DocDocument document,
            List<DocParagraph> paragraphs,
            List<DocSentence> sentences,
            List<DocCorrection> corrections) {

        DocumentDetailVO vo = new DocumentDetailVO();
        vo.setId(document.getId());
        vo.setTitle(document.getTitle());
        vo.setTotalParagraphs(document.getTotalParagraphs());
        vo.setTotalSentences(document.getTotalSentences());
        vo.setTotalCorrections(document.getTotalCorrections());
        vo.setAcceptedCount(document.getAcceptedCount());
        vo.setIgnoredCount(document.getIgnoredCount());
        vo.setTaskStatus(document.getTaskStatus());
        vo.setCreateTime(document.getCreateTime() != null
                ? document.getCreateTime().toString() : "");

        // 按paragraphId分组句子
        Map<Long, List<DocSentence>> sentenceMap = sentences.stream()
                .collect(Collectors.groupingBy(DocSentence::getParagraphId));

        // 按paragraphId分组纠错
        Map<Long, List<DocCorrection>> correctionMap = corrections.stream()
                .collect(Collectors.groupingBy(DocCorrection::getParagraphId));

        // 构建段落VO列表
        List<ParagraphVO> paragraphVOs = new ArrayList<>();
        for (DocParagraph para : paragraphs) {
            ParagraphVO paraVO = new ParagraphVO();
            paraVO.setId(para.getId());
            paraVO.setParagraphIndex(para.getParagraphIndex());
            paraVO.setContent(para.getContent());
            paraVO.setCharCount(para.getCharCount());

            // 句子VO
            List<DocSentence> paraSentences = sentenceMap.getOrDefault(para.getId(), List.of());
            List<SentenceVO> sentenceVOs = paraSentences.stream().map(s -> {
                SentenceVO sv = new SentenceVO();
                sv.setId(s.getId());
                sv.setSentenceIndex(s.getSentenceIndex());
                sv.setContent(s.getContent());
                sv.setStartOffset(s.getStartOffset());
                sv.setEndOffset(s.getEndOffset());
                sv.setCharCount(s.getCharCount());
                return sv;
            }).collect(Collectors.toList());
            paraVO.setSentences(sentenceVOs);

            // 纠错VO
            List<DocCorrection> paraCorrections = correctionMap.getOrDefault(para.getId(), List.of());
            List<CorrectionVO> correctionVOs = paraCorrections.stream().map(c -> {
                CorrectionVO cv = new CorrectionVO();
                cv.setId(c.getId());
                cv.setParagraphIndex(c.getParagraphIndex());
                cv.setSentenceIndex(c.getSentenceIndex());
                cv.setOffsetStart(c.getOffsetStart());
                cv.setOffsetEnd(c.getOffsetEnd());
                cv.setOriginalText(c.getOriginalText());
                cv.setCorrectedText(c.getCorrectedText());
                cv.setErrorType(c.getErrorType());
                cv.setConfidence(c.getConfidence());
                cv.setValidated(c.getValidated());
                cv.setUserDecision(c.getUserDecision());
                return cv;
            }).collect(Collectors.toList());
            paraVO.setCorrections(correctionVOs);

            paragraphVOs.add(paraVO);
        }

        vo.setParagraphs(paragraphVOs);
        return vo;
    }
}
