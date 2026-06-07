package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.RecommendationFeedback;
import com.travel.entity.SysUser;
import com.travel.entity.UserProfileTag;
import com.travel.mapper.RecommendationFeedbackMapper;
import com.travel.mapper.UserProfileTagMapper;
import com.travel.service.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/recommend")
public class RecommendationController {

    @Autowired private RecommendationService recommendationService;
    @Autowired private UserProfileTagMapper profileTagMapper;
    @Autowired private RecommendationFeedbackMapper feedbackMapper;

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> getRecommendations(
            @RequestParam(defaultValue = "10") int limit) {
        SysUser me = CurrentUserHolder.require();
        List<Map<String, Object>> recs = recommendationService.getRecommendations(me.getId(), limit);
        return Result.success(recs);
    }

    @PostMapping("/dislike")
    public Result<Void> markDislike(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String targetType = String.valueOf(body.get("targetType"));
        Long targetId = Long.valueOf(String.valueOf(body.get("targetId")));
        recommendationService.markDislike(me.getId(), targetType, targetId);
        return Result.success();
    }

    @GetMapping("/profile")
    public Result<UserProfileTag> getProfile() {
        SysUser me = CurrentUserHolder.require();
        UserProfileTag tag = profileTagMapper.selectOne(
                new QueryWrapper<UserProfileTag>().eq("user_id", me.getId()));
        if (tag == null) {
            tag = recommendationService.computeUserProfile(me.getId());
        }
        return Result.success(tag);
    }

    @PostMapping("/refresh")
    public Result<List<Map<String, Object>>> refreshRecommendations(
            @RequestParam(defaultValue = "10") int limit) {
        SysUser me = CurrentUserHolder.require();
        recommendationService.invalidateCache(me.getId());
        recommendationService.computeUserProfile(me.getId());
        List<Map<String, Object>> recs = recommendationService.getRecommendations(me.getId(), limit);
        return Result.success(recs);
    }
}
