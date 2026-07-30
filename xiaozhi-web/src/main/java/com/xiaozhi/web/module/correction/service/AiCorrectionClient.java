package com.xiaozhi.web.module.correction.service;

import com.xiaozhi.web.module.correction.dto.CorrectionTaskDTO;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskResultDTO;

/**
 * Python AI 服务客户端接口
 * 通过HTTP调用Python微服务的纠错接口
 */
public interface AiCorrectionClient {

    /**
     * 提交文档纠错任务
     * 将完整的文档段落列表发送给Python AI服务
     *
     * @param task 文档全量段落
     * @return AI返回的纠错结果
     */
    CorrectionTaskResultDTO correctDocument(CorrectionTaskDTO task);
}
