package com.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    @Autowired private UserBehaviorLogMapper behaviorLogMapper;
    @Autowired private UserProfileTagMapper profileTagMapper;
    @Autowired private RecommendationCacheMapper cacheMapper;
    @Autowired private RecommendationFeedbackMapper feedbackMapper;
    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private ScenicTypeMapper scenicTypeMapper;
    @Autowired private TicketOrderMapper ticketOrderMapper;
    @Autowired private HotelOrderMapper hotelOrderMapper;
    @Autowired private FavoriteMapper favoriteMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public void recordBehavior(Long userId, String actionType, String targetType, Long targetId, String city) {
        UserBehaviorLog log = new UserBehaviorLog();
        log.setUserId(userId);
        log.setActionType(actionType);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setCity(city);
        behaviorLogMapper.insert(log);
    }

    public UserProfileTag computeUserProfile(Long userId) {
        List<UserBehaviorLog> logs = behaviorLogMapper.selectList(
                new QueryWrapper<UserBehaviorLog>().eq("user_id", userId));

        if (logs.isEmpty()) return null;

        Map<String, Double> cityWeights = new HashMap<>();
        Map<String, Double> typeWeights = new HashMap<>();
        double totalSpend = 0;
        int orderCount = 0;

        Map<String, Double> actionWeights = Map.of(
                "VIEW", 1.0, "FAVORITE", 3.0, "ORDER", 5.0, "SEARCH", 0.5, "DISLIKE", -2.0);

        List<ScenicType> types = scenicTypeMapper.selectList(null);
        Map<Long, String> typeNameMap = new HashMap<>();
        for (ScenicType t : types) typeNameMap.put(t.getId(), t.getName());

        for (UserBehaviorLog log : logs) {
            double weight = actionWeights.getOrDefault(log.getActionType(), 1.0);
            if (log.getCity() != null && !log.getCity().isEmpty()) {
                cityWeights.merge(log.getCity(), weight, Double::sum);
            }
            if ("SCENIC".equals(log.getTargetType())) {
                ScenicSpot spot = scenicSpotMapper.selectById(log.getTargetId());
                if (spot != null && spot.getTypeId() != null) {
                    String typeName = typeNameMap.get(spot.getTypeId());
                    if (typeName != null) {
                        typeWeights.merge(typeName, weight, Double::sum);
                    }
                }
            }
        }

        List<TicketOrder> ticketOrders = ticketOrderMapper.selectList(
                new QueryWrapper<TicketOrder>().eq("user_id", userId));
        for (TicketOrder o : ticketOrders) {
            if (o.getTotalPrice() != null) {
                totalSpend += o.getTotalPrice().doubleValue();
                orderCount++;
            }
        }
        List<HotelOrder> hotelOrders = hotelOrderMapper.selectList(
                new QueryWrapper<HotelOrder>().eq("user_id", userId));
        for (HotelOrder o : hotelOrders) {
            if (o.getTotalPrice() != null) {
                totalSpend += o.getTotalPrice().doubleValue();
                orderCount++;
            }
        }

        normalizeWeights(cityWeights);
        normalizeWeights(typeWeights);

        double avgBudget = orderCount > 0 ? totalSpend / orderCount : 0;
        String budgetLevel = avgBudget <= 500 ? "LOW" : avgBudget <= 2000 ? "MEDIUM" : avgBudget <= 5000 ? "HIGH" : "LUXURY";

        String dominantType = typeWeights.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("休闲");
        String travelStyle = inferTravelStyle(dominantType);

        UserProfileTag tag = profileTagMapper.selectOne(
                new QueryWrapper<UserProfileTag>().eq("user_id", userId));
        if (tag == null) {
            tag = new UserProfileTag();
            tag.setUserId(userId);
        }

        try {
            tag.setCityPreference(objectMapper.writeValueAsString(cityWeights));
            tag.setTypePreference(objectMapper.writeValueAsString(typeWeights));
        } catch (Exception e) {
            tag.setCityPreference("{}");
            tag.setTypePreference("{}");
        }
        tag.setBudgetLevel(budgetLevel);
        tag.setAvgBudget(BigDecimal.valueOf(avgBudget).setScale(2, RoundingMode.HALF_UP));
        tag.setTravelStyle(travelStyle);
        tag.setUpdateTime(LocalDateTime.now());

        if (tag.getId() == null) {
            profileTagMapper.insert(tag);
        } else {
            profileTagMapper.updateById(tag);
        }
        return tag;
    }

    public List<Map<String, Object>> getRecommendations(Long userId, int limit) {
        RecommendationCache cache = cacheMapper.selectOne(
                new QueryWrapper<RecommendationCache>()
                        .eq("user_id", userId).eq("rec_type", "MIXED")
                        .gt("expire_time", LocalDateTime.now())
                        .orderByDesc("create_time").last("limit 1"));

        if (cache != null) {
            try {
                List<Map<String, Object>> cached = objectMapper.readValue(
                        cache.getItemList(), new TypeReference<List<Map<String, Object>>>() {});
                if (cached != null && !cached.isEmpty()) return cached.subList(0, Math.min(cached.size(), limit));
            } catch (Exception ignored) {}
        }

        List<Map<String, Object>> results = generateHybridRecommendations(userId, limit);

        try {
            RecommendationCache newCache = new RecommendationCache();
            newCache.setUserId(userId);
            newCache.setRecType("MIXED");
            newCache.setItemList(objectMapper.writeValueAsString(results));
            newCache.setAlgorithm("HYBRID");
            newCache.setExpireTime(LocalDateTime.now().plusHours(2));
            cacheMapper.insert(newCache);
        } catch (Exception ignored) {}

        return results;
    }

    public List<Map<String, Object>> getHotRecommendations(int limit) {
        List<Map<String, Object>> results = new ArrayList<>();

        List<ScenicSpot> scenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1).orderByDesc("rating", "view_count").last("limit " + (limit / 2 + 1)));
        for (ScenicSpot s : scenics) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", s.getId());
            item.put("type", "SCENIC");
            item.put("name", s.getName());
            item.put("cover", s.getCover());
            item.put("city", s.getCity());
            item.put("rating", s.getRating());
            item.put("price", s.getTicketPrice());
            item.put("score", s.getRating() != null ? s.getRating().doubleValue() : 4.5);
            results.add(item);
        }

        List<Hotel> hotels = hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1).orderByDesc("rating").last("limit " + (limit / 3 + 1)));
        for (Hotel h : hotels) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", h.getId());
            item.put("type", "HOTEL");
            item.put("name", h.getName());
            item.put("cover", h.getCover());
            item.put("city", h.getCity());
            item.put("rating", h.getRating());
            item.put("price", h.getPrice());
            item.put("score", h.getRating() != null ? h.getRating().doubleValue() : 4.5);
            results.add(item);
        }

        List<LocalFood> foods = localFoodMapper.selectList(
                new QueryWrapper<LocalFood>().eq("status", 1).last("limit " + (limit / 3 + 1)));
        for (LocalFood f : foods) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getId());
            item.put("type", "FOOD");
            item.put("name", f.getName());
            item.put("cover", f.getCover());
            item.put("city", f.getCity());
            item.put("rating", 4.5);
            item.put("price", f.getPrice());
            item.put("score", 4.5);
            results.add(item);
        }

        results.sort((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")));
        return results.subList(0, Math.min(results.size(), limit));
    }

    private List<Map<String, Object>> generateHybridRecommendations(Long userId, int limit) {
        Set<String> dislikedKeys = getDislikedKeys(userId);

        List<Map<String, Object>> contentRecs = contentBasedRecommend(userId, limit * 2);
        List<Map<String, Object>> cfRecs = collaborativeFilterRecommend(userId, limit * 2);

        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();

        for (Map<String, Object> item : contentRecs) {
            String key = item.get("type") + "_" + item.get("id");
            if (dislikedKeys.contains(key)) continue;
            item.put("score", ((double) item.getOrDefault("score", 0.0)) * 0.6);
            merged.put(key, item);
        }

        for (Map<String, Object> item : cfRecs) {
            String key = item.get("type") + "_" + item.get("id");
            if (dislikedKeys.contains(key)) continue;
            double cfScore = ((double) item.getOrDefault("score", 0.0)) * 0.4;
            if (merged.containsKey(key)) {
                double existing = (double) merged.get(key).getOrDefault("score", 0.0);
                merged.get(key).put("score", existing + cfScore);
            } else {
                item.put("score", cfScore);
                merged.put(key, item);
            }
        }

        List<Map<String, Object>> results = new ArrayList<>(merged.values());
        results.sort((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")));
        return results.subList(0, Math.min(results.size(), limit));
    }

    private List<Map<String, Object>> contentBasedRecommend(Long userId, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();
        UserProfileTag profile = profileTagMapper.selectOne(
                new QueryWrapper<UserProfileTag>().eq("user_id", userId));

        if (profile == null) {
            profile = computeUserProfile(userId);
            if (profile == null) return getHotRecommendations(limit);
        }

        Map<String, Double> cityPref = parseJsonMap(profile.getCityPreference());
        Map<String, Double> typePref = parseJsonMap(profile.getTypePreference());

        Set<Long> viewedScenics = getViewedIds(userId, "SCENIC");
        Set<Long> viewedHotels = getViewedIds(userId, "HOTEL");
        Set<Long> viewedFoods = getViewedIds(userId, "FOOD");

        List<ScenicSpot> allScenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1));
        Map<Long, String> typeNameMap = new HashMap<>();
        for (ScenicType t : scenicTypeMapper.selectList(null)) typeNameMap.put(t.getId(), t.getName());

        for (ScenicSpot s : allScenics) {
            if (viewedScenics.contains(s.getId())) continue;
            double score = 0;
            if (s.getCity() != null) score += cityPref.getOrDefault(s.getCity(), 0.0) * 3;
            if (s.getTypeId() != null) {
                String typeName = typeNameMap.get(s.getTypeId());
                if (typeName != null) score += typePref.getOrDefault(typeName, 0.0) * 2;
            }
            if (s.getRating() != null) score += s.getRating().doubleValue() * 0.5;
            if (score > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", s.getId());
                item.put("type", "SCENIC");
                item.put("name", s.getName());
                item.put("cover", s.getCover());
                item.put("city", s.getCity());
                item.put("rating", s.getRating());
                item.put("price", s.getTicketPrice());
                item.put("score", score);
                results.add(item);
            }
        }

        List<Hotel> allHotels = hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1));
        for (Hotel h : allHotels) {
            if (viewedHotels.contains(h.getId())) continue;
            double score = 0;
            if (h.getCity() != null) score += cityPref.getOrDefault(h.getCity(), 0.0) * 3;
            if (h.getRating() != null) score += h.getRating().doubleValue() * 0.5;
            if (score > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", h.getId());
                item.put("type", "HOTEL");
                item.put("name", h.getName());
                item.put("cover", h.getCover());
                item.put("city", h.getCity());
                item.put("rating", h.getRating());
                item.put("price", h.getPrice());
                item.put("score", score);
                results.add(item);
            }
        }

        List<LocalFood> allFoods = localFoodMapper.selectList(
                new QueryWrapper<LocalFood>().eq("status", 1));
        for (LocalFood f : allFoods) {
            if (viewedFoods.contains(f.getId())) continue;
            double score = 0;
            if (f.getCity() != null) score += cityPref.getOrDefault(f.getCity(), 0.0) * 3;
            if (score > 0) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", f.getId());
                item.put("type", "FOOD");
                item.put("name", f.getName());
                item.put("cover", f.getCover());
                item.put("city", f.getCity());
                item.put("rating", 4.5);
                item.put("price", f.getPrice());
                item.put("score", score);
                results.add(item);
            }
        }

        results.sort((a, b) -> Double.compare((double) b.get("score"), (double) a.get("score")));
        return results.subList(0, Math.min(results.size(), limit));
    }

    private List<Map<String, Object>> collaborativeFilterRecommend(Long userId, int limit) {
        List<Map<String, Object>> results = new ArrayList<>();

        List<UserBehaviorLog> myLogs = behaviorLogMapper.selectList(
                new QueryWrapper<UserBehaviorLog>().eq("user_id", userId));
        if (myLogs.isEmpty()) return results;

        Set<String> myItems = myLogs.stream()
                .map(l -> l.getTargetType() + "_" + l.getTargetId())
                .collect(Collectors.toSet());

        Map<String, Double> myVector = buildUserVector(myLogs);

        List<UserBehaviorLog> allLogs = behaviorLogMapper.selectList(
                new QueryWrapper<UserBehaviorLog>().ne("user_id", userId));
        Map<Long, List<UserBehaviorLog>> otherUserLogs = allLogs.stream()
                .collect(Collectors.groupingBy(UserBehaviorLog::getUserId));

        List<Map.Entry<Long, Double>> similarities = new ArrayList<>();
        for (Map.Entry<Long, List<UserBehaviorLog>> entry : otherUserLogs.entrySet()) {
            Map<String, Double> otherVector = buildUserVector(entry.getValue());
            double sim = cosineSimilarity(myVector, otherVector);
            if (sim > 0.1) {
                similarities.add(Map.entry(entry.getKey(), sim));
            }
        }
        similarities.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        List<Long> topSimilarUsers = similarities.stream()
                .limit(5).map(Map.Entry::getKey).collect(Collectors.toList());

        Map<String, Double> candidateScores = new HashMap<>();
        for (Long simUser : topSimilarUsers) {
            double sim = similarities.stream()
                    .filter(e -> e.getKey().equals(simUser))
                    .findFirst().map(Map.Entry::getValue).orElse(0.0);
            List<UserBehaviorLog> simLogs = otherUserLogs.get(simUser);
            if (simLogs == null) continue;
            for (UserBehaviorLog log : simLogs) {
                String key = log.getTargetType() + "_" + log.getTargetId();
                if (!myItems.contains(key)) {
                    double actionWeight = "ORDER".equals(log.getActionType()) ? 5 :
                            "FAVORITE".equals(log.getActionType()) ? 3 : 1;
                    candidateScores.merge(key, sim * actionWeight, Double::sum);
                }
            }
        }

        List<Map.Entry<String, Double>> sorted = candidateScores.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .collect(Collectors.toList());

        for (Map.Entry<String, Double> entry : sorted) {
            String[] parts = entry.getKey().split("_");
            String type = parts[0];
            Long id = Long.parseLong(parts[1]);
            Map<String, Object> item = resolveItem(type, id);
            if (item != null) {
                item.put("score", entry.getValue());
                results.add(item);
            }
        }

        return results;
    }

    private Map<String, Object> resolveItem(String type, Long id) {
        switch (type) {
            case "SCENIC": {
                ScenicSpot s = scenicSpotMapper.selectById(id);
                if (s == null || s.getStatus() == null || s.getStatus() != 1) return null;
                Map<String, Object> item = new HashMap<>();
                item.put("id", s.getId());
                item.put("type", "SCENIC");
                item.put("name", s.getName());
                item.put("cover", s.getCover());
                item.put("city", s.getCity());
                item.put("rating", s.getRating());
                item.put("price", s.getTicketPrice());
                return item;
            }
            case "HOTEL": {
                Hotel h = hotelMapper.selectById(id);
                if (h == null || h.getStatus() == null || h.getStatus() != 1) return null;
                Map<String, Object> item = new HashMap<>();
                item.put("id", h.getId());
                item.put("type", "HOTEL");
                item.put("name", h.getName());
                item.put("cover", h.getCover());
                item.put("city", h.getCity());
                item.put("rating", h.getRating());
                item.put("price", h.getPrice());
                return item;
            }
            case "FOOD": {
                LocalFood f = localFoodMapper.selectById(id);
                if (f == null || f.getStatus() == null || f.getStatus() != 1) return null;
                Map<String, Object> item = new HashMap<>();
                item.put("id", f.getId());
                item.put("type", "FOOD");
                item.put("name", f.getName());
                item.put("cover", f.getCover());
                item.put("city", f.getCity());
                item.put("rating", 4.5);
                item.put("price", f.getPrice());
                return item;
            }
            default:
                return null;
        }
    }

    private Map<String, Double> buildUserVector(List<UserBehaviorLog> logs) {
        Map<String, Double> vector = new HashMap<>();
        Map<String, Double> actionWeights = Map.of(
                "VIEW", 1.0, "FAVORITE", 3.0, "ORDER", 5.0, "SEARCH", 0.5, "DISLIKE", -2.0);
        for (UserBehaviorLog log : logs) {
            String key = log.getTargetType() + "_" + log.getTargetId();
            double weight = actionWeights.getOrDefault(log.getActionType(), 1.0);
            vector.merge(key, weight, Double::sum);
        }
        return vector;
    }

    private double cosineSimilarity(Map<String, Double> v1, Map<String, Double> v2) {
        Set<String> allKeys = new HashSet<>(v1.keySet());
        allKeys.retainAll(v2.keySet());
        if (allKeys.isEmpty()) return 0;

        double dot = 0, norm1 = 0, norm2 = 0;
        for (String key : allKeys) {
            dot += v1.get(key) * v2.get(key);
        }
        for (double val : v1.values()) norm1 += val * val;
        for (double val : v2.values()) norm2 += val * val;

        if (norm1 == 0 || norm2 == 0) return 0;
        return dot / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }

    private Set<String> getDislikedKeys(Long userId) {
        List<RecommendationFeedback> feedbacks = feedbackMapper.selectList(
                new QueryWrapper<RecommendationFeedback>().eq("user_id", userId).eq("feedback_type", "DISLIKE"));
        return feedbacks.stream()
                .map(f -> f.getTargetType() + "_" + f.getTargetId())
                .collect(Collectors.toSet());
    }

    private Set<Long> getViewedIds(Long userId, String targetType) {
        List<UserBehaviorLog> logs = behaviorLogMapper.selectList(
                new QueryWrapper<UserBehaviorLog>()
                        .eq("user_id", userId)
                        .eq("target_type", targetType)
                        .in("action_type", "ORDER", "FAVORITE"));
        return logs.stream().map(UserBehaviorLog::getTargetId).collect(Collectors.toSet());
    }

    private void normalizeWeights(Map<String, Double> weights) {
        if (weights.isEmpty()) return;
        double max = weights.values().stream().max(Double::compare).orElse(1.0);
        if (max <= 0) return;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            entry.setValue(BigDecimal.valueOf(entry.getValue() / max).setScale(2, RoundingMode.HALF_UP).doubleValue());
        }
    }

    private Map<String, Double> parseJsonMap(String json) {
        if (json == null || json.isEmpty()) return new HashMap<>();
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Double>>() {});
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private String inferTravelStyle(String dominantType) {
        if (dominantType == null) return "休闲";
        switch (dominantType) {
            case "人文古迹": return "文化";
            case "自然风光": return "探险";
            case "主题乐园": return "亲子";
            case "海滨度假": return "休闲";
            case "乡村田园": return "休闲";
            default: return "休闲";
        }
    }

    public void markDislike(Long userId, String targetType, Long targetId) {
        RecommendationFeedback fb = new RecommendationFeedback();
        fb.setUserId(userId);
        fb.setTargetType(targetType);
        fb.setTargetId(targetId);
        fb.setFeedbackType("DISLIKE");
        feedbackMapper.insert(fb);

        cacheMapper.delete(new QueryWrapper<RecommendationCache>()
                .eq("user_id", userId).eq("rec_type", "MIXED"));
    }

    public void invalidateCache(Long userId) {
        cacheMapper.delete(new QueryWrapper<RecommendationCache>()
                .eq("user_id", userId));
    }
}
