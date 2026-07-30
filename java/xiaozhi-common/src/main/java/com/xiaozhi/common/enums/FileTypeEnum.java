package com.xiaozhi.common.enums;

import lombok.Getter;

/**
 * 文件类型枚举
 */
@Getter
public enum FileTypeEnum {

    DOCX("DOCX", "Word文档", ".docx"),
    XLSX("XLSX", "Excel表格", ".xlsx"),
    PDF("PDF", "PDF文档", ".pdf"),
    IMG("IMG", "图片", ".jpg,.png,.jpeg"),
    UNKNOWN("UNKNOWN", "未知", ""),
    ;

    private final String code;
    private final String desc;
    private final String extensions;

    FileTypeEnum(String code, String desc, String extensions) {
        this.code = code;
        this.desc = desc;
        this.extensions = extensions;
    }

    public static FileTypeEnum fromExtension(String ext) {
        if (ext == null) return UNKNOWN;
        String lower = ext.toLowerCase();
        for (FileTypeEnum e : values()) {
            if (e.extensions.contains(lower)) return e;
        }
        return UNKNOWN;
    }
}
