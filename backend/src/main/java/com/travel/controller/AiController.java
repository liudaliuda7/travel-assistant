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
