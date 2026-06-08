package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.Notification;
import com.travel.entity.SysUser;
import com.travel.mapper.NotificationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/user/notification")
public class NotificationController {

    @Autowired
    private NotificationMapper notificationMapper;

    @GetMapping("/list")
    public Result<Page<Notification>> list(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer isRead) {
        SysUser me = CurrentUserHolder.require();
        QueryWrapper<Notification> w = new QueryWrapper<>();
        w.eq("user_id", me.getId());
        if (type != null && !type.isEmpty()) w.eq("type", type);
        if (isRead != null) w.eq("is_read", isRead);
        w.orderByDesc("create_time");
        return Result.success(notificationMapper.selectPage(new Page<>(page, size), w));
    }

    @GetMapping("/unread-count")
    public Result<Map<String, Object>> unreadCount() {
        SysUser me = CurrentUserHolder.require();
        Long count = notificationMapper.selectCount(
                new QueryWrapper<Notification>().eq("user_id", me.getId()).eq("is_read", 0));
        return Result.success(Map.of("count", count));
    }

    @PostMapping("/read/{id}")
    public Result<Void> markRead(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        Notification n = notificationMapper.selectById(id);
        if (n != null && n.getUserId().equals(me.getId())) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
        return Result.success();
    }

    @PostMapping("/read-all")
    public Result<Void> markAllRead() {
        SysUser me = CurrentUserHolder.require();
        notificationMapper.update(null, new UpdateWrapper<Notification>()
                .eq("user_id", me.getId()).eq("is_read", 0).set("is_read", 1));
        return Result.success();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        Notification n = notificationMapper.selectById(id);
        if (n != null && n.getUserId().equals(me.getId())) {
            notificationMapper.deleteById(id);
        }
        return Result.success();
    }
}
