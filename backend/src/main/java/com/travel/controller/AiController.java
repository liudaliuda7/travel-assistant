package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.Result;
import com.travel.entity.Hotel;
import com.travel.entity.LocalFood;
import com.travel.entity.ScenicSpot;
import com.travel.entity.TravelRoute;
import com.travel.mapper.HotelMapper;
import com.travel.mapper.LocalFoodMapper;
import com.travel.mapper.ScenicSpotMapper;
import com.travel.mapper.TravelRouteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@RestController
@RequestMapping("/ai")
public class AiController {

    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private LocalFoodMapper localFoodMapper;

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
        String city;
        int days;
        BigDecimal budget;
        try {
            city = body.get("city") == null ? "" : String.valueOf(body.get("city")).trim();
            days = body.get("days") == null ? 3 : Integer.parseInt(String.valueOf(body.get("days")));
            budget = body.get("budget") == null ? BigDecimal.valueOf(3000) : new BigDecimal(String.valueOf(body.get("budget")));
        } catch (NumberFormatException e) {
            return Result.error(400, "参数格式错误：天数必须为整数，预算必须为数字");
        }

        if (city.isEmpty()) {
            return Result.error("请输入目的地城市");
        }
        if (days < 1 || days > 15) {
            return Result.error("天数需在1~15之间");
        }

