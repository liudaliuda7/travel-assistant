package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private RoutePlanMapper routePlanMapper;

    private static final String[] CITIES = {"北京", "杭州", "上海", "三亚", "黄山", "张家界", "昆明", "上饶"};
    private static final String[] GREETINGS = {"你好", "hi", "hello", "在吗", "您好"};
    private static final String[] SCENIC_KW = {"景点", "景区", "玩", "好玩", "推荐", "去哪"};
    private static final String[] HOTEL_KW = {"酒店", "住宿", "民宿", "宾馆", "住"};
    private static final String[] ROUTE_KW = {"路线", "行程", "线路", "几日游", "几天", "攻略"};
    private static final String[] FOOD_KW = {"美食", "吃", "小吃", "特色菜"};
    private static final String[] HELP_KW = {"帮助", "怎么用", "能做什么", "功能"};

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@RequestBody Map<String, String> body) {
        String q = body == null ? "" : body.getOrDefault("message", "").trim();
        Map<String, Object> resp = new LinkedHashMap<>();
        if (q.isEmpty()) {
            resp.put("type", "text");
            resp.put("reply", "请告诉我你想去哪儿、想吃什么或者需要什么样的行程~");
            return Result.success(resp);
        }
        String city = matchCity(q);
        // Greetings
        if (containsAny(q, GREETINGS) && q.length() < 8) {
            resp.put("type", "text");
            resp.put("reply", "你好呀！我是你的智能旅游小助手 🤖。你可以问我「北京有什么景点？」「推荐三亚的酒店」「来一份5日游攻略」「张家界有什么好吃的？」");
            return Result.success(resp);
        }
        // Help
        if (containsAny(q, HELP_KW)) {
            resp.put("type", "text");
            resp.put("reply", "我能根据你的关键词推荐景点 / 酒店 / 路线 / 美食。试试：「推荐杭州景点」、「上海酒店」、「云南行程」、「北京美食」。");
            return Result.success(resp);
        }

        // Scenic
        if (containsAny(q, SCENIC_KW)) {
            QueryWrapper<ScenicSpot> w = new QueryWrapper<>();
            w.eq("status", 1);
            if (city != null) w.eq("city", city);
            w.orderByDesc("rating").last("limit 5");
            List<ScenicSpot> list = scenicSpotMapper.selectList(w);
            resp.put("type", "scenic");
            resp.put("reply", buildIntro("景点", city, list.size()));
            resp.put("items", list);
            return Result.success(resp);
        }
        // Hotel
        if (containsAny(q, HOTEL_KW)) {
            QueryWrapper<Hotel> w = new QueryWrapper<>();
            w.eq("status", 1);
            if (city != null) w.eq("city", city);
            w.orderByDesc("rating").last("limit 5");
            List<Hotel> list = hotelMapper.selectList(w);
            resp.put("type", "hotel");
            resp.put("reply", buildIntro("酒店", city, list.size()));
            resp.put("items", list);
            return Result.success(resp);
        }
        // Route
        if (containsAny(q, ROUTE_KW)) {
            QueryWrapper<TravelRoute> w = new QueryWrapper<>();
            w.eq("status", 1);
            if (city != null) w.eq("city", city);
            w.orderByDesc("rating").last("limit 5");
            List<TravelRoute> list = travelRouteMapper.selectList(w);
            resp.put("type", "route");
            resp.put("reply", buildIntro("旅游路线", city, list.size()));
            resp.put("items", list);
            return Result.success(resp);
        }
        // Food
        if (containsAny(q, FOOD_KW)) {
            QueryWrapper<LocalFood> w = new QueryWrapper<>();
            w.eq("status", 1);
            if (city != null) w.eq("city", city);
            w.last("limit 5");
            List<LocalFood> list = localFoodMapper.selectList(w);
            resp.put("type", "food");
            resp.put("reply", buildIntro("地方美食", city, list.size()));
            resp.put("items", list);
            return Result.success(resp);
        }
        // Pure city query → multi-block
        if (city != null) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("scenics", scenicSpotMapper.selectList(new QueryWrapper<ScenicSpot>().eq("status", 1).eq("city", city).orderByDesc("rating").last("limit 3")));
            data.put("hotels", hotelMapper.selectList(new QueryWrapper<Hotel>().eq("status", 1).eq("city", city).orderByDesc("rating").last("limit 3")));
            data.put("foods", localFoodMapper.selectList(new QueryWrapper<LocalFood>().eq("status", 1).eq("city", city).last("limit 3")));
            resp.put("type", "city");
            resp.put("city", city);
            resp.put("reply", "为你整理了" + city + "的景点 / 酒店 / 美食推荐：");
            resp.put("data", data);
            return Result.success(resp);
        }
        resp.put("type", "text");
        resp.put("reply", "我没太懂你的问题，可以试试：「北京景点推荐」、「三亚酒店」、「云南路线」、「杭州美食」。");
        return Result.success(resp);
    }

    @PostMapping("/generate-plan")
    public Result<Map<String, Object>> generatePlan(@RequestBody Map<String, Object> body) {
        String city = body.get("city") == null ? "" : String.valueOf(body.get("city")).trim();
        int days = body.get("days") == null ? 3 : Integer.parseInt(String.valueOf(body.get("days")));
        BigDecimal budget = body.get("budget") == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(body.get("budget")));

        if (city.isEmpty()) {
            return Result.success(Map.of("error", "请输入目的地城市"));
        }
        if (days < 1 || days > 10) days = 3;

        List<ScenicSpot> scenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1).eq("city", city).orderByDesc("rating"));
        List<LocalFood> foods = localFoodMapper.selectList(
                new QueryWrapper<LocalFood>().eq("status", 1).eq("city", city));
        List<Hotel> hotels = hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1).eq("city", city).orderByDesc("rating"));

        if (scenics.isEmpty() && foods.isEmpty() && hotels.isEmpty()) {
            return Result.success(Map.of("error", "暂无" + city + "的数据，无法生成行程"));
        }

        List<Map<String, Object>> itinerary = new ArrayList<>();
        BigDecimal totalCost = BigDecimal.ZERO;

        for (int d = 0; d < days; d++) {
            Map<String, Object> dayPlan = new LinkedHashMap<>();
            dayPlan.put("day", d + 1);

            // Morning: scenic
            if (!scenics.isEmpty()) {
                ScenicSpot s = scenics.get(d % scenics.size());
                Map<String, Object> morning = new LinkedHashMap<>();
                morning.put("id", s.getId());
                morning.put("name", s.getName());
                morning.put("cover", s.getCover());
                morning.put("ticketPrice", s.getTicketPrice());
                morning.put("rating", s.getRating());
                morning.put("level", s.getLevel());
                dayPlan.put("morning", morning);
                if (s.getTicketPrice() != null) totalCost = totalCost.add(s.getTicketPrice());
            }

            // Afternoon: food
            if (!foods.isEmpty()) {
                LocalFood f = foods.get(d % foods.size());
                Map<String, Object> afternoon = new LinkedHashMap<>();
                afternoon.put("id", f.getId());
                afternoon.put("name", f.getName());
                afternoon.put("cover", f.getCover());
                afternoon.put("price", f.getPrice());
                dayPlan.put("afternoon", afternoon);
                if (f.getPrice() != null) totalCost = totalCost.add(f.getPrice());
            }

            // Evening: hotel
            if (!hotels.isEmpty()) {
                Hotel h = hotels.get(d % hotels.size());
                Map<String, Object> evening = new LinkedHashMap<>();
                evening.put("id", h.getId());
                evening.put("name", h.getName());
                evening.put("cover", h.getCover());
                evening.put("price", h.getPrice());
                evening.put("star", h.getStar());
                evening.put("rating", h.getRating());
                dayPlan.put("evening", evening);
                if (h.getPrice() != null) totalCost = totalCost.add(h.getPrice());
            }

            itinerary.add(dayPlan);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", city);
        result.put("days", days);
        result.put("budget", budget);
        result.put("totalCost", totalCost);
        result.put("itinerary", itinerary);
        return Result.success(result);
    }

    @PostMapping("/save-plan")
    public Result<RoutePlan> saveAiPlan(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        String title = body.get("title") == null ? "" : String.valueOf(body.get("title")).trim();
        String city = body.get("city") == null ? "" : String.valueOf(body.get("city")).trim();
        int days = body.get("days") == null ? 3 : Integer.parseInt(String.valueOf(body.get("days")));
        BigDecimal budget = body.get("budget") == null ? BigDecimal.ZERO : new BigDecimal(String.valueOf(body.get("budget")));
        String detail = body.get("detail") == null ? "" : String.valueOf(body.get("detail"));

        if (title.isEmpty()) title = city + days + "日智能行程";

        RoutePlan plan = new RoutePlan();
        plan.setUserId(me.getId());
        plan.setTitle(title);
        plan.setCity(city);
        plan.setStartDate(LocalDate.now());
        plan.setEndDate(LocalDate.now().plusDays(days));
        plan.setBudget(budget);
        plan.setDetail(detail);
        plan.setStatus("DRAFT");
        plan.setSource("AI");
        plan.setAuditStatus(0);
        routePlanMapper.insert(plan);
        return Result.success(plan);
    }

    private String buildIntro(String label, String city, int n) {
        if (n == 0) return "暂时没有找到合适的" + (city == null ? "" : (city + "的")) + label + "～";
        if (city != null) return "为你推荐 " + city + " 的 " + label + " " + n + " 条：";
        return "为你推荐人气" + label + " " + n + " 条：";
    }

    private static boolean containsAny(String q, String[] kws) {
        for (String k : kws) if (q.contains(k)) return true;
        return false;
    }

    private static String matchCity(String q) {
        for (String c : CITIES) if (q.contains(c)) return c;
        return null;
    }
}
