package com.xiaozhi.web.module.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.review.entity.ReviewResult;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ReviewResultMapper extends BaseMapper<ReviewResult> {

    @Select("SELECT * FROM review_result WHERE task_id = #{taskId} ORDER BY rule_id ASC")
    List<ReviewResult> selectByTaskId(@Param("taskId") Long taskId);

    int batchInsert(List<ReviewResult> results);
}
