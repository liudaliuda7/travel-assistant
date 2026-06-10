package com.travel.controller;

import com.travel.common.BusinessException;
import com.travel.common.CurrentUserHolder;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.entity.FeedComment;
import com.travel.entity.SysUser;
import com.travel.service.SocialService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/social")
public class SocialController {

    @Autowired
    private SocialService socialService;

    @PostMapping("/follow/{userId}")
    public Result<Void> follow(@PathVariable Long userId) {
        SysUser me = CurrentUserHolder.require();
        if (me.getId().equals(userId)) throw new BusinessException(ErrorCode.VAL_001, "不能关注自己");
        boolean ok = socialService.follow(me.getId(), userId);
        if (!ok) throw new BusinessException(ErrorCode.VAL_001, "已关注该用户");
        return Result.success();
    }

    @PostMapping("/unfollow/{userId}")
    public Result<Void> unfollow(@PathVariable Long userId) {
        SysUser me = CurrentUserHolder.require();
        socialService.unfollow(me.getId(), userId);
        return Result.success();
    }

    @GetMapping("/is-following/{userId}")
    public Result<Boolean> isFollowing(@PathVariable Long userId) {
        SysUser me = CurrentUserHolder.require();
        return Result.success(socialService.isFollowing(me.getId(), userId));
    }

    @GetMapping("/following")
    public Result<List<Map<String, Object>>> myFollowing() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(socialService.getFollowingList(me.getId()));
    }

    @GetMapping("/followers")
    public Result<List<Map<String, Object>>> myFollowers() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(socialService.getFollowerList(me.getId()));
    }

    @GetMapping("/following-count")
    public Result<Map<String, Object>> followCounts() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(Map.of(
                "followingCount", socialService.getFollowingCount(me.getId()),
                "followerCount", socialService.getFollowerCount(me.getId())
        ));
    }

    @GetMapping("/feed")
    public Result<List<Map<String, Object>>> feed(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        SysUser me = CurrentUserHolder.require();
        return Result.success(socialService.getFeed(me.getId(), page, size));
    }

    @PostMapping("/feed/like")
    public Result<Void> likeFeed(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String feedType = String.valueOf(body.get("feedType"));
        Long feedId = Long.valueOf(String.valueOf(body.get("feedId")));
        socialService.likeFeed(me.getId(), feedType, feedId);
        return Result.success();
    }

    @PostMapping("/feed/unlike")
    public Result<Void> unlikeFeed(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String feedType = String.valueOf(body.get("feedType"));
        Long feedId = Long.valueOf(String.valueOf(body.get("feedId")));
        socialService.unlikeFeed(me.getId(), feedType, feedId);
        return Result.success();
    }

    @GetMapping("/feed/comments")
    public Result<List<FeedComment>> feedComments(@RequestParam String feedType, @RequestParam Long feedId) {
        return Result.success(socialService.getFeedComments(feedType, feedId));
    }

    @PostMapping("/feed/comment")
    public Result<FeedComment> postFeedComment(@RequestBody Map<String, String> body) {
        SysUser me = CurrentUserHolder.require();
        String feedType = body.get("feedType");
        Long feedId = Long.valueOf(body.get("feedId"));
        String content = body.get("content");
        if (content == null || content.trim().isEmpty()) throw new BusinessException(ErrorCode.VAL_002, "评论内容不能为空");
        return Result.success(socialService.postFeedComment(me.getId(), feedType, feedId, content.trim()));
    }

    @GetMapping("/profile/{userId}")
    public Result<Map<String, Object>> userProfile(@PathVariable Long userId) {
        SysUser me = CurrentUserHolder.get();
        Long currentUserId = me != null ? me.getId() : null;
        Map<String, Object> profile = socialService.getUserProfile(userId, currentUserId);
        if (profile == null) throw new BusinessException(ErrorCode.RES_001, "用户不存在");
        return Result.success(profile);
    }
}