        List<ScenicSpot> allScenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1).eq("city", city).orderByDesc("rating"));
        List<Hotel> allHotels = hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1).eq("city", city).orderByDesc("rating"));
        List<LocalFood> allFoods = localFoodMapper.selectList(
                new QueryWrapper<LocalFood>().eq("status", 1).eq("city", city));

        if (allScenics.isEmpty() && allHotels.isEmpty() && allFoods.isEmpty()) {
            return Result.error("暂无" + city + "的数据，请尝试其他城市（如北京、杭州、上海、三亚、张家界等）");
        }

        BigDecimal dailyBudget = budget.divide(BigDecimal.valueOf(days), 0, RoundingMode.FLOOR);

        // Filter by budget: scenics within daily budget, hotels within daily budget, foods within half daily budget
        List<ScenicSpot> scenics = new ArrayList<>();
        for (ScenicSpot s : allScenics) {
            if (s.getTicketPrice() == null || s.getTicketPrice().compareTo(dailyBudget) <= 0) {
                scenics.add(s);
            }
        }
        List<Hotel> hotels = new ArrayList<>();
        for (Hotel h : allHotels) {
            if (h.getPrice() == null || h.getPrice().compareTo(dailyBudget) <= 0) {
                hotels.add(h);
            }
        }
        List<LocalFood> foods = new ArrayList<>();
        BigDecimal foodBudget = dailyBudget.divide(BigDecimal.valueOf(2), 0, RoundingMode.FLOOR);
        for (LocalFood f : allFoods) {
            if (f.getPrice() == null || f.getPrice().compareTo(foodBudget) <= 0) {
                foods.add(f);
            }
        }

        // If budget filtering removed all options, fall back to all available (will show over-budget warning)
        boolean budgetTight = false;
        if (scenics.isEmpty() && !allScenics.isEmpty()) { scenics = allScenics; budgetTight = true; }
        if (hotels.isEmpty() && !allHotels.isEmpty()) { hotels = allHotels; budgetTight = true; }
        if (foods.isEmpty() && !allFoods.isEmpty()) { foods = allFoods; budgetTight = true; }

        // Non-repeating indices: use sequential pick, stop when exhausted
        int scenicIdx = 0;
        int foodIdx = 0;
        int hotelIdx = 0;

        List<String> warnings = new ArrayList<>();

        // Check if data is sufficient
        int scenicNeed = days * 2; // morning + afternoon
        int foodNeed = days;       // evening food
        int hotelNeed = days;      // evening hotel
        if (scenics.size() < scenicNeed) {
            warnings.add("景点数据不足（共" + scenics.size() + "个，需" + scenicNeed + "个），部分时段未安排景点");
        }
        if (foods.size() < foodNeed) {
            warnings.add("美食数据不足（共" + foods.size() + "个，需" + foodNeed + "个），部分晚餐未安排");
        }
        if (hotels.size() < hotelNeed) {
            warnings.add("酒店数据不足（共" + hotels.size() + "个，需" + hotelNeed + "晚），部分住宿未安排");
        }

        List<Map<String, Object>> schedule = new ArrayList<>();
        BigDecimal totalCost = BigDecimal.ZERO;

        for (int d = 0; d < days; d++) {
            Map<String, Object> dayPlan = new LinkedHashMap<>();
            dayPlan.put("day", d + 1);

            // Morning: scenic spot (non-repeating)
            if (scenicIdx < scenics.size()) {
                ScenicSpot spot = scenics.get(scenicIdx++);
                Map<String, Object> morning = new LinkedHashMap<>();
                morning.put("period", "上午");
                morning.put("type", "scenic");
                morning.put("id", spot.getId());
                morning.put("name", spot.getName());
                morning.put("cover", spot.getCover());
                morning.put("description", truncate(spot.getDescription(), 60));
                morning.put("price", spot.getTicketPrice());
                morning.put("rating", spot.getRating());
                dayPlan.put("morning", morning);
                if (spot.getTicketPrice() != null) totalCost = totalCost.add(spot.getTicketPrice());
            }

            // Afternoon: next scenic or next food (non-repeating)
            if (scenicIdx < scenics.size()) {
                ScenicSpot spot2 = scenics.get(scenicIdx++);
                Map<String, Object> afternoon = new LinkedHashMap<>();
                afternoon.put("period", "下午");
                afternoon.put("type", "scenic");
                afternoon.put("id", spot2.getId());
                afternoon.put("name", spot2.getName());
                afternoon.put("cover", spot2.getCover());
                afternoon.put("description", truncate(spot2.getDescription(), 60));
                afternoon.put("price", spot2.getTicketPrice());
                afternoon.put("rating", spot2.getRating());
                dayPlan.put("afternoon", afternoon);
                if (spot2.getTicketPrice() != null) totalCost = totalCost.add(spot2.getTicketPrice());
            } else if (foodIdx < foods.size()) {
                LocalFood food = foods.get(foodIdx++);
                Map<String, Object> afternoon = new LinkedHashMap<>();
                afternoon.put("period", "下午");
                afternoon.put("type", "food");
                afternoon.put("id", food.getId());
                afternoon.put("name", food.getName());
                afternoon.put("cover", food.getCover());
                afternoon.put("description", truncate(food.getDescription(), 60));
                afternoon.put("price", food.getPrice());
                dayPlan.put("afternoon", afternoon);
                if (food.getPrice() != null) totalCost = totalCost.add(food.getPrice());
            }

            // Evening: food + hotel (non-repeating)
            Map<String, Object> evening = new LinkedHashMap<>();
            evening.put("period", "晚上");
            if (foodIdx < foods.size()) {
                LocalFood food = foods.get(foodIdx++);
                evening.put("foodType", "food");
                evening.put("foodId", food.getId());
                evening.put("foodName", food.getName());
                evening.put("foodCover", food.getCover());
                evening.put("foodPrice", food.getPrice());
                if (food.getPrice() != null) totalCost = totalCost.add(food.getPrice());
            }
            if (hotelIdx < hotels.size()) {
                Hotel hotel = hotels.get(hotelIdx++);
                evening.put("hotelType", "hotel");
                evening.put("hotelId", hotel.getId());
                evening.put("hotelName", hotel.getName());
                evening.put("hotelCover", hotel.getCover());
                evening.put("hotelPrice", hotel.getPrice());
                evening.put("hotelStar", hotel.getStar());
                evening.put("hotelRating", hotel.getRating());
                if (hotel.getPrice() != null) totalCost = totalCost.add(hotel.getPrice());
            }
            dayPlan.put("evening", evening);

            schedule.add(dayPlan);
        }

        // Budget warning
        if (totalCost.compareTo(budget) > 0) {
            warnings.add(0, "预估花费 ¥" + totalCost + " 超出预算 ¥" + budget + "，建议减少天数或提高预算");
        }
        if (budgetTight) {
            warnings.add("当前预算偏低，部分推荐项目超出每日预算 ¥" + dailyBudget + "，已选择性价比最高的方案");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", city);
        result.put("days", days);
        result.put("budget", budget);
        result.put("totalCost", totalCost);
        result.put("overBudget", totalCost.compareTo(budget) > 0);
        result.put("warnings", warnings);
        result.put("schedule", schedule);
        result.put("scenicCount", Math.min(scenicIdx, scenics.size()));
        result.put("hotelCount", Math.min(hotelIdx, hotels.size()));
        result.put("foodCount", Math.min(foodIdx, foods.size()));

        return Result.success(result);
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return null;
        return s.length() > maxLen ? s.substring(0, maxLen) + "..." : s;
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
