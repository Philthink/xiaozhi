package com.xiaozhi.web.module.correction.service.impl;

import com.xiaozhi.web.module.correction.dto.CorrectionTaskDTO;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskResultDTO;
import com.xiaozhi.web.module.correction.service.AiCorrectionClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 模拟AI纠错客户端（开发/测试用）
 * <p>
 * 当配置 ai.service.mock=true 时启用此实现，
 * 不依赖真实的Python AI服务，返回模拟数据用于前端开发调试。
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "ai.service.mock", havingValue = "true")
public class DummyAiCorrectionClientImpl implements AiCorrectionClient {

    /** 预置的常见错别字词典 */
    private static final List<CorrectionEntry> DICTIONARY = List.of(
            new CorrectionEntry("公圆", "公园"),
            new CorrectionEntry("漂两", "漂亮"),
            new CorrectionEntry("数剧", "数据"),
            new CorrectionEntry("重倒", "重蹈"),
            new CorrectionEntry("按排", "安排"),
            new CorrectionEntry("在次", "再次"),
            new CorrectionEntry("做为一个", "作为一个"),
            new CorrectionEntry("因该", "应该"),
            new CorrectionEntry("不可推卸", "不可推卸"),
            new CorrectionEntry("不记其数", "不计其数")
    );

    @Override
    public CorrectionTaskResultDTO correctDocument(CorrectionTaskDTO task) {
        log.info("【模拟AI】处理文档: documentId={}, 段落数={}", task.getDocumentId(), task.getParagraphs().size());

        List<CorrectionTaskResultDTO.CorrectionItem> allCorrections = new ArrayList<>();

        for (CorrectionTaskDTO.ParagraphItem para : task.getParagraphs()) {
            String text = para.getText();

            // 在文本中查找预置的错误词
            for (CorrectionEntry entry : DICTIONARY) {
                int idx = 0;
                while ((idx = text.indexOf(entry.error, idx)) != -1) {
                    // 确定所在句子（简化：假设每句不超过100字符）
                    int sentenceIndex = 0;
                    int sentenceStart = 0;
                    String[] sentences = text.split("[。！？]");
                    int cumLen = 0;
                    for (int si = 0; si < sentences.length; si++) {
                        int sentLen = sentences[si].length() + (si < sentences.length - 1 ? 1 : 0);
                        if (idx >= cumLen && idx < cumLen + sentLen) {
                            sentenceIndex = si;
                            sentenceStart = cumLen;
                            break;
                        }
                        cumLen += sentLen;
                    }

                    int offsetInSentence = idx - sentenceStart;

                    CorrectionTaskResultDTO.CorrectionItem item = new CorrectionTaskResultDTO.CorrectionItem();
                    item.setParagraphIndex(para.getIndex());
                    item.setSentenceIndex(sentenceIndex);
                    item.setOffset(offsetInSentence);
                    item.setError(entry.error);
                    item.setCorrect(entry.correct);
                    item.setType("SPELLING");
                    item.setConfidence(new BigDecimal("0.95"));
                    item.setReason("模拟纠错：形近字");
                    allCorrections.add(item);

                    idx += entry.error.length();
                }
            }
        }

        log.info("【模拟AI】返回{}处纠错", allCorrections.size());

        CorrectionTaskResultDTO result = new CorrectionTaskResultDTO();
        result.setCode(0);
        result.setMessage("success");

        CorrectionTaskResultDTO.ResultData data = new CorrectionTaskResultDTO.ResultData();
        data.setCorrections(allCorrections);
        data.setChunksProcessed(task.getParagraphs().size());
        data.setLlmCalls(task.getParagraphs().size());
        data.setTotalTimeMs(500);
        result.setData(data);

        return result;
    }

    private record CorrectionEntry(String error, String correct) {
    }
}
