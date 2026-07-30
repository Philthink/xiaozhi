-- =============================================
-- 小智办公助手 - 数据库初始化脚本
-- 版本: v1.0.0
-- 说明: 创建数据库和全部表结构
-- =============================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS xiaozhi
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE xiaozhi;

-- =============================================
-- 1. sys_user 用户表
-- =============================================
CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    username        VARCHAR(50)  NOT NULL COMMENT '用户名',
    password        VARCHAR(255) NOT NULL COMMENT '加密密码(BCrypt)',
    nickname        VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    avatar          VARCHAR(500) DEFAULT NULL COMMENT '头像URL',
    email           VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    phone           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    role            VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色: USER/ADMIN',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0禁用 1启用',
    last_login_time DATETIME     DEFAULT NULL COMMENT '最后登录时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0正常 1删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- =============================================
-- 2. sys_file 文件表
-- =============================================
CREATE TABLE IF NOT EXISTS sys_file (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id         BIGINT       NOT NULL COMMENT '上传用户ID',
    original_name   VARCHAR(255) NOT NULL COMMENT '原始文件名',
    stored_name     VARCHAR(255) NOT NULL COMMENT '存储文件名(UUID)',
    file_path       VARCHAR(500) NOT NULL COMMENT '存储路径',
    file_size       BIGINT       NOT NULL COMMENT '文件大小(字节)',
    file_type       VARCHAR(20)  NOT NULL COMMENT '文件类型: DOCX/XLSX/PDF/IMG',
    file_ext        VARCHAR(10)  NOT NULL COMMENT '扩展名: .docx',
    md5             VARCHAR(64)  DEFAULT NULL COMMENT '文件MD5(用于去重)',
    status          TINYINT      NOT NULL DEFAULT 0 COMMENT '状态: 0待处理 1处理中 2已完成',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_md5 (md5),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件表';

-- =============================================
-- 3. conversation 会话表
-- =============================================
CREATE TABLE IF NOT EXISTS conversation (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    user_id         BIGINT       NOT NULL COMMENT '用户ID',
    title           VARCHAR(200) DEFAULT '新会话' COMMENT '会话标题',
    type            VARCHAR(20)  NOT NULL DEFAULT 'CHAT' COMMENT '会话类型: CHAT/OTHER',
    context_key     VARCHAR(64)  DEFAULT NULL COMMENT 'Redis缓存键',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 0关闭 1活跃',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话表';

-- =============================================
-- 4. message 消息表
-- =============================================
CREATE TABLE IF NOT EXISTS message (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    conversation_id BIGINT       NOT NULL COMMENT '会话ID',
    user_id         BIGINT       NOT NULL COMMENT '用户ID',
    role            VARCHAR(20)  NOT NULL COMMENT '角色: user/assistant/system',
    content         TEXT         NOT NULL COMMENT '消息内容',
    content_type    VARCHAR(20)  DEFAULT 'TEXT' COMMENT '内容类型: TEXT/IMAGE/FILE',
    token_count     INT          DEFAULT 0 COMMENT 'Token数量',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_conversation_id (conversation_id),
    KEY idx_user_id (user_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';

-- =============================================
-- 5. doc_document 文档纠错任务表
-- =============================================
CREATE TABLE IF NOT EXISTS doc_document (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '文档ID',
    user_id           BIGINT       NOT NULL COMMENT '用户ID',
    file_id           BIGINT       NOT NULL COMMENT '文件表ID',
    title             VARCHAR(255) NOT NULL COMMENT '文档标题',
    total_paragraphs  INT          NOT NULL DEFAULT 0 COMMENT '总段落数',
    total_sentences   INT          NOT NULL DEFAULT 0 COMMENT '总句子数',
    total_corrections INT          NOT NULL DEFAULT 0 COMMENT '纠错总数',
    accepted_count    INT          NOT NULL DEFAULT 0 COMMENT '已接受修改数',
    ignored_count     INT          NOT NULL DEFAULT 0 COMMENT '已忽略数',
    task_status       TINYINT      NOT NULL DEFAULT 0 COMMENT '任务状态: 0待提交 1AI处理中 2AI已完成 3已完结',
    create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted           TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_file_id (file_id),
    KEY idx_task_status (task_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档纠错任务表';

-- =============================================
-- 6. doc_paragraph 段落表
-- =============================================
CREATE TABLE IF NOT EXISTS doc_paragraph (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '段落ID',
    document_id     BIGINT       NOT NULL COMMENT '文档ID',
    paragraph_index INT          NOT NULL COMMENT '段落序号(从0开始)',
    content         TEXT         NOT NULL COMMENT '段落文本',
    char_count      INT          NOT NULL DEFAULT 0 COMMENT '字符数',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_doc_para (document_id, paragraph_index),
    KEY idx_document_id (document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档段落表';

-- =============================================
-- 7. doc_sentence 句子表
-- =============================================
CREATE TABLE IF NOT EXISTS doc_sentence (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '句子ID',
    paragraph_id    BIGINT       NOT NULL COMMENT '段落ID',
    document_id     BIGINT       NOT NULL COMMENT '文档ID(冗余便于查询)',
    sentence_index  INT          NOT NULL COMMENT '句序号(从0开始)',
    content         TEXT         NOT NULL COMMENT '句子文本',
    start_offset    INT          NOT NULL COMMENT '在段落中的起始偏移',
    end_offset      INT          NOT NULL COMMENT '在段落中的结束偏移',
    char_count      INT          NOT NULL DEFAULT 0 COMMENT '字符数',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_para_sent (paragraph_id, sentence_index),
    KEY idx_paragraph_id (paragraph_id),
    KEY idx_document_id (document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档句子表';

-- =============================================
-- 8. doc_correction 纠错记录表
-- =============================================
CREATE TABLE IF NOT EXISTS doc_correction (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '纠错ID',
    document_id     BIGINT       NOT NULL COMMENT '文档ID',
    paragraph_id    BIGINT       NOT NULL COMMENT '段落ID',
    sentence_id     BIGINT       NOT NULL COMMENT '句子ID',
    paragraph_index INT          NOT NULL COMMENT '段落序号(冗余,便于前端定位)',
    sentence_index  INT          NOT NULL COMMENT '句子序号(冗余)',
    offset_start    INT          NOT NULL COMMENT '错误在句子内的字符起始偏移',
    offset_end      INT          NOT NULL COMMENT '错误在句子内的字符结束偏移',
    original_text   VARCHAR(200) NOT NULL COMMENT '错误原文',
    corrected_text  VARCHAR(200) NOT NULL COMMENT '建议修正词',
    error_type      VARCHAR(50)  DEFAULT 'SPELLING' COMMENT '错误类型: SPELLING/GRAMMAR/TYPO',
    confidence      DECIMAL(5,4) DEFAULT 0.0000 COMMENT 'LLM置信度(0-1)',
    validated       TINYINT      NOT NULL DEFAULT 0 COMMENT 'Java二次校验: 0待校验 1通过 2不通过',
    user_decision   TINYINT      NOT NULL DEFAULT 0 COMMENT '用户决定: 0未处理 1已接受 2已忽略',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_document_id (document_id),
    KEY idx_paragraph_id (paragraph_id),
    KEY idx_sentence_id (sentence_id),
    KEY idx_user_decision (user_decision)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='纠错记录表';

-- =============================================
-- 初始数据
-- =============================================
-- 创建默认管理员（密码: admin123, BCrypt加密）
INSERT INTO sys_user (username, password, nickname, role, status)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH', '管理员', 'ADMIN', 1);

-- 创建普通测试用户（密码: test123）
INSERT INTO sys_user (username, password, nickname, role, status)
VALUES ('test', '$2a$10$8K1p/a0dL1LXMIgoEDFrwOfMQkf.pM1szPvJTC.LAiREMOxI8pMaC', '测试用户', 'USER', 1);
