package com.xiaozhi.web.module.correction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.correction.entity.DocParagraph;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 段落 Mapper
 */
@Mapper
public interface DocParagraphMapper extends BaseMapper<DocParagraph> {

    /**
     * 根据文档ID查询所有段落（按序号排序）
     */
    @Select("SELECT * FROM doc_paragraph WHERE document_id = #{documentId} ORDER BY paragraph_index ASC")
    List<DocParagraph> selectByDocumentId(@Param("documentId") Long documentId);

    /**
     * 批量插入段落
     */
    int batchInsert(List<DocParagraph> paragraphs);
}
