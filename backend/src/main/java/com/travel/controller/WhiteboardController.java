package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.PlanningRoom;
import com.travel.entity.PlanningRoomMember;
import com.travel.entity.SysUser;
import com.travel.entity.WhiteboardItem;
import com.travel.mapper.PlanningRoomMapper;
import com.travel.mapper.PlanningRoomMemberMapper;
import com.travel.mapper.WhiteboardItemMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user/room/{code}/whiteboard")
public class WhiteboardController {

    @Autowired
    private WhiteboardItemMapper whiteboardItemMapper;
    @Autowired
    private PlanningRoomMapper roomMapper;
    @Autowired
    private PlanningRoomMemberMapper memberMapper;
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping
    public Result<?> getWhiteboard(@PathVariable String code) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = getRoomByCode(code);
        if (room == null) return Result.error("房间不存在");
        if (!isMember(room.getId(), user.getId())) return Result.error("您不是该房间成员");

        List<WhiteboardItem> items = whiteboardItemMapper.selectList(
                new LambdaQueryWrapper<WhiteboardItem>()
                        .eq(WhiteboardItem::getRoomId, room.getId())
                        .orderByAsc(WhiteboardItem::getDayIndex)
                        .orderByAsc(WhiteboardItem::getSortOrder));
        return Result.success(items);
    }

    @PostMapping("/add")
    public Result<?> addItem(@PathVariable String code, @RequestBody Map<String, Object> body) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = getRoomByCode(code);
        if (room == null) return Result.error("房间不存在");
        if (!isMember(room.getId(), user.getId())) return Result.error("您不是该房间成员");

        WhiteboardItem item = new WhiteboardItem();
        item.setRoomId(room.getId());
        item.setDayIndex((Integer) body.get("dayIndex"));
        item.setTimeSlot((String) body.get("timeSlot"));
        item.setItemType((String) body.get("itemType"));
        item.setItemId(Long.valueOf(body.get("itemId").toString()));
        item.setItemName((String) body.get("itemName"));
        item.setItemCover((String) body.get("itemCover"));
        item.setSortOrder(body.get("sortOrder") != null ? (Integer) body.get("sortOrder") : 0);
        item.setVersion(1);
        item.setAddedBy(user.getId());
        item.setCreateTime(LocalDateTime.now());
        item.setUpdateTime(LocalDateTime.now());
        whiteboardItemMapper.insert(item);

        broadcast(code, "ADD", item, user);
        return Result.success(item);
    }

    @PostMapping("/remove/{id}")
    public Result<?> removeItem(@PathVariable String code, @PathVariable Long id) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = getRoomByCode(code);
        if (room == null) return Result.error("房间不存在");
        if (!isMember(room.getId(), user.getId())) return Result.error("您不是该房间成员");

        WhiteboardItem item = whiteboardItemMapper.selectById(id);
        if (item == null || !item.getRoomId().equals(room.getId())) {
            return Result.error("项目不存在");
        }

        whiteboardItemMapper.deleteById(id);
        broadcast(code, "REMOVE", item, user);
        return Result.success();
    }

    @PostMapping("/move/{id}")
    public Result<?> moveItem(@PathVariable String code, @PathVariable Long id, @RequestBody Map<String, Object> body) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = getRoomByCode(code);
        if (room == null) return Result.error("房间不存在");
        if (!isMember(room.getId(), user.getId())) return Result.error("您不是该房间成员");

        WhiteboardItem item = whiteboardItemMapper.selectById(id);
        if (item == null || !item.getRoomId().equals(room.getId())) {
            return Result.error("项目不存在");
        }

        Integer clientVersion = body.get("version") != null ? (Integer) body.get("version") : null;
        if (clientVersion != null && !clientVersion.equals(item.getVersion())) {
            Map<String, Object> conflict = new HashMap<>();
            conflict.put("conflict", true);
            conflict.put("currentItem", item);
            return Result.error(409, "操作冲突，其他成员已修改该项目");
        }

        item.setDayIndex((Integer) body.get("dayIndex"));
        item.setTimeSlot((String) body.get("timeSlot"));
        if (body.get("sortOrder") != null) {
            item.setSortOrder((Integer) body.get("sortOrder"));
        }
        item.setUpdateTime(LocalDateTime.now());

        int rows = whiteboardItemMapper.updateById(item);
        if (rows == 0) {
            return Result.error(409, "操作冲突，请刷新白板");
        }

        broadcast(code, "MOVE", item, user);
        return Result.success(item);
    }

    @PostMapping("/import")
    public Result<?> importItems(@PathVariable String code, @RequestBody Map<String, Object> body) {
        SysUser user = CurrentUserHolder.get();
        PlanningRoom room = getRoomByCode(code);
        if (room == null) return Result.error("房间不存在");
        if (!isMember(room.getId(), user.getId())) return Result.error("您不是该房间成员");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> itemsData = (List<Map<String, Object>>) body.get("items");
        if (itemsData == null || itemsData.isEmpty()) {
            return Result.error("导入数据不能为空");
        }

        List<WhiteboardItem> created = new ArrayList<>();
        for (Map<String, Object> data : itemsData) {
            WhiteboardItem item = new WhiteboardItem();
            item.setRoomId(room.getId());
            item.setDayIndex((Integer) data.get("dayIndex"));
            item.setTimeSlot((String) data.get("timeSlot"));
            item.setItemType((String) data.get("itemType"));
            item.setItemId(Long.valueOf(data.get("itemId").toString()));
            item.setItemName((String) data.get("itemName"));
            item.setItemCover((String) data.get("itemCover"));
            item.setSortOrder(data.get("sortOrder") != null ? (Integer) data.get("sortOrder") : 0);
            item.setVersion(1);
            item.setAddedBy(user.getId());
            item.setCreateTime(LocalDateTime.now());
            item.setUpdateTime(LocalDateTime.now());
            whiteboardItemMapper.insert(item);
            created.add(item);
        }

        Map<String, Object> msg = new HashMap<>();
        msg.put("action", "IMPORT");
        msg.put("items", created);
        msg.put("days", body.get("days"));
        msg.put("operatorId", user.getId());
        msg.put("operatorName", user.getNickname());
        msg.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/room/" + code + "/whiteboard", msg);

        return Result.success(created);
    }

    private PlanningRoom getRoomByCode(String code) {
        return roomMapper.selectOne(
                new LambdaQueryWrapper<PlanningRoom>().eq(PlanningRoom::getRoomCode, code));
    }

    private boolean isMember(Long roomId, Long userId) {
        Long count = memberMapper.selectCount(
                new LambdaQueryWrapper<PlanningRoomMember>()
                        .eq(PlanningRoomMember::getRoomId, roomId)
                        .eq(PlanningRoomMember::getUserId, userId));
        return count > 0;
    }

    private void broadcast(String code, String action, WhiteboardItem item, SysUser user) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("action", action);
        msg.put("item", item);
        msg.put("operatorId", user.getId());
        msg.put("operatorName", user.getNickname());
        msg.put("timestamp", LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/room/" + code + "/whiteboard", msg);
    }
}
