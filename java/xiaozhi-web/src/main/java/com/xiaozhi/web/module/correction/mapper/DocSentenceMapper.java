package com.xiaozhi.web.module.correction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.correction.entity.DocSentence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 句子 Mapper
 */
@Mapper
public interface DocSentenceMapper extends BaseMapper<DocSentence> {

    /**
     * 根据段落ID查询所有句子
     */
    @Select("SELECT * FROM doc_sentence WHERE paragraph_id = #{paragraphId} ORDER BY sentence_index ASC")
    List<DocSentence> selectByParagraphId(@Param("paragraphId") Long paragraphId);

    /**
     * 根据文档ID查询所有句子
     */
    @Select("SELECT * FROM doc_sentence WHERE document_id = #{documentId} ORDER BY id ASC")
    List<DocSentence> selectByDocumentId(@Param("documentId") Long documentId);

    /**
     * 批量插入句子
     */
    int batchInsert(List<DocSentence> sentences);
}
