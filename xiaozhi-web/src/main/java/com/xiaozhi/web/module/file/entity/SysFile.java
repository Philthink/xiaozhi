package com.xiaozhi.web.module.file.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 文件实体
 * 存储上传文件的元信息
 */
@Data
@TableName("sys_file")
public class SysFile {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 上传用户ID */
    private Long userId;

    /** 原始文件名 */
    private String originalName;

    /** 存储文件名(UUID重命名) */
    private String storedName;

    /** 文件存储路径 */
    private String filePath;

    /** 文件大小(字节) */
    private Long fileSize;

    /** 文件类型: DOCX/XLSX/PDF/IMG */
    private String fileType;

    /** 扩展名: .docx */
    private String fileExt;

    /** 文件MD5(用于去重) */
    private String md5;

    /** 状态: 0待处理 1处理中 2已完成 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
