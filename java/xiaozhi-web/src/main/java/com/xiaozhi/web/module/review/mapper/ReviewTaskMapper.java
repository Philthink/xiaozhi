package com.xiaozhi.web.module.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.review.entity.ReviewTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ReviewTaskMapper extends BaseMapper<ReviewTask> {

    @Update("UPDATE review_task SET task_status = #{status}, error_message = #{errorMsg} WHERE id = #{taskId}")
    int updateStatus(@Param("taskId") Long taskId, @Param("status") Integer status, @Param("errorMsg") String errorMsg);
}
