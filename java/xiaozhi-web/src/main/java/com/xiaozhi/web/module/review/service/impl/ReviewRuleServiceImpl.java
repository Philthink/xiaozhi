package com.xiaozhi.web.module.review.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xiaozhi.common.exception.BusinessException;
import com.xiaozhi.common.exception.ErrorCode;
import com.xiaozhi.web.module.review.dto.ReviewRuleDTO;
import com.xiaozhi.web.module.review.entity.ReviewRule;
import com.xiaozhi.web.module.review.mapper.ReviewRuleMapper;
import com.xiaozhi.web.module.review.service.ReviewRuleService;
import com.xiaozhi.web.module.review.vo.ReviewRuleVO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReviewRuleServiceImpl implements ReviewRuleService {

    @Resource
    private ReviewRuleMapper reviewRuleMapper;

    @Override
    public List<ReviewRuleVO> listRules(Boolean enabledOnly) {
        var wrapper = Wrappers.lambdaQuery(ReviewRule.class)
                .orderByAsc(ReviewRule::getSortOrder)
                .orderByDesc(ReviewRule::getCreateTime);
        if (Boolean.TRUE.equals(enabledOnly)) {
            wrapper.eq(ReviewRule::getEnabled, 1);
        }
        return reviewRuleMapper.selectList(wrapper).stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public ReviewRuleVO createRule(ReviewRuleDTO dto, Long userId) {
        ReviewRule rule = new ReviewRule();
        rule.setRuleName(dto.getRuleName());
        rule.setRuleType(dto.getRuleType());
        rule.setEnabled(dto.getEnabled());
        rule.setConfigJson(dto.getConfigJson());
        rule.setSortOrder(dto.getSortOrder());
        rule.setCreateBy(userId);
        reviewRuleMapper.insert(rule);
        log.info("创建审核规则: id={}, name={}, type={}", rule.getId(), rule.getRuleName(), rule.getRuleType());
        return toVO(rule);
    }

    @Override
    public ReviewRuleVO updateRule(Long id, ReviewRuleDTO dto) {
        ReviewRule rule = reviewRuleMapper.selectById(id);
        if (rule == null) throw new BusinessException(ErrorCode.NOT_FOUND);
        rule.setRuleName(dto.getRuleName());
        rule.setRuleType(dto.getRuleType());
        rule.setEnabled(dto.getEnabled());
        rule.setConfigJson(dto.getConfigJson());
        rule.setSortOrder(dto.getSortOrder());
        reviewRuleMapper.updateById(rule);
        return toVO(rule);
    }

    @Override
    public void deleteRule(Long id) {
        reviewRuleMapper.deleteById(id);
    }

    @Override
    public List<ReviewRule> getEnabledRules() {
        return reviewRuleMapper.selectList(
                Wrappers.lambdaQuery(ReviewRule.class)
                        .eq(ReviewRule::getEnabled, 1)
                        .orderByAsc(ReviewRule::getSortOrder));
    }

    private ReviewRuleVO toVO(ReviewRule r) {
        ReviewRuleVO vo = new ReviewRuleVO();
        vo.setId(r.getId());
        vo.setRuleName(r.getRuleName());
        vo.setRuleType(r.getRuleType());
        vo.setEnabled(r.getEnabled());
        vo.setConfigJson(r.getConfigJson());
        vo.setSortOrder(r.getSortOrder());
        vo.setCreateTime(r.getCreateTime() != null ? r.getCreateTime().toString() : "");
        return vo;
    }
}
