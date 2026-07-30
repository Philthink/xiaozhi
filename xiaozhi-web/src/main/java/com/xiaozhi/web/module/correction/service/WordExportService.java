package com.xiaozhi.web.module.correction.service;

import com.xiaozhi.web.module.correction.entity.DocCorrection;
import com.xiaozhi.web.module.correction.entity.DocDocument;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import com.xiaozhi.web.module.correction.mapper.DocCorrectionMapper;
import com.xiaozhi.web.module.correction.mapper.DocDocumentMapper;
import com.xiaozhi.web.module.correction.mapper.DocParagraphMapper;
import com.xiaozhi.web.module.file.entity.SysFile;
import com.xiaozhi.web.module.file.mapper.FileMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Word导出服务
 * <p>
 * 根据用户已接受的纠错建议，从原始docx生成修正版Word文档。
 * 策略：复制原始docx，找到每个段落，将错误文本替换为修正文本。
 */
@Slf4j
@Service
public class WordExportService {

    @Value("${file.upload.path}")
    private String fileUploadPath;

    @Resource
    private DocDocumentMapper docDocumentMapper;

    @Resource
    private DocParagraphMapper docParagraphMapper;

    @Resource
    private DocCorrectionMapper docCorrectionMapper;

    @Resource
    private FileMapper fileMapper;

    /**
     * 生成修正版Word文档并返回下载资源
     *
     * @param documentId 文档ID
     * @return 修正版Word文件资源
     */
    public org.springframework.core.io.Resource exportCorrectedWord(Long documentId) {
        // 1. 查询文档和文件信息
        DocDocument document = docDocumentMapper.selectById(documentId);
        SysFile sysFile = fileMapper.selectById(document.getFileId());

        // 2. 查询已接受的纠错
        List<DocCorrection> accepted = docCorrectionMapper.selectAcceptedByDocumentId(documentId);
        if (accepted.isEmpty()) {
            log.info("文档无已接受的纠错: documentId={}", documentId);
            return null;
        }

        // 按段落序号分组
        Map<Integer, List<DocCorrection>> byParagraph = accepted.stream()
                .collect(Collectors.groupingBy(DocCorrection::getParagraphIndex));

        try {
            // 3. 读取原始docx
            Path sourcePath = Paths.get(fileUploadPath, sysFile.getFilePath());
            XWPFDocument docx = new XWPFDocument(Files.newInputStream(sourcePath));

            // 4. 遍历段落，替换错误文本
            List<IBodyElement> elements = docx.getBodyElements();
            int paraIdx = 0;
            for (IBodyElement element : elements) {
                if (element.getElementType() != BodyElementType.PARAGRAPH) {
                    continue;
                }

                XWPFParagraph paragraph = (XWPFParagraph) element;
                List<DocCorrection> corrections = byParagraph.get(paraIdx);

                if (corrections != null && !corrections.isEmpty()) {
                    // 从后往前替换（避免偏移变化影响后续替换）
                    String fullText = paragraph.getText();
                    if (fullText == null) continue;

                    // 构建替换后的文本
                    StringBuilder sb = new StringBuilder(fullText);
                    // 由于句子级别替换更复杂，这里简化：在段落内查找替换
                    // 更精确的做法：按sentence定位，但段落内替换已足够
                    for (int i = corrections.size() - 1; i >= 0; i--) {
                        DocCorrection corr = corrections.get(i);
                        int idx = findLastOffset(fullText, corr);
                        if (idx >= 0) {
                            sb.replace(idx, idx + corr.getOriginalText().length(), corr.getCorrectedText());
                        }
                    }

                    // 替换段落文本（仅替换第一个run，保留格式）
                    if (!paragraph.getRuns().isEmpty()) {
                        XWPFRun firstRun = paragraph.getRuns().get(0);
                        firstRun.setText(sb.toString(), 0);
                    }
                }
                paraIdx++;
            }

            // 5. 生成输出文件
            String outputName = document.getTitle() + "_修正版.docx";
            Path outputPath = Paths.get(fileUploadPath, "export", outputName);
            Files.createDirectories(outputPath.getParent());

            try (FileOutputStream fos = new FileOutputStream(outputPath.toFile())) {
                docx.write(fos);
            }
            docx.close();

            log.info("修正版Word生成成功: path={}", outputPath);

            return new FileSystemResource(outputPath.toFile());

        } catch (Exception e) {
            log.error("生成修正版Word失败", e);
            return null;
        }
    }

    /**
     * 在段落文本中查找纠错对应的偏移
     */
    private int findLastOffset(String text, DocCorrection corr) {
        // 优先在句子对应的位置附近查找
        return text.lastIndexOf(corr.getOriginalText());
    }
}
