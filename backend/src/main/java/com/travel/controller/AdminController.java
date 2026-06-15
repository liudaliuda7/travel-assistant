package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.BusinessException;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.*;
import com.travel.service.NotificationService;
import com.travel.service.CouponService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired private SysUserMapper userMapper;
    @Autowired private ScenicTypeMapper scenicTypeMapper;
    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private FoodTypeMapper foodTypeMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private NewsMapper newsMapper;
    @Autowired private TravelShareMapper travelShareMapper;
    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;
    @Autowired private RoutePlanMapper routePlanMapper;
    @Autowired private TravelNoteMapper travelNoteMapper;
    @Autowired private ScenicCommentMapper scenicCommentMapper;
    @Autowired private PlanningRoomMapper planningRoomMapper;
    @Autowired private PlanningRoomMemberMapper planningRoomMemberMapper;
    @Autowired private WhiteboardItemMapper whiteboardItemMapper;
    @Autowired private SimpMessagingTemplate messagingTemplate;
    @Autowired private NotificationMapper notificationMapper;
    @Autowired private NotificationService notificationService;
    @Autowired private CouponMapper couponMapper;
    @Autowired private UserCouponMapper userCouponMapper;
    @Autowired private PointsRecordMapper pointsRecordMapper;
    @Autowired private CouponService couponService;
    @Autowired private com.travel.service.SocialService socialService;
    @Autowired private PaymentRecordMapper paymentRecordMapper;
    @Autowired private RefundRecordMapper refundRecordMapper;
    @Autowired private com.travel.service.PaymentService paymentService;
    @Autowired private com.travel.service.SearchIndexService searchIndexService;
    @Autowired private com.travel.mapper.ReminderTemplateMapper reminderTemplateMapper;
    @Autowired private com.travel.mapper.TripReminderMapper tripReminderMapper;

    // ---- Dashboard ----
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        Map<String, Object> m = new HashMap<>();
        m.put("userCount", userMapper.selectCount(null));
        m.put("scenicCount", scenicSpotMapper.selectCount(null));
        m.put("hotelCount", hotelMapper.selectCount(null));
        m.put("routeCount", travelRouteMapper.selectCount(null));
        m.put("foodCount", localFoodMapper.selectCount(null));
        m.put("ticketOrderCount", ticketOrderMapper.selectCount(null));
        m.put("hotelOrderCount", hotelOrderMapper.selectCount(null));
        m.put("shareCount", travelShareMapper.selectCount(null));
        m.put("planCount", routePlanMapper.selectCount(null));
        m.put("noteCount", travelNoteMapper.selectCount(null));
        return Result.success(m);
    }

    // ---- Users ----
    @GetMapping("/user/list")
    public Result<Page<SysUser>> userList(@RequestParam(defaultValue = "1") long page,
                                          @RequestParam(defaultValue = "10") long size,
                                          @RequestParam(required = false) String keyword) {
        QueryWrapper<SysUser> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.like("username", keyword).or().like("nickname", keyword);
        }
        w.orderByDesc("create_time");
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, size), w);
        for (SysUser u : p.getRecords()) u.setPassword(null);
        return Result.success(p);
    }

    @PostMapping("/user/save")
    public Result<SysUser> userSave(@RequestBody SysUser body) {
        if (body.getId() == null) {
            if (body.getPassword() == null || body.getPassword().isEmpty()) body.setPassword("123456");
            if (body.getRole() == null) body.setRole("USER");
            if (body.getStatus() == null) body.setStatus(1);
            Long count = userMapper.selectCount(new QueryWrapper<SysUser>().eq("username", body.getUsername()));
            if (count > 0) throw new BusinessException(ErrorCode.AUTH_007, "用户名已存在");
            userMapper.insert(body);
        } else {
            SysUser db = userMapper.selectById(body.getId());
            if (db == null) throw new BusinessException(ErrorCode.RES_001, "用户不存在");
            db.setNickname(body.getNickname());
            db.setPhone(body.getPhone());
            db.setEmail(body.getEmail());
            if (body.getRole() != null) db.setRole(body.getRole());
            if (body.getStatus() != null) db.setStatus(body.getStatus());
            if (body.getPassword() != null && !body.getPassword().isEmpty()) db.setPassword(body.getPassword());
            userMapper.updateById(db);
            body = db;
        }
        body.setPassword(null);
        return Result.success(body);
    }

    @DeleteMapping("/user/{id}")
    public Result<Void> userDelete(@PathVariable Long id) {
        userMapper.deleteById(id);
        return Result.success();
    }

    // ---- Scenic types ----
    @GetMapping("/scenic-type/list")
    public Result<List<ScenicType>> scenicTypeList(@RequestParam(required = false) String keyword) {
        QueryWrapper<ScenicType> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        w.orderByAsc("sort_order");
        return Result.success(scenicTypeMapper.selectList(w));
    }

    @PostMapping("/scenic-type/save")
    public Result<ScenicType> scenicTypeSave(@RequestBody ScenicType body) {
        if (body.getId() == null) scenicTypeMapper.insert(body);
        else scenicTypeMapper.updateById(body);
        return Result.success(body);
    }

    @DeleteMapping("/scenic-type/{id}")
    public Result<Void> scenicTypeDelete(@PathVariable Long id) {
        scenicTypeMapper.deleteById(id);
        return Result.success();
    }

    // ---- Scenic ----
    @GetMapping("/scenic/list")
    public Result<Page<ScenicSpot>> scenicList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long typeId) {
        QueryWrapper<ScenicSpot> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (typeId != null) w.eq("type_id", typeId);
        w.orderByDesc("create_time");
        Page<ScenicSpot> p = scenicSpotMapper.selectPage(new Page<>(page, size), w);
        // attach type names
        if (!p.getRecords().isEmpty()) {
            List<ScenicType> types = scenicTypeMapper.selectList(null);
            Map<Long, String> m = new HashMap<>();
            for (ScenicType t : types) m.put(t.getId(), t.getName());
            for (ScenicSpot s : p.getRecords()) s.setTypeName(m.get(s.getTypeId()));
        }
        return Result.success(p);
    }

    @PostMapping("/scenic/save")
    public Result<ScenicSpot> scenicSave(@RequestBody ScenicSpot body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getId() == null) scenicSpotMapper.insert(body);
        else scenicSpotMapper.updateById(body);
        searchIndexService.indexScenic(body);
        return Result.success(body);
    }

    @DeleteMapping("/scenic/{id}")
    public Result<Void> scenicDelete(@PathVariable Long id) {
        scenicSpotMapper.deleteById(id);
        searchIndexService.removeDocument("SCENIC", id);
        return Result.success();
    }

    // ---- Hotel ----
    @GetMapping("/hotel/list")
    public Result<Page<Hotel>> hotelList(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword) {
        QueryWrapper<Hotel> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        w.orderByDesc("create_time");
        return Result.success(hotelMapper.selectPage(new Page<>(page, size), w));
    }

    @PostMapping("/hotel/save")
    public Result<Hotel> hotelSave(@RequestBody Hotel body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getId() == null) hotelMapper.insert(body);
        else hotelMapper.updateById(body);
        searchIndexService.indexHotel(body);
        return Result.success(body);
    }

    @DeleteMapping("/hotel/{id}")
    public Result<Void> hotelDelete(@PathVariable Long id) {
        hotelMapper.deleteById(id);
        searchIndexService.removeDocument("HOTEL", id);
        return Result.success();
    }

    // ---- Travel route ----
    @GetMapping("/route/list")
    public Result<Page<TravelRoute>> routeList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword) {
        QueryWrapper<TravelRoute> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        w.orderByDesc("create_time");
        return Result.success(travelRouteMapper.selectPage(new Page<>(page, size), w));
    }

    @PostMapping("/route/save")
    public Result<TravelRoute> routeSave(@RequestBody TravelRoute body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getId() == null) travelRouteMapper.insert(body);
        else travelRouteMapper.updateById(body);
        return Result.success(body);
    }

    @DeleteMapping("/route/{id}")
    public Result<Void> routeDelete(@PathVariable Long id) {
        travelRouteMapper.deleteById(id);
        return Result.success();
    }

    // ---- Food types ----
    @GetMapping("/food-type/list")
    public Result<List<FoodType>> foodTypeList(@RequestParam(required = false) String keyword) {
        QueryWrapper<FoodType> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        return Result.success(foodTypeMapper.selectList(w));
    }

    @PostMapping("/food-type/save")
    public Result<FoodType> foodTypeSave(@RequestBody FoodType body) {
        if (body.getId() == null) foodTypeMapper.insert(body);
        else foodTypeMapper.updateById(body);
        return Result.success(body);
    }

    @DeleteMapping("/food-type/{id}")
    public Result<Void> foodTypeDelete(@PathVariable Long id) {
        foodTypeMapper.deleteById(id);
        return Result.success();
    }

    // ---- Local food ----
    @GetMapping("/food/list")
    public Result<Page<LocalFood>> foodList(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword) {
        QueryWrapper<LocalFood> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        w.orderByDesc("create_time");
        Page<LocalFood> p = localFoodMapper.selectPage(new Page<>(page, size), w);
        if (!p.getRecords().isEmpty()) {
            List<FoodType> types = foodTypeMapper.selectList(null);
            Map<Long, String> m = new HashMap<>();
            for (FoodType t : types) m.put(t.getId(), t.getName());
            for (LocalFood f : p.getRecords()) f.setTypeName(m.get(f.getTypeId()));
        }
        return Result.success(p);
    }

    @PostMapping("/food/save")
    public Result<LocalFood> foodSave(@RequestBody LocalFood body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getId() == null) localFoodMapper.insert(body);
        else localFoodMapper.updateById(body);
        searchIndexService.indexFood(body);
        return Result.success(body);
    }

    @DeleteMapping("/food/{id}")
    public Result<Void> foodDelete(@PathVariable Long id) {
        localFoodMapper.deleteById(id);
        searchIndexService.removeDocument("FOOD", id);
        return Result.success();
    }

    // ---- News ----
    @GetMapping("/news/list")
    public Result<Page<News>> newsList(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword) {
        QueryWrapper<News> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        w.orderByDesc("create_time");
        return Result.success(newsMapper.selectPage(new Page<>(page, size), w));
    }

    @PostMapping("/news/save")
    public Result<News> newsSave(@RequestBody News body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getId() == null) newsMapper.insert(body);
        else newsMapper.updateById(body);
        return Result.success(body);
    }

    @DeleteMapping("/news/{id}")
    public Result<Void> newsDelete(@PathVariable Long id) {
        newsMapper.deleteById(id);
        return Result.success();
    }

    // ---- Travel share ----
    @GetMapping("/share/list")
    public Result<Page<TravelShare>> shareList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer auditStatus) {
        QueryWrapper<TravelShare> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (auditStatus != null) w.eq("audit_status", auditStatus);
        w.orderByDesc("create_time");
        Page<TravelShare> p = travelShareMapper.selectPage(new Page<>(page, size), w);
        for (TravelShare s : p.getRecords()) {
            if (s.getUserId() != null) {
                SysUser u = userMapper.selectById(s.getUserId());
                if (u != null) {
                    s.setUsername(u.getUsername());
                    s.setNickname(u.getNickname());
                }
            }
        }
        return Result.success(p);
    }

    @PostMapping("/share/save")
    public Result<TravelShare> shareSave(@RequestBody TravelShare body) {
        if (body.getStatus() == null) body.setStatus(1);
        if (body.getAuditStatus() == null) body.setAuditStatus(1);
        if (body.getId() == null) travelShareMapper.insert(body);
        else travelShareMapper.updateById(body);
        return Result.success(body);
    }

    @DeleteMapping("/share/{id}")
    public Result<Void> shareDelete(@PathVariable Long id) {
        travelShareMapper.deleteById(id);
        return Result.success();
    }

    @PostMapping("/share/audit/{id}")
    public Result<Void> shareAudit(@PathVariable Long id, @RequestParam Integer auditStatus) {
        TravelShare s = travelShareMapper.selectById(id);
        if (s == null) throw new BusinessException(ErrorCode.RES_001, "分享不存在");
        s.setAuditStatus(auditStatus);
        travelShareMapper.updateById(s);
        return Result.success();
    }

    // ---- Ticket orders ----
    @GetMapping("/ticket-order/list")
    public Result<Page<TicketOrder>> ticketOrderList(@RequestParam(defaultValue = "1") long page,
                                                     @RequestParam(defaultValue = "10") long size,
                                                     @RequestParam(required = false) String keyword,
                                                     @RequestParam(required = false) String status) {
        QueryWrapper<TicketOrder> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(qq -> qq.like("order_no", keyword).or().like("scenic_name", keyword));
        }
        if (status != null && !status.isEmpty()) w.eq("status", status);
        w.orderByDesc("create_time");
        Page<TicketOrder> p = ticketOrderMapper.selectPage(new Page<>(page, size), w);
        for (TicketOrder o : p.getRecords()) {
            if (o.getUserId() != null) {
                SysUser u = userMapper.selectById(o.getUserId());
                if (u != null) o.setUsername(u.getUsername());
            }
        }
        return Result.success(p);
    }

    @PostMapping("/ticket-order/status/{id}")
    public Result<Void> ticketUpdateStatus(@PathVariable Long id, @RequestParam String status) {
        TicketOrder o = ticketOrderMapper.selectById(id);
        if (o == null) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
        o.setStatus(status);
        ticketOrderMapper.updateById(o);
        notificationService.send(o.getUserId(), "ORDER_STATUS", "门票订单状态变更",
                "您的门票订单 " + o.getOrderNo() + " 状态变为 " + status, o.getId(), "TICKET_ORDER");
        return Result.success();
    }

    @DeleteMapping("/ticket-order/{id}")
    public Result<Void> ticketOrderDelete(@PathVariable Long id) {
        ticketOrderMapper.deleteById(id);
        return Result.success();
    }

    // ---- Hotel orders ----
    @GetMapping("/hotel-order/list")
    public Result<Page<HotelOrder>> hotelOrderList(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String status) {
        QueryWrapper<HotelOrder> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(qq -> qq.like("order_no", keyword).or().like("hotel_name", keyword));
        }
        if (status != null && !status.isEmpty()) w.eq("status", status);
        w.orderByDesc("create_time");
        Page<HotelOrder> p = hotelOrderMapper.selectPage(new Page<>(page, size), w);
        for (HotelOrder o : p.getRecords()) {
            if (o.getUserId() != null) {
                SysUser u = userMapper.selectById(o.getUserId());
                if (u != null) o.setUsername(u.getUsername());
            }
        }
        return Result.success(p);
    }

    @PostMapping("/hotel-order/status/{id}")
    public Result<Void> hotelOrderStatus(@PathVariable Long id, @RequestParam String status) {
        HotelOrder o = hotelOrderMapper.selectById(id);
        if (o == null) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
        o.setStatus(status);
        hotelOrderMapper.updateById(o);
        notificationService.send(o.getUserId(), "ORDER_STATUS", "酒店订单状态变更",
                "您的酒店订单 " + o.getOrderNo() + " 状态变为 " + status, o.getId(), "HOTEL_ORDER");
        return Result.success();
    }

    @DeleteMapping("/hotel-order/{id}")
    public Result<Void> hotelOrderDelete(@PathVariable Long id) {
        hotelOrderMapper.deleteById(id);
        return Result.success();
    }

    // ---- Route plans ----
    @GetMapping("/plan/list")
    public Result<Page<RoutePlan>> planList(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String source,
                                            @RequestParam(required = false) Integer auditStatus) {
        QueryWrapper<RoutePlan> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (source != null && !source.isEmpty()) w.eq("source", source);
        if (auditStatus != null) w.eq("audit_status", auditStatus);
        w.orderByDesc("create_time");
        Page<RoutePlan> p = routePlanMapper.selectPage(new Page<>(page, size), w);
        for (RoutePlan r : p.getRecords()) {
            if (r.getUserId() != null) {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null) r.setUsername(u.getUsername());
            }
        }
        return Result.success(p);
    }

    @DeleteMapping("/plan/{id}")
    public Result<Void> planDelete(@PathVariable Long id) {
        RoutePlan p = routePlanMapper.selectById(id);
        if (p == null) throw new BusinessException(ErrorCode.RES_001, "规划不存在");
        routePlanMapper.deleteById(id);
        return Result.success();
    }

    @PostMapping("/plan/audit/{id}")
    public Result<Void> planAudit(@PathVariable Long id, @RequestParam Integer auditStatus) {
        RoutePlan p = routePlanMapper.selectById(id);
        if (p == null) throw new BusinessException(ErrorCode.RES_001, "规划不存在");
        p.setAuditStatus(auditStatus);
        routePlanMapper.updateById(p);
        String auditMsg = auditStatus == 1 ? "已通过审核" : "审核被拒绝";
        notificationService.send(p.getUserId(), "ROUTE_AUDIT", "路线规划审核结果",
                "您的路线规划「" + p.getTitle() + "」" + auditMsg, p.getId(), "ROUTE_PLAN");
        return Result.success();
    }

    // ---- Travel note ----
    @GetMapping("/note/list")
    public Result<Page<TravelNote>> noteList(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer auditStatus) {
        QueryWrapper<TravelNote> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (auditStatus != null) w.eq("audit_status", auditStatus);
        w.orderByDesc("create_time");
        Page<TravelNote> p = travelNoteMapper.selectPage(new Page<>(page, size), w);
        for (TravelNote n : p.getRecords()) {
            if (n.getUserId() != null) {
                SysUser u = userMapper.selectById(n.getUserId());
                if (u != null) {
                    n.setUsername(u.getUsername());
                    n.setNickname(u.getNickname());
                }
            }
        }
        return Result.success(p);
    }

    @PostMapping("/note/audit/{id}")
    public Result<Void> noteAudit(@PathVariable Long id, @RequestParam Integer auditStatus) {
        TravelNote n = travelNoteMapper.selectById(id);
        if (n == null) throw new BusinessException(ErrorCode.RES_001, "游记不存在");
        n.setAuditStatus(auditStatus);
        travelNoteMapper.updateById(n);
        if (auditStatus == 1) {
            searchIndexService.indexNote(n);
        } else {
            searchIndexService.removeDocument("NOTE", id);
        }
        return Result.success();
    }

    @DeleteMapping("/note/{id}")
    public Result<Void> noteDelete(@PathVariable Long id) {
        TravelNote n = travelNoteMapper.selectById(id);
        if (n == null) throw new BusinessException(ErrorCode.RES_001, "游记不存在");
        travelNoteMapper.deleteById(id);
        searchIndexService.removeDocument("NOTE", id);
        return Result.success();
    }

    // ---- Scenic comment ----
    @GetMapping("/comment/list")
    public Result<Page<ScenicComment>> commentList(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) Long scenicId,
                                                    @RequestParam(required = false) String keyword) {
        QueryWrapper<ScenicComment> w = new QueryWrapper<>();
        if (scenicId != null) w.eq("scenic_id", scenicId);
        if (keyword != null && !keyword.isEmpty()) w.like("content", keyword);
        w.orderByDesc("create_time");
        Page<ScenicComment> p = scenicCommentMapper.selectPage(new Page<>(page, size), w);
        for (ScenicComment c : p.getRecords()) {
            if (c.getUserId() != null) {
                SysUser u = userMapper.selectById(c.getUserId());
                if (u != null) {
                    c.setUsername(u.getUsername());
                    c.setNickname(u.getNickname());
                }
            }
            if (c.getScenicId() != null) {
                ScenicSpot s = scenicSpotMapper.selectById(c.getScenicId());
                if (s != null) c.setScenicName(s.getName());
            }
        }
        return Result.success(p);
    }

    @DeleteMapping("/comment/{id}")
    public Result<Void> commentDelete(@PathVariable Long id) {
        ScenicComment c = scenicCommentMapper.selectById(id);
        if (c == null) throw new BusinessException(ErrorCode.RES_001, "评论不存在");
        scenicCommentMapper.deleteById(id);
        searchIndexService.removeDocument("COMMENT", id);
        return Result.success();
    }

    // ---- Room management ----
    @GetMapping("/room/list")
    public Result<Page<PlanningRoom>> roomList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String status) {
        QueryWrapper<PlanningRoom> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(qq -> qq.like("room_name", keyword).or().like("room_code", keyword));
        }
        if (status != null && !status.isEmpty()) w.eq("status", status);
        w.orderByDesc("create_time");
        Page<PlanningRoom> p = planningRoomMapper.selectPage(new Page<>(page, size), w);
        for (PlanningRoom r : p.getRecords()) {
            if (r.getOwnerId() != null) {
                SysUser u = userMapper.selectById(r.getOwnerId());
                if (u != null) r.setOwnerName(u.getNickname());
            }
            Long mc = planningRoomMemberMapper.selectCount(
                    new QueryWrapper<PlanningRoomMember>().eq("room_id", r.getId()));
            r.setMemberCount(mc.intValue());
        }
        return Result.success(p);
    }

    @PostMapping("/room/dissolve/{id}")
    public Result<Void> roomDissolve(@PathVariable Long id) {
        PlanningRoom r = planningRoomMapper.selectById(id);
        if (r == null) throw new BusinessException(ErrorCode.ROOM_001, "房间不存在");
        r.setStatus("CLOSED");
        planningRoomMapper.updateById(r);

        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "ROOM_CLOSED");
        msg.put("content", "房间已被管理员强制解散");
        msg.put("timestamp", java.time.LocalDateTime.now().toString());
        messagingTemplate.convertAndSend("/topic/room/" + r.getRoomCode() + "/messages", msg);

        return Result.success();
    }

    // ---- Notification log ----
    @GetMapping("/notification/list")
    public Result<Page<Notification>> notificationList(@RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size,
                                                       @RequestParam(required = false) String type,
                                                       @RequestParam(required = false) String keyword) {
        QueryWrapper<Notification> w = new QueryWrapper<>();
        if (type != null && !type.isEmpty()) w.eq("type", type);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        w.orderByDesc("create_time");
        Page<Notification> p = notificationMapper.selectPage(new Page<>(page, size), w);
        for (Notification n : p.getRecords()) {
            if (n.getUserId() != null) {
                SysUser u = userMapper.selectById(n.getUserId());
                if (u != null) n.setUsername(u.getNickname());
            }
        }
        return Result.success(p);
    }

    // ---- Coupon management ----
    @GetMapping("/coupon/list")
    public Result<Page<Coupon>> couponList(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) String type) {
        QueryWrapper<Coupon> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (type != null && !type.isEmpty()) w.eq("type", type);
        w.orderByDesc("create_time");
        return Result.success(couponMapper.selectPage(new Page<>(page, size), w));
    }

    @PostMapping("/coupon/save")
    public Result<Coupon> couponSave(@RequestBody Coupon body) {
        if (body.getId() == null) {
            if (body.getClaimedCount() == null) body.setClaimedCount(0);
            if (body.getUsedCount() == null) body.setUsedCount(0);
            if (body.getStatus() == null) body.setStatus(1);
            couponMapper.insert(body);
        } else {
            couponMapper.updateById(body);
        }
        return Result.success(body);
    }

    @DeleteMapping("/coupon/{id}")
    public Result<Void> couponDelete(@PathVariable Long id) {
        couponMapper.deleteById(id);
        return Result.success();
    }

    @PostMapping("/coupon/status/{id}")
    public Result<Void> couponStatus(@PathVariable Long id, @RequestParam Integer status) {
        Coupon c = couponMapper.selectById(id);
        if (c == null) throw new BusinessException(ErrorCode.RES_001, "优惠券不存在");
        c.setStatus(status);
        couponMapper.updateById(c);
        return Result.success();
    }

    @GetMapping("/coupon/stats")
    public Result<Map<String, Object>> couponStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalCoupons", couponMapper.selectCount(null));
        Long totalClaimed = 0L;
        Long totalUsed = 0L;
        List<Coupon> all = couponMapper.selectList(null);
        for (Coupon c : all) {
            totalClaimed += c.getClaimedCount();
            totalUsed += c.getUsedCount();
        }
        stats.put("totalClaimed", totalClaimed);
        stats.put("totalUsed", totalUsed);
        stats.put("activeCoupons", couponMapper.selectCount(new QueryWrapper<Coupon>().eq("status", 1)));
        return Result.success(stats);
    }

    // ---- Points management ----
    @GetMapping("/points/records")
    public Result<Page<PointsRecord>> pointsRecordList(@RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size,
                                                        @RequestParam(required = false) Long userId,
                                                        @RequestParam(required = false) String type) {
        QueryWrapper<PointsRecord> w = new QueryWrapper<>();
        if (userId != null) w.eq("user_id", userId);
        if (type != null && !type.isEmpty()) w.eq("type", type);
        w.orderByDesc("create_time");
        Page<PointsRecord> p = pointsRecordMapper.selectPage(new Page<>(page, size), w);
        return Result.success(p);
    }

    @GetMapping("/points/stats")
    public Result<Map<String, Object>> pointsStats() {
        Map<String, Object> stats = new HashMap<>();
        List<PointsRecord> all = pointsRecordMapper.selectList(null);
        long totalEarned = 0, totalDeducted = 0;
        for (PointsRecord r : all) {
            if ("EARN".equals(r.getType())) totalEarned += r.getPoints();
            else if ("DEDUCT".equals(r.getType())) totalDeducted += r.getPoints();
        }
        stats.put("totalEarned", totalEarned);
        stats.put("totalDeducted", totalDeducted);
        stats.put("totalRecords", all.size());
        return Result.success(stats);
    }

    // ---- Social Management ----
    @GetMapping("/social/relations")
    public Result<List<Map<String, Object>>> socialRelations() {
        return Result.success(socialService.getAllFollowRelations());
    }

    @GetMapping("/social/abnormal")
    public Result<List<Map<String, Object>>> socialAbnormal() {
        return Result.success(socialService.detectAbnormalFollows());
    }

    @GetMapping("/social/user-stats")
    public Result<Map<String, Object>> socialUserStats() {
        Map<String, Object> stats = new HashMap<>();
        long totalRelations = socialService.getAllFollowRelations().size();
        stats.put("totalRelations", totalRelations);
        List<Map<String, Object>> abnormal = socialService.detectAbnormalFollows();
        stats.put("suspiciousCount", abnormal.stream().filter(a -> Boolean.TRUE.equals(a.get("suspicious"))).count());
        stats.put("highFollowerUsers", abnormal.size());
        return Result.success(stats);
    }

    // ---- Payment & Refund management ----
    @GetMapping("/payment/list")
    public Result<Page<PaymentRecord>> paymentList(@RequestParam(defaultValue = "1") long page,
                                                    @RequestParam(defaultValue = "10") long size,
                                                    @RequestParam(required = false) String keyword,
                                                    @RequestParam(required = false) String status,
                                                    @RequestParam(required = false) String payMethod) {
        QueryWrapper<PaymentRecord> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.and(qq -> qq.like("payment_no", keyword).or().like("order_no", keyword));
        }
        if (status != null && !status.isEmpty()) w.eq("status", status);
        if (payMethod != null && !payMethod.isEmpty()) w.eq("pay_method", payMethod);
        w.orderByDesc("create_time");
        Page<PaymentRecord> p = paymentRecordMapper.selectPage(new Page<>(page, size), w);
        for (PaymentRecord r : p.getRecords()) {
            if (r.getUserId() != null) {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null) r.setUsername(u.getUsername());
            }
        }
        return Result.success(p);
    }

    @GetMapping("/payment/stats")
    public Result<Map<String, Object>> paymentStats() {
        Map<String, Object> stats = new HashMap<>();
        List<PaymentRecord> successList = paymentRecordMapper.selectList(
                new QueryWrapper<PaymentRecord>().eq("status", "SUCCESS"));
        List<PaymentRecord> refundedList = paymentRecordMapper.selectList(
                new QueryWrapper<PaymentRecord>().eq("status", "REFUNDED"));
        java.math.BigDecimal totalRevenue = successList.stream()
                .map(PaymentRecord::getAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalRefund = refundedList.stream()
                .map(PaymentRecord::getAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        long pendingRefunds = refundRecordMapper.selectCount(
                new QueryWrapper<RefundRecord>().eq("status", "PENDING"));
        long totalCount = paymentRecordMapper.selectCount(null);
        long alipayCount = paymentRecordMapper.selectCount(
                new QueryWrapper<PaymentRecord>().eq("pay_method", "ALIPAY").eq("status", "SUCCESS"));
        long wechatCount = paymentRecordMapper.selectCount(
                new QueryWrapper<PaymentRecord>().eq("pay_method", "WECHAT").eq("status", "SUCCESS"));
        stats.put("totalRevenue", totalRevenue);
        stats.put("totalRefund", totalRefund);
        stats.put("pendingRefunds", pendingRefunds);
        stats.put("totalCount", totalCount);
        stats.put("alipayCount", alipayCount);
        stats.put("wechatCount", wechatCount);
        return Result.success(stats);
    }

    @GetMapping("/payment/export")
    public void exportPayments(@RequestParam(required = false) String startDate,
                               @RequestParam(required = false) String endDate,
                               @RequestParam(required = false) String status,
                               @RequestParam(required = false) String payMethod,
                               HttpServletResponse response) {
        QueryWrapper<PaymentRecord> w = new QueryWrapper<>();
        if (startDate != null && !startDate.isEmpty()) {
            w.ge("create_time", startDate + " 00:00:00");
        }
        if (endDate != null && !endDate.isEmpty()) {
            w.le("create_time", endDate + " 23:59:59");
        }
        if (status != null && !status.isEmpty()) w.eq("status", status);
        if (payMethod != null && !payMethod.isEmpty()) w.eq("pay_method", payMethod);
        w.orderByDesc("create_time");
        List<PaymentRecord> records = paymentRecordMapper.selectList(w);
        for (PaymentRecord r : records) {
            if (r.getUserId() != null) {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null) r.setUsername(u.getUsername());
            }
        }

        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment;filename=payment_records.xlsx");

            org.apache.poi.xssf.usermodel.XSSFWorkbook workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
            org.apache.poi.xssf.usermodel.XSSFSheet sheet = workbook.createSheet("交易流水");

            String[] headers = {"流水号", "订单号", "订单类型", "用户", "金额", "支付方式", "状态", "交易号", "创建时间", "回调时间"};
            org.apache.poi.xssf.usermodel.XSSFRow headerRow = sheet.createRow(0);
            org.apache.poi.xssf.usermodel.XSSFCellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.xssf.usermodel.XSSFFont font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            for (int i = 0; i < headers.length; i++) {
                org.apache.poi.xssf.usermodel.XSSFCell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            java.time.format.DateTimeFormatter dtf = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            for (int i = 0; i < records.size(); i++) {
                PaymentRecord r = records.get(i);
                org.apache.poi.xssf.usermodel.XSSFRow row = sheet.createRow(i + 1);
                row.createCell(0).setCellValue(r.getPaymentNo() != null ? r.getPaymentNo() : "");
                row.createCell(1).setCellValue(r.getOrderNo() != null ? r.getOrderNo() : "");
                row.createCell(2).setCellValue("TICKET".equals(r.getOrderType()) ? "门票" : "酒店");
                row.createCell(3).setCellValue(r.getUsername() != null ? r.getUsername() : "");
                row.createCell(4).setCellValue(r.getAmount() != null ? r.getAmount().doubleValue() : 0);
                row.createCell(5).setCellValue("ALIPAY".equals(r.getPayMethod()) ? "支付宝" : "微信支付");
                row.createCell(6).setCellValue(statusLabel(r.getStatus()));
                row.createCell(7).setCellValue(r.getTradeNo() != null ? r.getTradeNo() : "");
                row.createCell(8).setCellValue(r.getCreateTime() != null ? r.getCreateTime().format(dtf) : "");
                row.createCell(9).setCellValue(r.getCallbackTime() != null ? r.getCallbackTime().format(dtf) : "");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(response.getOutputStream());
            workbook.close();
        } catch (Exception e) {
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    private String statusLabel(String status) {
        if (status == null) return "";
        switch (status) {
            case "PENDING": return "待支付";
            case "SUCCESS": return "支付成功";
            case "FAILED": return "支付失败";
            case "REFUNDED": return "已退款";
            default: return status;
        }
    }

    @GetMapping("/refund/list")
    public Result<Page<RefundRecord>> refundList(@RequestParam(defaultValue = "1") long page,
                                                  @RequestParam(defaultValue = "10") long size,
                                                  @RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String keyword) {
        QueryWrapper<RefundRecord> w = new QueryWrapper<>();
        if (status != null && !status.isEmpty()) w.eq("status", status);
        if (keyword != null && !keyword.isEmpty()) {
            w.and(qq -> qq.like("refund_no", keyword).or().like("order_no", keyword));
        }
        w.orderByDesc("create_time");
        Page<RefundRecord> p = refundRecordMapper.selectPage(new Page<>(page, size), w);
        for (RefundRecord r : p.getRecords()) {
            if (r.getUserId() != null) {
                SysUser u = userMapper.selectById(r.getUserId());
                if (u != null) r.setUsername(u.getUsername());
            }
        }
        return Result.success(p);
    }

    @PostMapping("/refund/process/{id}")
    public Result<Void> processRefund(@PathVariable Long id,
                                       @RequestParam boolean approved,
                                       @RequestParam(required = false) String remark) {
        paymentService.processRefund(id, approved, remark);
        return Result.success();
    }

    @PostMapping("/order/verify")
    public Result<Void> verifyOrder(@RequestBody Map<String, String> body) {
        String orderNo = body.get("orderNo");
        String orderType = body.get("orderType");
        if (orderNo == null || orderType == null) {
            throw new BusinessException(ErrorCode.VAL_001, "参数缺失");
        }
        paymentService.verifyOrder(orderNo, orderType);
        return Result.success();
    }

    // ---- Reminder Template Management ----
    @GetMapping("/reminder-template/list")
    public Result<List<com.travel.entity.ReminderTemplate>> reminderTemplateList() {
        return Result.success(reminderTemplateMapper.selectList(
                new QueryWrapper<com.travel.entity.ReminderTemplate>().orderByDesc("create_time")));
    }

    @PostMapping("/reminder-template/save")
    public Result<com.travel.entity.ReminderTemplate> saveReminderTemplate(@RequestBody com.travel.entity.ReminderTemplate tpl) {
        if (tpl.getName() == null || tpl.getName().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_003, "模板名称必填");
        }
        if (tpl.getType() == null || tpl.getType().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_003, "提醒类型必填");
        }
        if (tpl.getTitleTemplate() == null || tpl.getTitleTemplate().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_003, "标题模板必填");
        }
        if (tpl.getContentTemplate() == null || tpl.getContentTemplate().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_003, "内容模板必填");
        }
        if (tpl.getId() != null) {
            reminderTemplateMapper.updateById(tpl);
        } else {
            tpl.setCreateTime(java.time.LocalDateTime.now());
            tpl.setDeleted(0);
            reminderTemplateMapper.insert(tpl);
        }
        return Result.success(tpl);
    }

    @DeleteMapping("/reminder-template/{id}")
    public Result<Void> deleteReminderTemplate(@PathVariable Long id) {
        reminderTemplateMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/reminder/stats")
    public Result<Map<String, Object>> reminderStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalReminders", tripReminderMapper.selectCount(new QueryWrapper<com.travel.entity.TripReminder>()));
        stats.put("pendingCount", tripReminderMapper.selectCount(
                new QueryWrapper<com.travel.entity.TripReminder>().eq("status", "PENDING")));
        stats.put("sentCount", tripReminderMapper.selectCount(
                new QueryWrapper<com.travel.entity.TripReminder>().eq("status", "SENT")));
        stats.put("cancelledCount", tripReminderMapper.selectCount(
                new QueryWrapper<com.travel.entity.TripReminder>().eq("status", "CANCELLED")));
        stats.put("templateCount", reminderTemplateMapper.selectCount(
                new QueryWrapper<com.travel.entity.ReminderTemplate>()));
        return Result.success(stats);
    }
}
