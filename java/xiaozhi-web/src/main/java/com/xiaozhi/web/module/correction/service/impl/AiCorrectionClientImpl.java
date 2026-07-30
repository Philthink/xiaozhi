package com.xiaozhi.web.module.correction.service.impl;

import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.config.AiClientConfig;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskDTO;
import com.xiaozhi.web.module.correction.dto.CorrectionTaskResultDTO;
import com.xiaozhi.web.module.correction.service.AiCorrectionClient;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * Python AI 服务客户端实现
 * 通过RestTemplate调用Python微服务的HTTP接口
 */
@Slf4j
@Primary
@Service
public class AiCorrectionClientImpl implements AiCorrectionClient {

    @Resource
    private AiClientConfig aiClientConfig;

    private final RestTemplate restTemplate;

    public AiCorrectionClientImpl() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(120000);
        this.restTemplate = new RestTemplate(factory);
    }

    @Override
    public CorrectionTaskResultDTO correctDocument(CorrectionTaskDTO task) {
        String url = aiClientConfig.getUrl() + "/ai/correct-document";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<CorrectionTaskDTO> request = new HttpEntity<>(task, headers);

        long startTime = System.currentTimeMillis();
        log.info("调用Python AI服务: url={}, paragraphs={}", url, task.getParagraphs().size());

        try {
            ResponseEntity<CorrectionTaskResultDTO> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    CorrectionTaskResultDTO.class
            );

            long elapsed = System.currentTimeMillis() - startTime;
            CorrectionTaskResultDTO result = response.getBody();

            if (result == null) {
                log.error("Python AI服务返回为空");
                throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
            }

            if (result.getCode() != 0) {
                log.error("Python AI服务返回错误: code={}, message={}",
                        result.getCode(), result.getMessage());
                throw new BusinessException(ErrorCode.AI_RESPONSE_PARSE_ERROR);
            }

            log.info("Python AI服务调用成功: {}处纠错, 耗时{}ms",
                    result.getData() != null ? result.getData().getCorrections().size() : 0,
                    elapsed);

            return result;

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用Python AI服务失败: {}", e.getMessage());
            throw new BusinessException(ErrorCode.AI_SERVICE_ERROR);
        }
    }
}
