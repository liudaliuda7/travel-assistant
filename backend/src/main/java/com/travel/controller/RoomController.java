package com.travel.controller;

import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.PlanningRoom;
import com.travel.entity.PlanningRoomMember;
import com.travel.entity.SysUser;
import com.travel.mapper.PlanningRoomMapper;
import com.travel.mapper.PlanningRoomMemberMapper;
import com.travel.mapper.SysUserMapper;
import com.travel.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/user/room")
public class RoomController {

    private static final String CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    @Autowired
    private PlanningRoomMapper roomMapper;
    @Autowired
    private PlanningRoomMemberMapper memberMapper;
    @Autowired
    private SysUserMapper userMapper;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    @Autowired
    private RoomMessageController roomMessageController;
    @Autowired
    private NotificationService notificationService;

    @PostMapping("/create")
    public Result<?> create(@RequestBody Map<String, String> body) {
        SysUser user = CurrentUserHolder.get();
        String roomName = body.get("roomName");
        if (roomName == null || roomName.trim().isEmpty()) {
            return Result.error("房间名称不能为空");
        }
        roomName = roomName.trim();
        if (roomName.length() < 1 || roomName.length() > 30) {
            return Result.error("房间名称长度需在1-30个字符之间");
        }

        String code = generateUniqueCode();

        PlanningRoom room = new PlanningRoom();
        room.setRoomCode(code);
        room.setRoomName(roomName.trim());
        room.setOwnerId(user.getId());
        room.setMaxMembers(10);
        room.setStatus("ACTIVE");
        room.setCreateTime(LocalDateTime.now());
        room.setDeleted(0);
        roomMapper.insert(room);

        PlanningRoomMember member = new PlanningRoomMember();
        member.setRoomId(room.getId());
        member.setUserId(user.getId());
        member.setRole("OWNER");
        member.setJoinTime(LocalDateTime.now());
        memberMapper.insert(member);

        Map<String, Object> result = new HashMap<>();
        result.put("roomCode", code);
        result.put("roomId", room.getId());
        return Result.success(result);
    }

