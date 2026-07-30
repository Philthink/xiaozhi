package com.xiaozhi.web.module.correction.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.correction.entity.DocCorrection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 纠错记录 Mapper
 */
@Mapper
public interface DocCorrectionMapper extends BaseMapper<DocCorrection> {

    /**
     * 根据文档ID查询所有纠错记录
     */
    @Select("SELECT * FROM doc_correction WHERE document_id = #{documentId} ORDER BY paragraph_index, sentence_index, offset_start")
    List<DocCorrection> selectByDocumentId(@Param("documentId") Long documentId);

    /**
     * 查询文档中用户已接受的纠错记录
     */
    @Select("SELECT * FROM doc_correction WHERE document_id = #{documentId} AND user_decision = 1 ORDER BY paragraph_index, sentence_index")
    List<DocCorrection> selectAcceptedByDocumentId(@Param("documentId") Long documentId);

    /**
     * 批量插入纠错记录
     */
    int batchInsert(List<DocCorrection> corrections);
}
