package com.xiaozhi.web.module.correction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.correction.entity.DocDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

/**
 * 文档纠错任务 Mapper
 */
@Mapper
public interface DocDocumentMapper extends BaseMapper<DocDocument> {

    /**
     * 更新已处理计数
     */
    @Update("UPDATE doc_document SET accepted_count = accepted_count + 1 WHERE id = #{documentId}")
    int incrementAccepted(Long documentId);

    @Update("UPDATE doc_document SET ignored_count = ignored_count + 1 WHERE id = #{documentId}")
    int incrementIgnored(Long documentId);
}
