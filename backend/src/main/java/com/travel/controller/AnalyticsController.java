package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/admin/analytics")
public class AnalyticsController {

    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private ScenicCommentMapper scenicCommentMapper;
    @Autowired private FavoriteMapper favoriteMapper;
    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private RoutePlanMapper routePlanMapper;
    @Autowired private PlanningRoomMapper planningRoomMapper;
    @Autowired private WhiteboardItemMapper whiteboardItemMapper;
    @Autowired private PlanningRoomMemberMapper planningRoomMemberMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;
    @Autowired private RouteOptimizationLogMapper routeOptimizationLogMapper;
    @Autowired private UserBehaviorLogMapper behaviorLogMapper;
    @Autowired private UserProfileTagMapper profileTagMapper;
    @Autowired private RecommendationFeedbackMapper feedbackMapper;
    @Autowired private RecommendationCacheMapper cacheMapper;

    @GetMapping("/scenic-heat")
    public Result<Map<String, Object>> scenicHeat(
            @RequestParam(defaultValue = "month") String period,
            @RequestParam(required = false) String city) {
        LocalDateTime start = calcStart(period);

        List<ScenicSpot> allScenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1));

        if (city != null && !city.isEmpty()) {
            allScenics = allScenics.stream()
                    .filter(s -> city.equals(s.getCity()))
                    .collect(Collectors.toList());
        }

        List<TicketOrder> orders = ticketOrderMapper.selectList(
                new QueryWrapper<TicketOrder>().ge("create_time", start));
        List<ScenicComment> comments = scenicCommentMapper.selectList(
                new QueryWrapper<ScenicComment>().ge("create_time", start));
        List<Favorite> favorites = favoriteMapper.selectList(
                new QueryWrapper<Favorite>().eq("target_type", "scenic").ge("create_time", start));

        Map<Long, Long> orderCount = orders.stream()
                .collect(Collectors.groupingBy(TicketOrder::getScenicId, Collectors.counting()));
        Map<Long, Long> commentCount = comments.stream()
                .collect(Collectors.groupingBy(ScenicComment::getScenicId, Collectors.counting()));
        Map<Long, Long> favoriteCount = favorites.stream()
                .collect(Collectors.groupingBy(Favorite::getTargetId, Collectors.counting()));

        List<Map<String, Object>> ranking = new ArrayList<>();
        for (ScenicSpot s : allScenics) {
            long oc = orderCount.getOrDefault(s.getId(), 0L);
            long cc = commentCount.getOrDefault(s.getId(), 0L);
            long fc = favoriteCount.getOrDefault(s.getId(), 0L);
            double heat = oc * 5 + cc * 3 + fc * 2;
            if (heat > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("scenicId", s.getId());
                item.put("scenicName", s.getName());
                item.put("city", s.getCity());
                item.put("orderCount", oc);
                item.put("commentCount", cc);
                item.put("favoriteCount", fc);
                item.put("heat", heat);
                ranking.add(item);
            }
        }
        ranking.sort((a, b) -> Double.compare((double) b.get("heat"), (double) a.get("heat")));
        if (ranking.size() > 20) ranking = ranking.subList(0, 20);

        // city aggregation for top-level view
        Map<String, Double> cityHeat = new LinkedHashMap<>();
        for (Map<String, Object> item : ranking) {
            String c = (String) item.get("city");
            if (c != null) {
                cityHeat.merge(c, (double) item.get("heat"), Double::sum);
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("ranking", ranking);
        result.put("cityHeat", cityHeat);
        return Result.success(result);
    }

    @GetMapping("/user-funnel")
    public Result<Map<String, Object>> userFunnel(@RequestParam(defaultValue = "month") String period) {
        LocalDateTime start = calcStart(period);

        // homepage visits: approximate using scenic_spot total view_count growth
        // Since we don't have a page_view table, use scenic view_count sum as proxy for detail views
        List<ScenicSpot> scenics = scenicSpotMapper.selectList(null);
        long totalDetailViews = scenics.stream()
                .mapToLong(s -> s.getViewCount() != null ? s.getViewCount() : 0)
                .sum();

        long ticketOrders = ticketOrderMapper.selectCount(
                new QueryWrapper<TicketOrder>().ge("create_time", start));
        long hotelOrders = hotelOrderMapper.selectCount(
                new QueryWrapper<HotelOrder>().ge("create_time", start));
        long totalOrders = ticketOrders + hotelOrders;

        long completedTickets = ticketOrderMapper.selectCount(
                new QueryWrapper<TicketOrder>().ge("create_time", start).eq("status", "USED"));
        long completedHotels = hotelOrderMapper.selectCount(
                new QueryWrapper<HotelOrder>().ge("create_time", start).eq("status", "PAID"));
        long completedOrders = completedTickets + completedHotels;

        // Estimate homepage visits as 3x detail views (typical ratio)
        long homepageVisits = Math.max(totalDetailViews * 3, totalOrders);

        Map<String, Object> funnel = new LinkedHashMap<>();
        funnel.put("homepageVisits", homepageVisits);
        funnel.put("detailViews", totalDetailViews);
        funnel.put("placeOrders", totalOrders);
        funnel.put("completedOrders", completedOrders);

        return Result.success(funnel);
    }

    @GetMapping("/ai-plan-stats")
    public Result<Map<String, Object>> aiPlanStats(@RequestParam(defaultValue = "month") String period) {
        LocalDateTime start = calcStart(period);

        long aiPlans = routePlanMapper.selectCount(
                new QueryWrapper<RoutePlan>().eq("source", "AI").ge("create_time", start));
        long manualPlans = routePlanMapper.selectCount(
                new QueryWrapper<RoutePlan>().eq("source", "MANUAL").ge("create_time", start));
        long totalPlans = aiPlans + manualPlans;

        double aiUsageRate = totalPlans > 0 ?
                BigDecimal.valueOf(aiPlans * 100.0 / totalPlans).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;

        // AI plan saved (CONFIRMED) count as satisfaction proxy
        long aiConfirmed = routePlanMapper.selectCount(
                new QueryWrapper<RoutePlan>().eq("source", "AI").eq("status", "CONFIRMED").ge("create_time", start));
        double aiSatisfactionRate = aiPlans > 0 ?
                BigDecimal.valueOf(aiConfirmed * 100.0 / aiPlans).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;

        // Budget overrun: plans where actual spending might exceed budget
        // Approximate by checking orders total vs plan budget for users with AI plans
        List<RoutePlan> aiPlanList = routePlanMapper.selectList(
                new QueryWrapper<RoutePlan>().eq("source", "AI").ge("create_time", start).isNotNull("budget"));
        long overBudget = 0;
        for (RoutePlan plan : aiPlanList) {
            if (plan.getBudget() != null && plan.getBudget().compareTo(BigDecimal.ZERO) > 0 && plan.getUserId() != null) {
                BigDecimal ticketSpend = ticketOrderMapper.selectList(
                        new QueryWrapper<TicketOrder>().eq("user_id", plan.getUserId()).ge("create_time", start))
                        .stream()
                        .map(o -> o.getTotalPrice() != null ? o.getTotalPrice() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal hotelSpend = hotelOrderMapper.selectList(
                        new QueryWrapper<HotelOrder>().eq("user_id", plan.getUserId()).ge("create_time", start))
                        .stream()
                        .map(o -> o.getTotalPrice() != null ? o.getTotalPrice() : BigDecimal.ZERO)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (ticketSpend.add(hotelSpend).compareTo(plan.getBudget()) > 0) {
                    overBudget++;
                }
            }
        }
        double budgetOverrunRate = aiPlanList.size() > 0 ?
                BigDecimal.valueOf(overBudget * 100.0 / aiPlanList.size()).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;

        Map<String, Object> result = new HashMap<>();
        result.put("aiPlans", aiPlans);
        result.put("manualPlans", manualPlans);
        result.put("totalPlans", totalPlans);
        result.put("aiUsageRate", aiUsageRate);
        result.put("aiSatisfactionRate", aiSatisfactionRate);
        result.put("budgetOverrunRate", budgetOverrunRate);

        return Result.success(result);
    }

    @GetMapping("/whiteboard-activity")
    public Result<Map<String, Object>> whiteboardActivity(@RequestParam(defaultValue = "month") String period) {
        LocalDateTime start = calcStart(period);

        long activeRooms = planningRoomMapper.selectCount(
                new QueryWrapper<PlanningRoom>().eq("status", "ACTIVE"));

        long totalMembers = planningRoomMemberMapper.selectCount(null);

        List<WhiteboardItem> items = whiteboardItemMapper.selectList(
                new QueryWrapper<WhiteboardItem>().ge("create_time", start));
        long totalOps = items.size();

        // Per-person operation frequency
        Map<Long, Long> opsPerUser = items.stream()
                .filter(i -> i.getAddedBy() != null)
                .collect(Collectors.groupingBy(WhiteboardItem::getAddedBy, Collectors.counting()));
        double avgOpsPerUser = opsPerUser.isEmpty() ? 0 :
                BigDecimal.valueOf(opsPerUser.values().stream().mapToLong(Long::longValue).average().orElse(0))
                        .setScale(1, RoundingMode.HALF_UP).doubleValue();

        // Daily activity trend
        Map<String, Long> dailyOps = items.stream()
                .filter(i -> i.getCreateTime() != null)
                .collect(Collectors.groupingBy(
                        i -> i.getCreateTime().toLocalDate().toString(),
                        TreeMap::new,
                        Collectors.counting()));

        Map<String, Object> result = new HashMap<>();
        result.put("activeRooms", activeRooms);
        result.put("totalMembers", totalMembers);
        result.put("totalOperations", totalOps);
        result.put("avgOpsPerUser", avgOpsPerUser);
        result.put("dailyTrend", dailyOps);

        return Result.success(result);
    }

    @GetMapping("/route-heatmap")
    public Result<Map<String, Object>> routeHeatmap(@RequestParam(defaultValue = "month") String period) {
        LocalDateTime start = calcStart(period);

        List<RouteOptimizationLog> logs = routeOptimizationLogMapper.selectList(
                new QueryWrapper<RouteOptimizationLog>().ge("create_time", start));

        // Count frequency of each spot appearing in optimized routes
        Map<Long, Integer> spotFrequency = new HashMap<>();
        Map<String, Integer> cityFrequency = new HashMap<>();
        for (RouteOptimizationLog log : logs) {
            if (log.getSpotIds() != null) {
                for (String idStr : log.getSpotIds().split(",")) {
                    try {
                        spotFrequency.merge(Long.parseLong(idStr.trim()), 1, Integer::sum);
                    } catch (NumberFormatException ignored) {}
                }
            }
            if (log.getCity() != null) {
                cityFrequency.merge(log.getCity(), 1, Integer::sum);
            }
        }

        // Get spot details with coordinates for heatmap
        List<Map<String, Object>> heatPoints = new ArrayList<>();
        if (!spotFrequency.isEmpty()) {
            List<ScenicSpot> spots = scenicSpotMapper.selectBatchIds(spotFrequency.keySet());
            for (ScenicSpot spot : spots) {
                if (spot.getLatitude() != null && spot.getLongitude() != null) {
                    Map<String, Object> point = new HashMap<>();
                    point.put("spotId", spot.getId());
                    point.put("name", spot.getName());
                    point.put("city", spot.getCity());
                    point.put("latitude", spot.getLatitude());
                    point.put("longitude", spot.getLongitude());
                    point.put("count", spotFrequency.getOrDefault(spot.getId(), 0));
                    heatPoints.add(point);
                }
            }
        }
        heatPoints.sort((a, b) -> (int) b.get("count") - (int) a.get("count"));

        // Popular route segments
        Map<String, Integer> segmentFrequency = new HashMap<>();
        for (RouteOptimizationLog log : logs) {
            if (log.getOptimizedOrder() != null) {
                String[] ids = log.getOptimizedOrder().split(",");
                for (int i = 0; i < ids.length - 1; i++) {
                    String seg = ids[i].trim() + "->" + ids[i + 1].trim();
                    segmentFrequency.merge(seg, 1, Integer::sum);
                }
            }
        }

        List<Map<String, Object>> popularSegments = segmentFrequency.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(10)
                .map(e -> {
                    Map<String, Object> seg = new HashMap<>();
                    seg.put("segment", e.getKey());
                    seg.put("count", e.getValue());
                    return seg;
                })
                .collect(Collectors.toList());

        Map<String, Object> result = new HashMap<>();
        result.put("heatPoints", heatPoints);
        result.put("cityFrequency", cityFrequency);
        result.put("popularSegments", popularSegments);
        result.put("totalOptimizations", logs.size());

        return Result.success(result);
    }

    private LocalDateTime calcStart(String period) {
        LocalDate today = LocalDate.now();
        switch (period) {
            case "day":
                return today.atStartOfDay();
            case "week":
                return today.minusWeeks(1).atStartOfDay();
            case "month":
            default:
                return today.minusMonths(1).atStartOfDay();
        }
    }

    @GetMapping("/recommend-stats")
    public Result<Map<String, Object>> recommendStats(@RequestParam(defaultValue = "month") String period) {
        LocalDateTime start = calcStart(period);

        long totalBehaviors = behaviorLogMapper.selectCount(
                new QueryWrapper<UserBehaviorLog>().ge("create_time", start));
        long viewCount = behaviorLogMapper.selectCount(
                new QueryWrapper<UserBehaviorLog>().eq("action_type", "VIEW").ge("create_time", start));
        long favoriteCount = behaviorLogMapper.selectCount(
                new QueryWrapper<UserBehaviorLog>().eq("action_type", "FAVORITE").ge("create_time", start));
        long orderCount = behaviorLogMapper.selectCount(
                new QueryWrapper<UserBehaviorLog>().eq("action_type", "ORDER").ge("create_time", start));
        long dislikeCount = feedbackMapper.selectCount(
                new QueryWrapper<RecommendationFeedback>().ge("create_time", start));

        double clickRate = totalBehaviors > 0 ?
                BigDecimal.valueOf(viewCount * 100.0 / totalBehaviors).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;
        double conversionRate = viewCount > 0 ?
                BigDecimal.valueOf(orderCount * 100.0 / viewCount).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;
        double favoriteRate = viewCount > 0 ?
                BigDecimal.valueOf(favoriteCount * 100.0 / viewCount).setScale(1, RoundingMode.HALF_UP).doubleValue() : 0;

        long cachedRecs = cacheMapper.selectCount(
                new QueryWrapper<RecommendationCache>().ge("create_time", start));

        List<UserBehaviorLog> logs = behaviorLogMapper.selectList(
                new QueryWrapper<UserBehaviorLog>().ge("create_time", start));
        Map<String, Long> dailyViews = logs.stream()
                .filter(l -> l.getCreateTime() != null && "VIEW".equals(l.getActionType()))
                .collect(Collectors.groupingBy(
                        l -> l.getCreateTime().toLocalDate().toString(),
                        TreeMap::new,
                        Collectors.counting()));
        Map<String, Long> dailyOrders = logs.stream()
                .filter(l -> l.getCreateTime() != null && "ORDER".equals(l.getActionType()))
                .collect(Collectors.groupingBy(
                        l -> l.getCreateTime().toLocalDate().toString(),
                        TreeMap::new,
                        Collectors.counting()));

        Map<String, Object> result = new HashMap<>();
        result.put("totalBehaviors", totalBehaviors);
        result.put("viewCount", viewCount);
        result.put("favoriteCount", favoriteCount);
        result.put("orderCount", orderCount);
        result.put("dislikeCount", dislikeCount);
        result.put("clickRate", clickRate);
        result.put("conversionRate", conversionRate);
        result.put("favoriteRate", favoriteRate);
        result.put("cachedRecommendations", cachedRecs);
        result.put("dailyViews", dailyViews);
        result.put("dailyOrders", dailyOrders);

        return Result.success(result);
    }

    @GetMapping("/user-profiles")
    public Result<Map<String, Object>> userProfiles() {
        List<UserProfileTag> profiles = profileTagMapper.selectList(null);

        Map<String, Integer> budgetDist = new HashMap<>();
        Map<String, Integer> styleDist = new HashMap<>();
        Map<String, Integer> cityDist = new HashMap<>();

        com.fasterxml.jackson.databind.ObjectMapper om = new com.fasterxml.jackson.databind.ObjectMapper();

        for (UserProfileTag p : profiles) {
            budgetDist.merge(p.getBudgetLevel() != null ? p.getBudgetLevel() : "UNKNOWN", 1, Integer::sum);
            styleDist.merge(p.getTravelStyle() != null ? p.getTravelStyle() : "未知", 1, Integer::sum);

            if (p.getCityPreference() != null && !p.getCityPreference().isEmpty()) {
                try {
                    Map<String, Double> cities = om.readValue(p.getCityPreference(),
                            new com.fasterxml.jackson.core.type.TypeReference<Map<String, Double>>() {});
                    for (Map.Entry<String, Double> entry : cities.entrySet()) {
                        if (entry.getValue() > 0.3) {
                            cityDist.merge(entry.getKey(), 1, Integer::sum);
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalProfiles", profiles.size());
        result.put("budgetDistribution", budgetDist);
        result.put("styleDistribution", styleDist);
        result.put("cityDistribution", cityDist);

        return Result.success(result);
    }
}
