package com.xiaozhi.web.module.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xiaozhi.web.module.review.entity.ReviewTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ReviewTaskMapper extends BaseMapper<ReviewTask> {

    /** 更新任务状态和错误信息 */
    @Update("UPDATE review_task SET task_status = #{status}, error_message = #{errorMsg} WHERE id = #{taskId}")
    int updateStatus(@Param("taskId") Long taskId, @Param("status") Integer status, @Param("errorMsg") String errorMsg);

    /** 查询排队中的任务（status=0），按创建时间排序 */
    @Select("SELECT * FROM review_task WHERE task_status = 0 AND deleted = 0 ORDER BY create_time ASC LIMIT #{limit}")
    List<ReviewTask> selectPendingTasks(@Param("limit") int limit);

    /** 统计排队中的任务数量 */
    @Select("SELECT COUNT(*) FROM review_task WHERE task_status = 0 AND deleted = 0")
    int countPendingTasks();

    /** 统计处理中的任务数量（已提交但未回调） */
    @Select("SELECT COUNT(*) FROM review_task WHERE task_status IN (1,2) AND deleted = 0")
    int countProcessingTasks();
}
