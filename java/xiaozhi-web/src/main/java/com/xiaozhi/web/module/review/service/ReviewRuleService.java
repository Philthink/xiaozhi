package com.xiaozhi.web.module.review.service;

import com.xiaozhi.web.module.review.dto.ReviewRuleDTO;
import com.xiaozhi.web.module.review.entity.ReviewRule;
import com.xiaozhi.web.module.review.vo.ReviewRuleVO;

import java.util.List;

/**
 * 审核规则管理服务
 */
public interface ReviewRuleService {

    List<ReviewRuleVO> listRules(Boolean enabledOnly);

    ReviewRuleVO createRule(ReviewRuleDTO dto, Long userId);

    ReviewRuleVO updateRule(Long id, ReviewRuleDTO dto);

    void deleteRule(Long id);

    List<ReviewRule> getEnabledRules();
}
