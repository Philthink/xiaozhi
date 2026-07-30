package com.xiaozhi.web.module.review.controller;

import com.xiaozhi.common.result.Result;
import com.xiaozhi.web.common.CurrentUserHolder;
import com.xiaozhi.web.module.review.dto.ReviewRuleDTO;
import com.xiaozhi.web.module.review.service.ReviewRuleService;
import com.xiaozhi.web.module.review.vo.ReviewRuleVO;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 审核规则配置 Controller（管理员）
 */
@RestController
@RequestMapping("/api/review/rule")
public class ReviewRuleController {

    @Resource
    private ReviewRuleService reviewRuleService;

    @GetMapping("/list")
    public Result<List<ReviewRuleVO>> listRules(
            @RequestParam(value = "enabledOnly", required = false) Boolean enabledOnly) {
        return Result.success(reviewRuleService.listRules(enabledOnly));
    }

    @PostMapping("/create")
    public Result<ReviewRuleVO> createRule(@Valid @RequestBody ReviewRuleDTO dto) {
        Long userId = CurrentUserHolder.getUserId();
        return Result.success(reviewRuleService.createRule(dto, userId));
    }

    @PutMapping("/{id}")
    public Result<ReviewRuleVO> updateRule(@PathVariable(value = "id") Long id, @Valid @RequestBody ReviewRuleDTO dto) {
        return Result.success(reviewRuleService.updateRule(id, dto));
    }

    @DeleteMapping("/{id}")
    public Result<Void> deleteRule(@PathVariable Long id) {
        reviewRuleService.deleteRule(id);
        return Result.success();
    }
}
