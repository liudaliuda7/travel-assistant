package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.*;
import com.travel.service.RecommendationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/public")
public class PublicController {

    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private ScenicTypeMapper scenicTypeMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private FoodTypeMapper foodTypeMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private NewsMapper newsMapper;
    @Autowired private TravelShareMapper travelShareMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private TravelNoteMapper travelNoteMapper;
    @Autowired private ScenicCommentMapper scenicCommentMapper;
    @Autowired private NoteCommentMapper noteCommentMapper;
    @Autowired private RecommendationService recommendationService;

    // Scenic
    @GetMapping("/scenic/types")
    public Result<List<ScenicType>> scenicTypes() {
        return Result.success(scenicTypeMapper.selectList(new QueryWrapper<ScenicType>().orderByAsc("sort_order")));
    }

    @GetMapping("/scenic/list")
    public Result<Page<ScenicSpot>> scenicList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "12") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long typeId,
                                               @RequestParam(required = false) String city) {
        QueryWrapper<ScenicSpot> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (typeId != null) w.eq("type_id", typeId);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        w.orderByDesc("create_time");
        Page<ScenicSpot> p = scenicSpotMapper.selectPage(new Page<>(page, size), w);
        attachScenicTypeName(p.getRecords());
        return Result.success(p);
    }

    @GetMapping("/scenic/{id}")
    public Result<ScenicSpot> scenicDetail(@PathVariable Long id) {
        ScenicSpot s = scenicSpotMapper.selectById(id);
        if (s != null) {
            s.setViewCount((s.getViewCount() == null ? 0 : s.getViewCount()) + 1);
            scenicSpotMapper.updateById(s);
            if (s.getTypeId() != null) {
                ScenicType t = scenicTypeMapper.selectById(s.getTypeId());
                if (t != null) s.setTypeName(t.getName());
            }
            try {
                SysUser me = CurrentUserHolder.get();
                if (me != null) {
                    recommendationService.recordBehavior(me.getId(), "VIEW", "SCENIC", id, s.getCity());
                }
            } catch (Exception ignored) {}
        }
        return Result.success(s);
    }

    private void attachScenicTypeName(List<ScenicSpot> list) {
        if (list == null || list.isEmpty()) return;
        List<ScenicType> types = scenicTypeMapper.selectList(null);
        Map<Long, String> m = new HashMap<>();
        for (ScenicType t : types) m.put(t.getId(), t.getName());
        for (ScenicSpot s : list) s.setTypeName(m.get(s.getTypeId()));
    }

    // Hotel
    @GetMapping("/hotel/list")
    public Result<Page<Hotel>> hotelList(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "12") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String city,
                                         @RequestParam(required = false) Integer star) {
        QueryWrapper<Hotel> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        if (star != null) w.eq("star", star);
        w.orderByDesc("create_time");
        return Result.success(hotelMapper.selectPage(new Page<>(page, size), w));
    }

    @GetMapping("/hotel/{id}")
    public Result<Hotel> hotelDetail(@PathVariable Long id) {
        Hotel h = hotelMapper.selectById(id);
        if (h != null) {
            try {
                SysUser me = CurrentUserHolder.get();
                if (me != null) {
                    recommendationService.recordBehavior(me.getId(), "VIEW", "HOTEL", id, h.getCity());
                }
            } catch (Exception ignored) {}
        }
        return Result.success(h);
    }

    // Route
    @GetMapping("/route/list")
    public Result<Page<TravelRoute>> routeList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "12") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String city) {
        QueryWrapper<TravelRoute> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        w.orderByDesc("create_time");
        return Result.success(travelRouteMapper.selectPage(new Page<>(page, size), w));
    }

    @GetMapping("/route/{id}")
    public Result<TravelRoute> routeDetail(@PathVariable Long id) {
        TravelRoute r = travelRouteMapper.selectById(id);
        if (r != null) {
            r.setViewCount((r.getViewCount() == null ? 0 : r.getViewCount()) + 1);
            travelRouteMapper.updateById(r);
        }
        return Result.success(r);
    }

    // Food
    @GetMapping("/food/types")
    public Result<List<FoodType>> foodTypes() {
        return Result.success(foodTypeMapper.selectList(null));
    }

    @GetMapping("/food/list")
    public Result<Page<LocalFood>> foodList(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "12") long size,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Long typeId,
                                            @RequestParam(required = false) String city) {
        QueryWrapper<LocalFood> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("name", keyword);
        if (typeId != null) w.eq("type_id", typeId);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        Page<LocalFood> p = localFoodMapper.selectPage(new Page<>(page, size), w);
        if (p.getRecords() != null && !p.getRecords().isEmpty()) {
            List<FoodType> types = foodTypeMapper.selectList(null);
            Map<Long, String> m = new HashMap<>();
            for (FoodType t : types) m.put(t.getId(), t.getName());
            for (LocalFood f : p.getRecords()) f.setTypeName(m.get(f.getTypeId()));
        }
        return Result.success(p);
    }

    // News
    @GetMapping("/news/list")
    public Result<Page<News>> newsList(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword) {
        QueryWrapper<News> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        w.orderByDesc("create_time");
        return Result.success(newsMapper.selectPage(new Page<>(page, size), w));
    }

    @GetMapping("/news/{id}")
    public Result<News> newsDetail(@PathVariable Long id) {
        News n = newsMapper.selectById(id);
        if (n != null) {
            n.setViewCount((n.getViewCount() == null ? 0 : n.getViewCount()) + 1);
            newsMapper.updateById(n);
        }
        return Result.success(n);
    }

    // Share (only audited)
    @GetMapping("/share/list")
    public Result<Page<TravelShare>> shareList(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String city) {
        QueryWrapper<TravelShare> w = new QueryWrapper<>();
        w.eq("status", 1).eq("audit_status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        w.orderByDesc("create_time");
        Page<TravelShare> p = travelShareMapper.selectPage(new Page<>(page, size), w);
        attachShareUser(p.getRecords());
        return Result.success(p);
    }

    @GetMapping("/share/{id}")
    public Result<TravelShare> shareDetail(@PathVariable Long id) {
        TravelShare s = travelShareMapper.selectById(id);
        if (s != null) {
            s.setViewCount((s.getViewCount() == null ? 0 : s.getViewCount()) + 1);
            travelShareMapper.updateById(s);
            if (s.getUserId() != null) {
                SysUser u = userMapper.selectById(s.getUserId());
                if (u != null) {
                    s.setUsername(u.getUsername());
                    s.setNickname(u.getNickname());
                }
            }
        }
        return Result.success(s);
    }

    private void attachShareUser(List<TravelShare> list) {
        if (list == null || list.isEmpty()) return;
        for (TravelShare s : list) {
            if (s.getUserId() != null) {
                SysUser u = userMapper.selectById(s.getUserId());
                if (u != null) {
                    s.setUsername(u.getUsername());
                    s.setNickname(u.getNickname());
                }
            }
        }
    }

    // Note (only audited)
    @GetMapping("/note/list")
    public Result<Page<TravelNote>> noteList(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) String city) {
        QueryWrapper<TravelNote> w = new QueryWrapper<>();
        w.eq("status", 1).eq("audit_status", 1);
        if (keyword != null && !keyword.isEmpty()) w.like("title", keyword);
        if (city != null && !city.isEmpty()) w.eq("city", city);
        w.orderByDesc("create_time");
        Page<TravelNote> p = travelNoteMapper.selectPage(new Page<>(page, size), w);
        attachNoteUser(p.getRecords());
        return Result.success(p);
    }

    @GetMapping("/note/{id}")
    public Result<TravelNote> noteDetail(@PathVariable Long id) {
        TravelNote n = travelNoteMapper.selectById(id);
        if (n != null) {
            n.setViewCount((n.getViewCount() == null ? 0 : n.getViewCount()) + 1);
            travelNoteMapper.updateById(n);
            if (n.getUserId() != null) {
                SysUser u = userMapper.selectById(n.getUserId());
                if (u != null) {
                    n.setUsername(u.getUsername());
                    n.setNickname(u.getNickname());
                }
            }
        }
        return Result.success(n);
    }

    @GetMapping("/note/{id}/comments")
    public Result<Page<NoteComment>> noteComments(@PathVariable Long id,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "20") long size) {
        Page<NoteComment> p = noteCommentMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<NoteComment>().eq("note_id", id).orderByDesc("create_time"));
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

    private void attachNoteUser(List<TravelNote> list) {
        if (list == null || list.isEmpty()) return;
        for (TravelNote n : list) {
            if (n.getUserId() != null) {
                SysUser u = userMapper.selectById(n.getUserId());
                if (u != null) {
                    n.setUsername(u.getUsername());
                    n.setNickname(u.getNickname());
                }
            }
        }
    }

    // Home aggregation
    @GetMapping("/home")
    public Result<Map<String, Object>> home() {
        Map<String, Object> data = new HashMap<>();
        data.put("hotScenics", scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1).orderByDesc("view_count").last("limit 6")));
        data.put("hotHotels", hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1).orderByDesc("rating").last("limit 4")));
        data.put("hotRoutes", travelRouteMapper.selectList(
                new QueryWrapper<TravelRoute>().eq("status", 1).orderByDesc("view_count").last("limit 4")));
        data.put("recentNews", newsMapper.selectList(
                new QueryWrapper<News>().eq("status", 1).orderByDesc("create_time").last("limit 4")));
        data.put("recentShares", travelShareMapper.selectList(
                new QueryWrapper<TravelShare>().eq("status", 1).eq("audit_status", 1).orderByDesc("create_time").last("limit 4")));
        data.put("hotNotes", travelNoteMapper.selectList(
                new QueryWrapper<TravelNote>().eq("status", 1).eq("audit_status", 1).orderByDesc("view_count").last("limit 4")));
        return Result.success(data);
    }

    // Comment
    @GetMapping("/scenic/{id}/comments")
    public Result<Page<ScenicComment>> scenicComments(@PathVariable Long id,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size) {
        Page<ScenicComment> p = scenicCommentMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<ScenicComment>().eq("scenic_id", id).orderByDesc("create_time"));
        for (ScenicComment c : p.getRecords()) {
            if (c.getUserId() != null) {
                SysUser u = userMapper.selectById(c.getUserId());
                if (u != null) {
                    c.setUsername(u.getUsername());
                    c.setNickname(u.getNickname());
                    c.setAvatar(u.getAvatar());
                }
            }
        }
        return Result.success(p);
    }

    @GetMapping("/scenic/{id}/comment-stats")
    public Result<Map<String, Object>> scenicCommentStats(@PathVariable Long id) {
        Long count = scenicCommentMapper.selectCount(
                new QueryWrapper<ScenicComment>().eq("scenic_id", id));
        List<ScenicComment> all = scenicCommentMapper.selectList(
                new QueryWrapper<ScenicComment>().eq("scenic_id", id).select("rating"));
        BigDecimal avg = BigDecimal.ZERO;
        if (!all.isEmpty()) {
            int sum = 0;
            for (ScenicComment c : all) sum += c.getRating();
            avg = BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(all.size()), 1, RoundingMode.HALF_UP);
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("count", count);
        stats.put("avgRating", avg);
        return Result.success(stats);
    }

    @GetMapping("/recommend/hot")
    public Result<List<Map<String, Object>>> hotRecommendations(
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(recommendationService.getHotRecommendations(limit));
    }

    @Autowired
    private com.travel.service.SocialService socialService;

    @GetMapping("/user/profile/{userId}")
    public Result<Map<String, Object>> publicUserProfile(@PathVariable Long userId) {
        SysUser me = CurrentUserHolder.get();
        Long currentUserId = me != null ? me.getId() : null;
        Map<String, Object> profile = socialService.getUserProfile(userId, currentUserId);
        if (profile == null) return Result.error("用户不存在");
        return Result.success(profile);
    }
}
