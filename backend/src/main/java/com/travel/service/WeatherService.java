package com.travel.service;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    private static final String API_KEY = "a1b2c3d4e5f6g7h8i9j0";
    private static final String BASE_URL = "https://devapi.qweather.com/v7";
    private static final long CACHE_TTL_MS = 6 * 60 * 60 * 1000;

    private final ConcurrentHashMap<String, CacheEntry> weatherCache = new ConcurrentHashMap<>();
    private final AtomicLong apiCallCount = new AtomicLong(0);
    private final AtomicLong cacheHitCount = new AtomicLong(0);
    private final AtomicLong cacheMissCount = new AtomicLong(0);

    private static final Map<String, String> CITY_ID_MAP = new LinkedHashMap<>();

    static {
        CITY_ID_MAP.put("北京", "101010100");
        CITY_ID_MAP.put("上海", "101020100");
        CITY_ID_MAP.put("杭州", "101210101");
        CITY_ID_MAP.put("三亚", "101310201");
        CITY_ID_MAP.put("黄山", "101221001");
        CITY_ID_MAP.put("张家界", "101251101");
        CITY_ID_MAP.put("昆明", "101290101");
        CITY_ID_MAP.put("上饶", "101240301");
        CITY_ID_MAP.put("成都", "101270101");
        CITY_ID_MAP.put("西安", "101110101");
        CITY_ID_MAP.put("广州", "101280101");
        CITY_ID_MAP.put("深圳", "101280601");
        CITY_ID_MAP.put("南京", "101190101");
        CITY_ID_MAP.put("苏州", "101190401");
        CITY_ID_MAP.put("厦门", "101230201");
        CITY_ID_MAP.put("青岛", "101120201");
        CITY_ID_MAP.put("大理", "101290601");
        CITY_ID_MAP.put("丽江", "101290201");
        CITY_ID_MAP.put("桂林", "101300501");
        CITY_ID_MAP.put("重庆", "101040100");
        CITY_ID_MAP.put("武汉", "101200101");
        CITY_ID_MAP.put("长沙", "101250101");
        CITY_ID_MAP.put("哈尔滨", "101050101");
        CITY_ID_MAP.put("拉萨", "101140101");
    }

    public String getCityId(String cityName) {
        return CITY_ID_MAP.get(cityName);
    }

    public Map<String, Object> getCurrentWeather(String city) {
        String cacheKey = "now:" + city;
        CacheEntry cached = weatherCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            cacheHitCount.incrementAndGet();
            return cached.data;
        }
        cacheMissCount.incrementAndGet();

        String cityId = getCityId(city);
        if (cityId == null) {
            return buildMockCurrentWeather(city);
        }

        try {
            String url = BASE_URL + "/weather/now?location=" + cityId + "&key=" + API_KEY;
            apiCallCount.incrementAndGet();
            String resp = HttpUtil.get(url, 5000);
            JSONObject json = JSONUtil.parseObj(resp);

            if ("200".equals(json.getStr("code"))) {
                JSONObject now = json.getJSONObject("now");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("city", city);
                result.put("temp", now.getStr("temp"));
                result.put("text", now.getStr("text"));
                result.put("windDir", now.getStr("windDir"));
                result.put("windScale", now.getStr("windScale"));
                result.put("humidity", now.getStr("humidity"));
                result.put("feelsLike", now.getStr("feelsLike"));
                result.put("icon", now.getStr("icon"));
                result.put("updateTime", now.getStr("obsTime"));
                weatherCache.put(cacheKey, new CacheEntry(result));
                return result;
            }
        } catch (Exception e) {
            log.warn("Failed to fetch weather for {}: {}", city, e.getMessage());
        }

        return buildMockCurrentWeather(city);
    }

    public List<Map<String, Object>> getForecast3d(String city) {
        String cacheKey = "3d:" + city;
        CacheEntry cached = weatherCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            cacheHitCount.incrementAndGet();
            return (List<Map<String, Object>>) cached.data.get("list");
        }
        cacheMissCount.incrementAndGet();

        String cityId = getCityId(city);
        if (cityId == null) {
            return buildMockForecast(city);
        }

        try {
            String url = BASE_URL + "/weather/3d?location=" + cityId + "&key=" + API_KEY;
            apiCallCount.incrementAndGet();
            String resp = HttpUtil.get(url, 5000);
            JSONObject json = JSONUtil.parseObj(resp);

            if ("200".equals(json.getStr("code"))) {
                JSONArray daily = json.getJSONArray("daily");
                List<Map<String, Object>> forecasts = new ArrayList<>();
                for (int i = 0; i < daily.size(); i++) {
                    JSONObject day = daily.getJSONObject(i);
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("date", day.getStr("fxDate"));
                    item.put("tempMax", day.getStr("tempMax"));
                    item.put("tempMin", day.getStr("tempMin"));
                    item.put("textDay", day.getStr("textDay"));
                    item.put("textNight", day.getStr("textNight"));
                    item.put("windDirDay", day.getStr("windDirDay"));
                    item.put("windScaleDay", day.getStr("windScaleDay"));
                    item.put("iconDay", day.getStr("iconDay"));
                    item.put("iconNight", day.getStr("iconNight"));
                    item.put("humidity", day.getStr("humidity"));
                    forecasts.add(item);
                }
                Map<String, Object> wrapper = new HashMap<>();
                wrapper.put("list", forecasts);
                weatherCache.put(cacheKey, new CacheEntry(wrapper));
                return forecasts;
            }
        } catch (Exception e) {
            log.warn("Failed to fetch forecast for {}: {}", city, e.getMessage());
        }

        return buildMockForecast(city);
    }

    public Map<String, Object> getAirQuality(String city) {
        String cacheKey = "air:" + city;
        CacheEntry cached = weatherCache.get(cacheKey);
        if (cached != null && !cached.isExpired()) {
            cacheHitCount.incrementAndGet();
            return cached.data;
        }
        cacheMissCount.incrementAndGet();

        String cityId = getCityId(city);
        if (cityId == null) {
            return buildMockAir(city);
        }

        try {
            String url = BASE_URL + "/air/now?location=" + cityId + "&key=" + API_KEY;
            apiCallCount.incrementAndGet();
            String resp = HttpUtil.get(url, 5000);
            JSONObject json = JSONUtil.parseObj(resp);

            if ("200".equals(json.getStr("code"))) {
                JSONObject now = json.getJSONObject("now");
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("city", city);
                result.put("aqi", now.getStr("aqi"));
                result.put("level", now.getStr("level"));
                result.put("category", now.getStr("category"));
                result.put("pm2p5", now.getStr("pm2p5"));
                result.put("pm10", now.getStr("pm10"));
                weatherCache.put(cacheKey, new CacheEntry(result));
                return result;
            }
        } catch (Exception e) {
            log.warn("Failed to fetch air quality for {}: {}", city, e.getMessage());
        }

        return buildMockAir(city);
    }

    public Map<String, Object> getWeatherStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("apiCallCount", apiCallCount.get());
        stats.put("cacheHitCount", cacheHitCount.get());
        stats.put("cacheMissCount", cacheMissCount.get());
        long total = cacheHitCount.get() + cacheMissCount.get();
        stats.put("cacheHitRate", total > 0 ? String.format("%.1f%%", cacheHitCount.get() * 100.0 / total) : "0%");
        stats.put("cacheSize", weatherCache.size());
        stats.put("cacheTtlHours", 6);
        stats.put("supportedCities", new ArrayList<>(CITY_ID_MAP.keySet()));
        return stats;
    }

    public void clearCache() {
        weatherCache.clear();
    }

    private Map<String, Object> buildMockCurrentWeather(String city) {
        Random r = new Random(city.hashCode() + LocalDateTime.now().getDayOfYear());
        String[] conditions = {"晴", "多云", "阴", "小雨", "中雨", "大雨", "雷阵雨", "小雪"};
        String[] windDirs = {"东风", "南风", "西风", "北风", "东南风", "西南风"};
        int temp = 15 + r.nextInt(20);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", city);
        result.put("temp", String.valueOf(temp));
        result.put("text", conditions[r.nextInt(conditions.length)]);
        result.put("windDir", windDirs[r.nextInt(windDirs.length)]);
        result.put("windScale", String.valueOf(1 + r.nextInt(5)));
        result.put("humidity", String.valueOf(40 + r.nextInt(40)));
        result.put("feelsLike", String.valueOf(temp - 2 + r.nextInt(4)));
        result.put("icon", getIconCode(result.get("text").toString()));
        result.put("updateTime", LocalDateTime.now().toString());
        result.put("mock", true);
        weatherCache.put("now:" + city, new CacheEntry(result));
        return result;
    }

    private List<Map<String, Object>> buildMockForecast(String city) {
        Random r = new Random(city.hashCode() + LocalDateTime.now().getDayOfYear());
        String[] conditions = {"晴", "多云", "阴", "小雨", "中雨", "阵雨"};
        List<Map<String, Object>> list = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            int baseTemp = 15 + r.nextInt(15);
            item.put("date", java.time.LocalDate.now().plusDays(i).toString());
            item.put("tempMax", String.valueOf(baseTemp + 5 + r.nextInt(5)));
            item.put("tempMin", String.valueOf(baseTemp - r.nextInt(5)));
            String dayText = conditions[r.nextInt(conditions.length)];
            item.put("textDay", dayText);
            item.put("textNight", conditions[r.nextInt(conditions.length)]);
            item.put("windDirDay", "东南风");
            item.put("windScaleDay", String.valueOf(1 + r.nextInt(4)));
            item.put("iconDay", getIconCode(dayText));
            item.put("iconNight", "150");
            item.put("humidity", String.valueOf(40 + r.nextInt(40)));
            list.add(item);
        }
        Map<String, Object> wrapper = new HashMap<>();
        wrapper.put("list", list);
        weatherCache.put("3d:" + city, new CacheEntry(wrapper));
        return list;
    }

    private Map<String, Object> buildMockAir(String city) {
        Random r = new Random(city.hashCode() + LocalDateTime.now().getDayOfYear());
        int aqi = 20 + r.nextInt(100);
        String category;
        String level;
        if (aqi <= 50) { category = "优"; level = "1"; }
        else if (aqi <= 100) { category = "良"; level = "2"; }
        else if (aqi <= 150) { category = "轻度污染"; level = "3"; }
        else { category = "中度污染"; level = "4"; }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("city", city);
        result.put("aqi", String.valueOf(aqi));
        result.put("level", level);
        result.put("category", category);
        result.put("pm2p5", String.valueOf(10 + r.nextInt(60)));
        result.put("pm10", String.valueOf(20 + r.nextInt(80)));
        result.put("mock", true);
        weatherCache.put("air:" + city, new CacheEntry(result));
        return result;
    }

    private String getIconCode(String text) {
        if (text.contains("晴")) return "100";
        if (text.contains("多云")) return "101";
        if (text.contains("阴")) return "104";
        if (text.contains("雷")) return "302";
        if (text.contains("大雨")) return "310";
        if (text.contains("中雨")) return "307";
        if (text.contains("小雨") || text.contains("阵雨")) return "305";
        if (text.contains("雪")) return "400";
        return "999";
    }

    public boolean isRainy(String weatherText) {
        return weatherText != null && (weatherText.contains("雨") || weatherText.contains("雷"));
    }

    public boolean isHighTemp(String temp) {
        try {
            return Integer.parseInt(temp) >= 35;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isSunny(String weatherText) {
        return weatherText != null && (weatherText.contains("晴") || weatherText.contains("多云"));
    }

    private static class CacheEntry {
        final Map<String, Object> data;
        final long createdAt;

        CacheEntry(Map<String, Object> data) {
            this.data = data;
            this.createdAt = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - createdAt > CACHE_TTL_MS;
        }
    }
}