    @PostMapping("/join")
    public Result<?> join(@RequestBody Map<String, String> body) {
        SysUser user = CurrentUserHolder.get();
        String code = body.get("roomCode");
        if (code == null || code.trim().isEmpty()) {
            return Result.error("房间码不能为空");
        }

        PlanningRoom room = roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code.trim().toUpperCase()));
        if (room == null) {
            return Result.error("房间不存在");
        }
        if (!"ACTIVE".equals(room.getStatus())) {
            return Result.error("房间已关闭");
        }

        Long count = memberMapper.selectCount(
                new LambdaQueryWrapper<PlanningRoomMember>()
                        .eq(PlanningRoomMember::getRoomId, room.getId())
                        .eq(PlanningRoomMember::getUserId, user.getId()));
        if (count > 0) {
            return Result.error("您已在该房间中");
        }

        Long memberCount = memberMapper.selectCount(
                new LambdaQueryWrapper<PlanningRoomMember>().eq(PlanningRoomMember::getRoomId, room.getId()));
        if (memberCount >= room.getMaxMembers()) {
            return Result.error("房间人数已满");
        }

        PlanningRoomMember member = new PlanningRoomMember();
        member.setRoomId(room.getId());
        member.setUserId(user.getId());
        member.setRole("MEMBER");
        member.setJoinTime(LocalDateTime.now());
        memberMapper.insert(member);

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "JOIN");
        msg.put("senderId", user.getId());
        msg.put("senderName", user.getNickname());
        msg.put("content", user.getNickname() + " 加入了房间");
        msg.put("timestamp", LocalDateTime.now().toString());
        broadcastAndStore(code.trim().toUpperCase(), msg);

        notificationService.send(user.getId(), "ROOM_INVITE", "房间邀请",
                "您已成功加入规划房间「" + room.getRoomName() + "」，快来一起规划行程吧！",
                room.getId(), "PLANNING_ROOM");

        return Result.success(room);
    }

    @GetMapping("/list")
    public Result<?> list() {
        SysUser user = CurrentUserHolder.get();
        List<PlanningRoomMember> memberships = memberMapper.selectList(
                new LambdaQueryWrapper<PlanningRoomMember>().eq(PlanningRoomMember::getUserId, user.getId()));

        if (memberships.isEmpty()) {
            return Result.success(List.of());
        }

        List<Long> roomIds = memberships.stream().map(PlanningRoomMember::getRoomId).collect(Collectors.toList());
        List<PlanningRoom> rooms = roomMapper.selectList(
                new LambdaQueryWrapper<PlanningRoom>().in(PlanningRoom::getId, roomIds).eq(PlanningRoom::getStatus, "ACTIVE"));

        for (PlanningRoom room : rooms) {
            SysUser owner = userMapper.selectById(room.getOwnerId());
            if (owner != null) room.setOwnerName(owner.getNickname());
            Long mc = memberMapper.selectCount(
                    new LambdaQueryWrapper<PlanningRoomMember>().eq(PlanningRoomMember::getRoomId, room.getId()));
            room.setMemberCount(mc.intValue());
        }

        return Result.success(rooms);
    }

    @GetMapping("/{code}/info")
    public Result<?> info(@PathVariable String code) {
        PlanningRoom room = roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
        if (room == null) {
            return Result.error("房间不存在");
        }

        SysUser owner = userMapper.selectById(room.getOwnerId());
        if (owner != null) room.setOwnerName(owner.getNickname());

        List<PlanningRoomMember> members = memberMapper.selectList(
                new LambdaQueryWrapper<PlanningRoomMember>().eq(PlanningRoomMember::getRoomId, room.getId()));
        for (PlanningRoomMember m : members) {
            SysUser u = userMapper.selectById(m.getUserId());
            if (u != null) {
                m.setNickname(u.getNickname());
                m.setAvatar(u.getAvatar());
            }
        }
        room.setMemberCount(members.size());

        Map<String, Object> result = new HashMap<>();
        result.put("room", room);
        result.put("members", members);
        return Result.success(result);
    }

    @PostMapping("/{code}/leave")
    public Result<?> leave(@PathVariable String code) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
        if (room == null) return Result.error("房间不存在");
        if (room.getOwnerId().equals(user.getId())) {
            return Result.error("房主不能离开房间，请先关闭房间");
        }

        memberMapper.delete(new LambdaQueryWrapper<PlanningRoomMember>()
                .eq(PlanningRoomMember::getRoomId, room.getId())
                .eq(PlanningRoomMember::getUserId, user.getId()));

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "LEAVE");
        msg.put("senderId", user.getId());
        msg.put("senderName", user.getNickname());
        msg.put("content", user.getNickname() + " 离开了房间");
        msg.put("timestamp", LocalDateTime.now().toString());
        broadcastAndStore(code, msg);

        return Result.success();
    }

    @PostMapping("/{code}/close")
    public Result<?> close(@PathVariable String code) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可以关闭房间");
        }

        room.setStatus("CLOSED");
        roomMapper.updateById(room);

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "ROOM_CLOSED");
        msg.put("content", "房间已被房主关闭");
        msg.put("timestamp", LocalDateTime.now().toString());
        broadcastAndStore(code, msg);

        return Result.success();
    }

    @PostMapping("/{code}/kick/{userId}")
    public Result<?> kick(@PathVariable String code, @PathVariable Long userId) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
        if (room == null) return Result.error("房间不存在");
        if (!room.getOwnerId().equals(user.getId())) {
            return Result.error("只有房主可以移除成员");
        }
        if (room.getOwnerId().equals(userId)) {
            return Result.error("不能移除房主");
        }

        memberMapper.delete(new LambdaQueryWrapper<PlanningRoomMember>()
                .eq(PlanningRoomMember::getRoomId, room.getId())
                .eq(PlanningRoomMember::getUserId, userId));

        SysUser kicked = userMapper.selectById(userId);
        String kickedName = kicked != null ? kicked.getNickname() : "用户";

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "KICK");
        msg.put("targetUserId", userId);
        msg.put("content", kickedName + " 被移出房间");
        msg.put("timestamp", LocalDateTime.now().toString());
        broadcastAndStore(code, msg);

        return Result.success();
    }

    private void broadcastAndStore(String code, Map<String, Object> msg) {
        roomMessageController.storeMessage(code, msg);
        messagingTemplate.convertAndSend("/topic/room/" + code + "/messages", msg);
    }

    private String generateUniqueCode() {
        for (int i = 0; i < 10; i++) {
            String code = RandomUtil.randomString(CODE_CHARS, 6);
            Long count = roomMapper.selectCount(
                    new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
            if (count == 0) return code;
        }
        return RandomUtil.randomString(CODE_CHARS, 6);
    }
}
