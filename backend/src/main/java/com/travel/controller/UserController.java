package com.travel.controller;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.BusinessException;
import com.travel.common.CurrentUserHolder;
import com.travel.common.ErrorCode;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.*;
import com.travel.service.CouponService;
import com.travel.service.RecommendationService;
import com.travel.service.NotificationService;
import com.travel.service.PaymentService;
import com.travel.service.TripCalendarService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;
    @Autowired private FavoriteMapper favoriteMapper;
    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private TravelShareMapper travelShareMapper;
    @Autowired private RoutePlanMapper routePlanMapper;
    @Autowired private TravelNoteMapper travelNoteMapper;
    @Autowired private NoteLikeMapper noteLikeMapper;
    @Autowired private ScenicCommentMapper scenicCommentMapper;
    @Autowired private NoteCommentMapper noteCommentMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private RecommendationService recommendationService;
    @Autowired private NotificationService notificationService;
    @Autowired private CouponService couponService;
    @Autowired private PaymentService paymentService;
    @Autowired private com.travel.service.SearchIndexService searchIndexService;
    @Autowired private TripCalendarService tripCalendarService;

    // ---------- Ticket order ----------
    @PostMapping("/ticket/book")
    public Result<TicketOrder> bookTicket(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        Long scenicId = body.get("scenicId") == null ? null : Long.valueOf(String.valueOf(body.get("scenicId")));
        String visitDateStr = body.get("visitDate") == null ? null : String.valueOf(body.get("visitDate"));
        if (scenicId == null || visitDateStr == null) {
            throw new BusinessException(ErrorCode.VAL_001, "景点和日期必填");
        }
        ScenicSpot s = scenicSpotMapper.selectById(scenicId);
        if (s == null) throw new BusinessException(ErrorCode.RES_002, "景点不存在");
        Integer num = body.get("num") == null ? 1 : Integer.valueOf(String.valueOf(body.get("num")));
        if (num < 1) num = 1;
        TicketOrder o = new TicketOrder();
        o.setOrderNo("T" + IdUtil.getSnowflakeNextIdStr().substring(0, 14));
        o.setUserId(me.getId());
        o.setScenicId(s.getId());
        o.setScenicName(s.getName());
        o.setVisitDate(LocalDate.parse(visitDateStr));
        o.setNum(num);
        o.setUnitPrice(s.getTicketPrice() == null ? BigDecimal.ZERO : s.getTicketPrice());
        BigDecimal totalPrice = o.getUnitPrice().multiply(BigDecimal.valueOf(o.getNum()));

        BigDecimal couponDiscount = BigDecimal.ZERO;
        Long userCouponId = body.get("userCouponId") == null ? null : Long.valueOf(String.valueOf(body.get("userCouponId")));
        if (userCouponId != null) {
            couponDiscount = couponService.calculateDiscount(userCouponId, totalPrice);
            couponService.useCoupon(userCouponId, o.getOrderNo(), "SCENIC");
        }

        BigDecimal pointsDiscount = BigDecimal.ZERO;
        Integer pointsToUse = body.get("pointsToUse") == null ? 0 : Integer.valueOf(String.valueOf(body.get("pointsToUse")));
        if (pointsToUse > 0) {
            pointsDiscount = couponService.deductPoints(me.getId(), pointsToUse, o.getOrderNo());
        }

        BigDecimal finalPrice = totalPrice.subtract(couponDiscount).subtract(pointsDiscount);
        if (finalPrice.compareTo(BigDecimal.ZERO) < 0) finalPrice = BigDecimal.ZERO;
        o.setTotalPrice(finalPrice);

        o.setContactName(body.get("contactName") == null ? me.getNickname() : String.valueOf(body.get("contactName")));
        o.setContactPhone(body.get("contactPhone") == null ? me.getPhone() : String.valueOf(body.get("contactPhone")));
        o.setStatus("PENDING");
        ticketOrderMapper.insert(o);

        String payMethod = body.get("payMethod") == null ? "ALIPAY" : String.valueOf(body.get("payMethod"));
        Map<String, String> payInfo = paymentService.createPayment(o.getOrderNo(), "TICKET", me.getId(), finalPrice, payMethod);
        o.setPaymentNo(payInfo.get("paymentNo"));

        notificationService.send(me.getId(), "ORDER_STATUS", "门票订单已创建",
                "您的门票订单 " + o.getOrderNo() + " 已创建，请在30分钟内完成支付", o.getId(), "TICKET_ORDER");
        recommendationService.recordBehavior(me.getId(), "ORDER", "SCENIC", s.getId(), s.getCity());
        return Result.success(o);
    }

    @GetMapping("/ticket/list")
    public Result<Page<TicketOrder>> myTickets(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        return Result.success(ticketOrderMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<TicketOrder>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }

    @PostMapping("/ticket/cancel/{id}")
    public Result<Void> cancelTicket(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        TicketOrder o = ticketOrderMapper.selectById(id);
        if (o == null || !o.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
        if (!"PENDING".equals(o.getStatus())) throw new BusinessException(ErrorCode.PAY_004, "当前状态不可取消");
        o.setStatus("CANCELLED");
        ticketOrderMapper.updateById(o);
        couponService.restoreCouponByOrderNo(o.getOrderNo());
        couponService.restorePointsByOrderNo(me.getId(), o.getOrderNo());
        notificationService.send(me.getId(), "ORDER_STATUS", "门票订单已取消",
                "您已成功取消门票订单 " + o.getOrderNo(), o.getId(), "TICKET_ORDER");
        return Result.success();
    }

    // ---------- Hotel order ----------
    @PostMapping("/hotel/book")
    public Result<HotelOrder> bookHotel(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        Long hotelId = body.get("hotelId") == null ? null : Long.valueOf(String.valueOf(body.get("hotelId")));
        String checkInStr = body.get("checkIn") == null ? null : String.valueOf(body.get("checkIn"));
        String checkOutStr = body.get("checkOut") == null ? null : String.valueOf(body.get("checkOut"));
        if (hotelId == null || checkInStr == null || checkOutStr == null) {
            throw new BusinessException(ErrorCode.VAL_001, "酒店与入住时间必填");
        }
        Hotel h = hotelMapper.selectById(hotelId);
        if (h == null) throw new BusinessException(ErrorCode.RES_003, "酒店不存在");
        LocalDate checkIn = LocalDate.parse(checkInStr);
        LocalDate checkOut = LocalDate.parse(checkOutStr);
        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights < 1) throw new BusinessException(ErrorCode.VAL_001, "退房日期需晚于入住");
        HotelOrder o = new HotelOrder();
        o.setOrderNo("H" + IdUtil.getSnowflakeNextIdStr().substring(0, 14));
        o.setUserId(me.getId());
        o.setHotelId(h.getId());
        o.setHotelName(h.getName());
        o.setCheckIn(checkIn);
        o.setCheckOut(checkOut);
        o.setNights((int) nights);
        o.setUnitPrice(h.getPrice());
        BigDecimal totalPrice = h.getPrice().multiply(BigDecimal.valueOf(nights));

        BigDecimal couponDiscount = BigDecimal.ZERO;
        Long userCouponId = body.get("userCouponId") == null ? null : Long.valueOf(String.valueOf(body.get("userCouponId")));
        if (userCouponId != null) {
            couponDiscount = couponService.calculateDiscount(userCouponId, totalPrice);
            couponService.useCoupon(userCouponId, o.getOrderNo(), "HOTEL");
        }

        BigDecimal pointsDiscount = BigDecimal.ZERO;
        Integer pointsToUse = body.get("pointsToUse") == null ? 0 : Integer.valueOf(String.valueOf(body.get("pointsToUse")));
        if (pointsToUse > 0) {
            pointsDiscount = couponService.deductPoints(me.getId(), pointsToUse, o.getOrderNo());
        }

        BigDecimal finalPrice = totalPrice.subtract(couponDiscount).subtract(pointsDiscount);
        if (finalPrice.compareTo(BigDecimal.ZERO) < 0) finalPrice = BigDecimal.ZERO;
        o.setTotalPrice(finalPrice);

        o.setContactName(body.get("contactName") == null ? me.getNickname() : String.valueOf(body.get("contactName")));
        o.setContactPhone(body.get("contactPhone") == null ? me.getPhone() : String.valueOf(body.get("contactPhone")));
        o.setStatus("PENDING");
        hotelOrderMapper.insert(o);

        String payMethod = body.get("payMethod") == null ? "ALIPAY" : String.valueOf(body.get("payMethod"));
        Map<String, String> payInfo = paymentService.createPayment(o.getOrderNo(), "HOTEL", me.getId(), finalPrice, payMethod);
        o.setPaymentNo(payInfo.get("paymentNo"));

        notificationService.send(me.getId(), "ORDER_STATUS", "酒店订单已创建",
                "您的酒店订单 " + o.getOrderNo() + " 已创建，请在30分钟内完成支付", o.getId(), "HOTEL_ORDER");
        recommendationService.recordBehavior(me.getId(), "ORDER", "HOTEL", h.getId(), h.getCity());
        return Result.success(o);
    }

    @GetMapping("/hotel/list")
    public Result<Page<HotelOrder>> myHotels(@RequestParam(defaultValue = "1") long page,
                                             @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        return Result.success(hotelOrderMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<HotelOrder>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }

    @PostMapping("/hotel/cancel/{id}")
    public Result<Void> cancelHotel(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        HotelOrder o = hotelOrderMapper.selectById(id);
        if (o == null || !o.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.RES_004, "订单不存在");
        if (!"PENDING".equals(o.getStatus())) throw new BusinessException(ErrorCode.PAY_004, "当前状态不可取消");
        o.setStatus("CANCELLED");
        hotelOrderMapper.updateById(o);
        couponService.restoreCouponByOrderNo(o.getOrderNo());
        couponService.restorePointsByOrderNo(me.getId(), o.getOrderNo());
        notificationService.send(me.getId(), "ORDER_STATUS", "酒店订单已取消",
                "您已成功取消酒店订单 " + o.getOrderNo(), o.getId(), "HOTEL_ORDER");
        return Result.success();
    }

    // ---------- Favorite ----------
    @PostMapping("/favorite/toggle")
    public Result<Map<String, Object>> toggleFavorite(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String type = String.valueOf(body.get("targetType"));
        Long tid = body.get("targetId") == null ? null : Long.valueOf(String.valueOf(body.get("targetId")));
        if (tid == null || type == null) throw new BusinessException(ErrorCode.VAL_001, "参数缺失");
        Favorite exist = favoriteMapper.selectOne(new QueryWrapper<Favorite>()
                .eq("user_id", me.getId()).eq("target_type", type).eq("target_id", tid));
        Map<String, Object> res = new HashMap<>();
        if (exist != null) {
            favoriteMapper.deleteById(exist.getId());
            res.put("favorited", false);
        } else {
            Favorite f = new Favorite();
            f.setUserId(me.getId());
            f.setTargetType(type);
            f.setTargetId(tid);
            // resolve name/cover
            switch (type) {
                case "SCENIC": {
                    ScenicSpot s = scenicSpotMapper.selectById(tid);
                    if (s != null) { f.setTargetName(s.getName()); f.setTargetCover(s.getCover()); }
                    break;
                }
                case "HOTEL": {
                    Hotel h = hotelMapper.selectById(tid);
                    if (h != null) { f.setTargetName(h.getName()); f.setTargetCover(h.getCover()); }
                    break;
                }
                case "ROUTE": {
                    TravelRoute r = travelRouteMapper.selectById(tid);
                    if (r != null) { f.setTargetName(r.getTitle()); f.setTargetCover(r.getCover()); }
                    break;
                }
                default: break;
            }
            favoriteMapper.insert(f);
            res.put("favorited", true);
            String city = null;
            switch (type) {
                case "SCENIC": { ScenicSpot ss = scenicSpotMapper.selectById(tid); if (ss != null) city = ss.getCity(); break; }
                case "HOTEL": { Hotel hh = hotelMapper.selectById(tid); if (hh != null) city = hh.getCity(); break; }
                default: break;
            }
            recommendationService.recordBehavior(me.getId(), "FAVORITE", type, tid, city);
        }
        return Result.success(res);
    }

    @GetMapping("/favorite/list")
    public Result<List<Favorite>> myFavorites(@RequestParam(required = false) String targetType) {
        SysUser me = CurrentUserHolder.require();
        QueryWrapper<Favorite> w = new QueryWrapper<>();
        w.eq("user_id", me.getId());
        if (targetType != null && !targetType.isEmpty()) w.eq("target_type", targetType);
        w.orderByDesc("create_time");
        return Result.success(favoriteMapper.selectList(w));
    }

    @GetMapping("/favorite/check")
    public Result<Boolean> checkFavorite(@RequestParam String targetType, @RequestParam Long targetId) {
        SysUser me = CurrentUserHolder.require();
        Long c = favoriteMapper.selectCount(new QueryWrapper<Favorite>()
                .eq("user_id", me.getId()).eq("target_type", targetType).eq("target_id", targetId));
        return Result.success(c > 0);
    }

    // ---------- Travel share (publish) ----------
    @PostMapping("/share/publish")
    public Result<TravelShare> publishShare(@RequestBody TravelShare body) {
        SysUser me = CurrentUserHolder.require();
        if (body.getTitle() == null || body.getTitle().isEmpty()) throw new BusinessException(ErrorCode.VAL_003, "标题必填");
        TravelShare s = new TravelShare();
        s.setUserId(me.getId());
        s.setTitle(body.getTitle());
        s.setCity(body.getCity());
        s.setCover(body.getCover() == null ? "https://picsum.photos/seed/share" + System.currentTimeMillis() + "/600/400" : body.getCover());
        s.setContent(body.getContent());
        s.setLikeCount(0);
        s.setViewCount(0);
        s.setStatus(1);
        s.setAuditStatus(1);
        travelShareMapper.insert(s);
        searchIndexService.indexShare(s);
        return Result.success(s);
    }

    @GetMapping("/share/mine")
    public Result<List<TravelShare>> myShares() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(travelShareMapper.selectList(
                new QueryWrapper<TravelShare>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }

    @DeleteMapping("/share/{id}")
    public Result<Void> deleteShare(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        TravelShare s = travelShareMapper.selectById(id);
        if (s == null || !s.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        travelShareMapper.deleteById(id);
        searchIndexService.removeDocument("SHARE", id);
        return Result.success();
    }

    // ---------- Route plan ----------
    @PostMapping("/plan/save")
    public Result<RoutePlan> savePlan(@RequestBody RoutePlan body) {
        SysUser me = CurrentUserHolder.require();
        if (body.getTitle() == null) throw new BusinessException(ErrorCode.VAL_003, "标题必填");
        if (body.getId() != null) {
            RoutePlan db = routePlanMapper.selectById(body.getId());
            if (db == null || !db.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
            db.setTitle(body.getTitle());
            db.setCity(body.getCity());
            db.setStartDate(body.getStartDate());
            db.setEndDate(body.getEndDate());
            db.setBudget(body.getBudget());
            db.setDetail(body.getDetail());
            db.setStatus(body.getStatus() == null ? "DRAFT" : body.getStatus());
            routePlanMapper.updateById(db);
            return Result.success(db);
        }
        RoutePlan p = new RoutePlan();
        p.setUserId(me.getId());
        p.setTitle(body.getTitle());
        p.setCity(body.getCity());
        p.setStartDate(body.getStartDate());
        p.setEndDate(body.getEndDate());
        p.setBudget(body.getBudget());
        p.setDetail(body.getDetail());
        p.setStatus(body.getStatus() == null ? "DRAFT" : body.getStatus());
        p.setSource(body.getSource() == null ? "MANUAL" : body.getSource());
        p.setAuditStatus("AI".equals(p.getSource()) ? 0 : 1);
        routePlanMapper.insert(p);
        return Result.success(p);
    }

    @GetMapping("/plan/list")
    public Result<List<RoutePlan>> myPlans() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(routePlanMapper.selectList(
                new QueryWrapper<RoutePlan>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }

    @DeleteMapping("/plan/{id}")
    public Result<Void> deletePlan(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        RoutePlan p = routePlanMapper.selectById(id);
        if (p == null || !p.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        routePlanMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/plan/{id}/calendar")
    public void exportCalendar(@PathVariable Long id, HttpServletResponse response) throws Exception {
        SysUser me = CurrentUserHolder.require();
        RoutePlan plan = routePlanMapper.selectById(id);
        if (plan == null || !plan.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        String ics = tripCalendarService.generateIcs(plan);
        response.setContentType("text/calendar;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"trip-" + id + ".ics\"");
        response.getWriter().write(ics);
        response.getWriter().flush();
    }

    @PostMapping("/plan/{id}/reminder")
    public Result<Map<String, Object>> toggleReminder(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        RoutePlan plan = routePlanMapper.selectById(id);
        if (plan == null || !plan.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        boolean enabled = Boolean.TRUE.equals(body.get("enabled"));
        if (enabled) {
            tripCalendarService.createReminders(id, me.getId());
        } else {
            tripCalendarService.cancelReminders(id, me.getId());
        }
        Map<String, Object> result = new HashMap<>();
        result.put("enabled", enabled);
        return Result.success(result);
    }

    @GetMapping("/plan/{id}/reminder/status")
    public Result<Map<String, Object>> reminderStatus(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        RoutePlan plan = routePlanMapper.selectById(id);
        if (plan == null || !plan.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        Map<String, Object> result = new HashMap<>();
        result.put("enabled", tripCalendarService.hasActiveReminders(id, me.getId()));
        return Result.success(result);
    }

    @PostMapping("/share/like/{id}")
    public Result<Void> likeShare(@PathVariable Long id) {
        TravelShare s = travelShareMapper.selectById(id);
        if (s != null) {
            s.setLikeCount((s.getLikeCount() == null ? 0 : s.getLikeCount()) + 1);
            travelShareMapper.updateById(s);
        }
        return Result.success();
    }

    // ---------- Travel note (publish) ----------
    @PostMapping("/note/publish")
    public Result<TravelNote> publishNote(@RequestBody TravelNote body) {
        SysUser me = CurrentUserHolder.require();
        if (body.getTitle() == null || body.getTitle().isEmpty()) throw new BusinessException(ErrorCode.VAL_003, "标题必填");
        TravelNote n = new TravelNote();
        n.setUserId(me.getId());
        n.setTitle(body.getTitle());
        n.setCity(body.getCity());
        n.setCover(body.getCover() == null || body.getCover().isEmpty()
                ? "https://picsum.photos/seed/note" + System.currentTimeMillis() + "/600/400" : body.getCover());
        n.setContent(body.getContent());
        n.setLikeCount(0);
        n.setViewCount(0);
        n.setStatus(1);
        n.setAuditStatus(0);
        travelNoteMapper.insert(n);
        searchIndexService.indexNote(n);
        return Result.success(n);
    }

    @GetMapping("/note/list")
    public Result<List<TravelNote>> myNotes() {
        SysUser me = CurrentUserHolder.require();
        return Result.success(travelNoteMapper.selectList(
                new QueryWrapper<TravelNote>().eq("user_id", me.getId()).orderByDesc("create_time")));
    }

    @DeleteMapping("/note/{id}")
    public Result<Void> deleteNote(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        TravelNote n = travelNoteMapper.selectById(id);
        if (n == null || !n.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_002, "无权操作");
        travelNoteMapper.deleteById(id);
        searchIndexService.removeDocument("NOTE", id);
        return Result.success();
    }

    @PostMapping("/note/like/{id}")
    public Result<Void> likeNote(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        TravelNote n = travelNoteMapper.selectById(id);
        if (n == null) throw new BusinessException(ErrorCode.RES_001, "游记不存在");
        Long count = noteLikeMapper.selectCount(
                new QueryWrapper<NoteLike>().eq("note_id", id).eq("user_id", me.getId()));
        if (count > 0) throw new BusinessException(ErrorCode.VAL_001, "您已点赞过该游记");
        NoteLike like = new NoteLike();
        like.setNoteId(id);
        like.setUserId(me.getId());
        noteLikeMapper.insert(like);
        n.setLikeCount((n.getLikeCount() == null ? 0 : n.getLikeCount()) + 1);
        travelNoteMapper.updateById(n);
        return Result.success();
    }

    // ---------- Scenic comment ----------
    @PostMapping("/comment/scenic")
    public Result<ScenicComment> postComment(@RequestBody ScenicComment body) {
        SysUser me = CurrentUserHolder.require();
        if (body.getScenicId() == null) throw new BusinessException(ErrorCode.VAL_001, "景点ID必填");
        if (body.getRating() == null || body.getRating() < 1 || body.getRating() > 5) {
            throw new BusinessException(ErrorCode.VAL_001, "评分需在1-5之间");
        }
        if (body.getContent() == null || body.getContent().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_002, "评论内容不能为空");
        }
        ScenicSpot s = scenicSpotMapper.selectById(body.getScenicId());
        if (s == null) throw new BusinessException(ErrorCode.RES_002, "景点不存在");
        Long existing = scenicCommentMapper.selectCount(
                new QueryWrapper<ScenicComment>().eq("scenic_id", body.getScenicId()).eq("user_id", me.getId()));
        if (existing > 0) throw new BusinessException(ErrorCode.VAL_001, "您已评论过该景点，不能重复评论");
        ScenicComment c = new ScenicComment();
        c.setUserId(me.getId());
        c.setScenicId(body.getScenicId());
        c.setRating(body.getRating());
        c.setContent(body.getContent().trim());
        scenicCommentMapper.insert(c);
        searchIndexService.indexComment(c);
        // Notify other commenters on the same scenic spot
        List<ScenicComment> others = scenicCommentMapper.selectList(
                new QueryWrapper<ScenicComment>().eq("scenic_id", body.getScenicId())
                        .ne("user_id", me.getId()).select("DISTINCT user_id"));
        for (ScenicComment other : others) {
            notificationService.send(other.getUserId(), "COMMENT_REPLY", "景点有新评论",
                    me.getNickname() + " 也评论了景点「" + s.getName() + "」", c.getId(), "SCENIC_COMMENT");
        }
        c.setNickname(me.getNickname());
        c.setUsername(me.getUsername());
        c.setAvatar(me.getAvatar());
        return Result.success(c);
    }

    @PutMapping("/comment/scenic/{id}")
    public Result<ScenicComment> updateComment(@PathVariable Long id, @RequestBody ScenicComment body) {
        SysUser me = CurrentUserHolder.require();
        ScenicComment c = scenicCommentMapper.selectById(id);
        if (c == null) throw new BusinessException(ErrorCode.RES_001, "评论不存在");
        if (!c.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_003, "只能修改自己的评论");
        if (body.getContent() != null && !body.getContent().trim().isEmpty()) {
            c.setContent(body.getContent().trim());
        }
        if (body.getRating() != null && body.getRating() >= 1 && body.getRating() <= 5) {
            c.setRating(body.getRating());
        }
        scenicCommentMapper.updateById(c);
        searchIndexService.indexComment(c);
        return Result.success(c);
    }

    @DeleteMapping("/comment/scenic/{id}")
    public Result<Void> deleteComment(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        ScenicComment c = scenicCommentMapper.selectById(id);
        if (c == null) throw new BusinessException(ErrorCode.RES_001, "评论不存在");
        if (!c.getUserId().equals(me.getId())) throw new BusinessException(ErrorCode.AUTH_003, "只能删除自己的评论");
        scenicCommentMapper.deleteById(id);
        searchIndexService.removeDocument("COMMENT", id);
        return Result.success();
    }

    // ---------- Note comment ----------
    @PostMapping("/comment/note")
    public Result<NoteComment> postNoteComment(@RequestBody NoteComment body) {
        SysUser me = CurrentUserHolder.require();
        if (body.getNoteId() == null) throw new BusinessException(ErrorCode.VAL_001, "游记ID必填");
        if (body.getContent() == null || body.getContent().trim().isEmpty()) {
            throw new BusinessException(ErrorCode.VAL_002, "评论内容不能为空");
        }
        TravelNote note = travelNoteMapper.selectById(body.getNoteId());
        if (note == null) throw new BusinessException(ErrorCode.RES_001, "游记不存在");

        NoteComment c = new NoteComment();
        c.setNoteId(body.getNoteId());
        c.setUserId(me.getId());
        c.setContent(body.getContent().trim());
        c.setParentId(body.getParentId());
        c.setReplyToUserId(body.getReplyToUserId());
        c.setDeleted(0);
        noteCommentMapper.insert(c);

        if (body.getReplyToUserId() != null && !body.getReplyToUserId().equals(me.getId())) {
            notificationService.send(body.getReplyToUserId(), "COMMENT_REPLY", "游记评论被回复",
                    me.getNickname() + " 回复了您在游记「" + note.getTitle() + "」中的评论",
                    c.getId(), "NOTE_COMMENT");
        } else if (!note.getUserId().equals(me.getId())) {
            notificationService.send(note.getUserId(), "COMMENT_REPLY", "游记收到新评论",
                    me.getNickname() + " 评论了您的游记「" + note.getTitle() + "」",
                    c.getId(), "NOTE_COMMENT");
        }

        c.setNickname(me.getNickname());
        return Result.success(c);
    }

    @GetMapping("/comment/note/{noteId}")
    public Result<Page<NoteComment>> noteComments(@PathVariable Long noteId,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "20") long size) {
        Page<NoteComment> p = noteCommentMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<NoteComment>().eq("note_id", noteId).orderByDesc("create_time"));
        for (NoteComment nc : p.getRecords()) {
            SysUser u = userMapper.selectById(nc.getUserId());
            if (u != null) {
                nc.setNickname(u.getNickname());
                nc.setAvatar(u.getAvatar());
            }
            if (nc.getReplyToUserId() != null) {
                SysUser ru = userMapper.selectById(nc.getReplyToUserId());
                if (ru != null) nc.setReplyToNickname(ru.getNickname());
            }
        }
        return Result.success(p);
    }
}
