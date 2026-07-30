package com.xiaozhi.web.module.correction.parse;

import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import com.xiaozhi.web.module.correction.entity.DocSentence;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Word文档解析器（基于Apache POI）
 * <p>
 * 解析docx文件为段落+句子的结构化数据。
 * 使用 XWPFDocument.getBodyElements() 遍历全部body元素（包括空段落），
 * 然后对每个段落文本使用 SentenceBoundaryDetector 拆分为句子。
 * <p>
 * 注意：
 * - 不解析表格/图片/页眉页脚（第一阶段，后续可扩展）
 * - 保留空段落以保证文档结构完整性
 * - 单段长度不做截断（由后续Python AI服务处理chunk）
 */
@Slf4j
@Component
public class WordParser {

    /** 大文件阈值（超过此大小的文件需要流式解析） */
    private static final long LARGE_FILE_THRESHOLD = 20 * 1024 * 1024L; // 20MB

    private final SentenceBoundaryDetector sentenceBoundaryDetector;

    public WordParser(SentenceBoundaryDetector sentenceBoundaryDetector) {
        this.sentenceBoundaryDetector = sentenceBoundaryDetector;
    }

    /**
     * 解析Word文档
     *
     * @param inputStream docx文件输入流
     * @param fileSize   文件大小（字节），用于判断是否走流式解析
     * @return 解析结果（段落列表+句子列表）
     */
    public ParseResult parse(InputStream inputStream, long fileSize) {
        if (fileSize > LARGE_FILE_THRESHOLD) {
            log.warn("文件过大({}MB)，使用流式解析可能较慢", fileSize / 1024 / 1024);
        }

        try (XWPFDocument document = new XWPFDocument(inputStream)) {
            return doParse(document);
        } catch (IOException e) {
            log.error("Word文档解析失败", e);
            throw new BusinessException(ErrorCode.DOC_PARSE_FAILED);
        }
    }

    /**
     * 执行解析
     */
    private ParseResult doParse(XWPFDocument document) {
        List<DocParagraph> paragraphs = new ArrayList<>();
        List<DocSentence> sentences = new ArrayList<>();

        // 使用 getBodyElements() 遍历，保留全部文档结构
        List<IBodyElement> bodyElements = document.getBodyElements();

        for (int paraIdx = 0; paraIdx < bodyElements.size(); paraIdx++) {
            IBodyElement element = bodyElements.get(paraIdx);

            if (element.getElementType() != BodyElementType.PARAGRAPH) {
                // TODO: 表格处理（后续扩展）
                continue;
            }

            XWPFParagraph paragraph = (XWPFParagraph) element;
            String text = paragraph.getText();

            // 构建段落记录（即使空段落也保留序号）
            DocParagraph paraEntity = new DocParagraph();
            paraEntity.setParagraphIndex(paraIdx);
            paraEntity.setContent(text != null ? text : "");
            paraEntity.setCharCount(text != null ? text.length() : 0);
            paragraphs.add(paraEntity);
        }

        log.info("文档解析完成: 共 {} 个段落", paragraphs.size());
        return new ParseResult(paragraphs, sentences);
    }

    /**
     * 将段落拆分为句子（在段落ID确定后调用）
     *
     * @param paragraph 已持久化的段落
     * @return 句子列表
     */
    public List<DocSentence> splitSentences(DocParagraph paragraph) {
        List<DocSentence> sentences = new ArrayList<>();
        String content = paragraph.getContent();

        if (content == null || content.isEmpty()) {
            return sentences;
        }

        // 使用句子边界识别器拆分
        List<SentenceBoundaryDetector.SentenceSplit> splits =
                sentenceBoundaryDetector.split(content);

        for (int sentIdx = 0; sentIdx < splits.size(); sentIdx++) {
            SentenceBoundaryDetector.SentenceSplit split = splits.get(sentIdx);

            DocSentence sentence = new DocSentence();
            sentence.setParagraphId(paragraph.getId());
            sentence.setDocumentId(paragraph.getDocumentId());
            sentence.setSentenceIndex(sentIdx);
            sentence.setContent(split.getContent());
            sentence.setStartOffset(split.getStartOffset());
            sentence.setEndOffset(split.getEndOffset());
            sentence.setCharCount(split.getContent().length());
            sentences.add(sentence);
        }

        return sentences;
    }

    /**
     * 解析结果
     */
    @Data
    @AllArgsConstructor
    public static class ParseResult {
        /** 段落列表 */
        private List<DocParagraph> paragraphs;
        /** 句子列表 */
        private List<DocSentence> sentences;
    }
}
