package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.common.Result;
import com.travel.entity.RouteOptimizationLog;
import com.travel.entity.ScenicSpot;
import com.travel.mapper.RouteOptimizationLogMapper;
import com.travel.mapper.ScenicSpotMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/route-optimize")
public class RouteOptimizeController {

    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private RouteOptimizationLogMapper routeOptimizationLogMapper;

    @PostMapping("/optimize")
    public Result<Map<String, Object>> optimize(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        List<Number> spotIdNums = (List<Number>) body.get("spotIds");
        if (spotIdNums == null || spotIdNums.size() < 2) {
            return Result.error("至少选择2个景点进行路线优化");
        }

        List<Long> spotIds = spotIdNums.stream().map(Number::longValue).collect(Collectors.toList());
        String startTime = body.get("startTime") != null ? String.valueOf(body.get("startTime")) : "08:00";

        List<ScenicSpot> spots = scenicSpotMapper.selectBatchIds(spotIds);
        if (spots.size() < 2) {
            return Result.error("有效景点不足2个");
        }

        // Filter spots with valid coordinates
        final List<ScenicSpot> validSpots = spots.stream()
                .filter(s -> s.getLatitude() != null && s.getLongitude() != null)
                .collect(Collectors.toList());
        if (validSpots.size() < 2) {
            return Result.error("有效地理坐标景点不足2个");
        }

        // Build distance matrix
        int n = validSpots.size();
        double[][] dist = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i != j) {
                    dist[i][j] = haversine(
                            validSpots.get(i).getLatitude().doubleValue(),
                            validSpots.get(i).getLongitude().doubleValue(),
                            validSpots.get(j).getLatitude().doubleValue(),
                            validSpots.get(j).getLongitude().doubleValue());
                }
            }
        }

        // TSP with time window constraints: nearest neighbor + 2-opt improvement
        int[] order = nearestNeighborTSP(dist, n, validSpots, startTime);
        order = twoOpt(order, dist, n);

        // Build result
        List<Map<String, Object>> optimizedRoute = new ArrayList<>();
        double totalDistance = 0;
        int totalDuration = 0;
        LocalTime currentTime = LocalTime.parse(startTime, DateTimeFormatter.ofPattern("HH:mm"));

        for (int i = 0; i < order.length; i++) {
            ScenicSpot spot = validSpots.get(order[i]);
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("index", i);
            node.put("spotId", spot.getId());
            node.put("name", spot.getName());
            node.put("address", spot.getAddress());
            node.put("latitude", spot.getLatitude());
            node.put("longitude", spot.getLongitude());
            node.put("openTime", spot.getOpenTime());
            node.put("ticketPrice", spot.getTicketPrice());
            node.put("cover", spot.getCover());
            node.put("rating", spot.getRating());
            node.put("arriveTime", currentTime.format(DateTimeFormatter.ofPattern("HH:mm")));

            if (i < order.length - 1) {
                double segDist = dist[order[i]][order[i + 1]];
                int segDuration = estimateDuration(segDist);
                node.put("distanceToNext", BigDecimal.valueOf(segDist).setScale(1, RoundingMode.HALF_UP));
                node.put("durationToNext", segDuration);
                totalDistance += segDist;
                totalDuration += segDuration;
                // Visit time (assume 2 hours per spot) + travel time
                currentTime = currentTime.plusMinutes(120 + segDuration);
            }

            optimizedRoute.add(node);
        }

        // Log this optimization
        Long userId = (Long) request.getAttribute("userId");
        RouteOptimizationLog log = new RouteOptimizationLog();
        log.setUserId(userId);
        log.setCity(validSpots.get(0).getCity());
        log.setSpotIds(spotIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        log.setOptimizedOrder(Arrays.stream(order).mapToObj(i -> String.valueOf(validSpots.get(i).getId())).collect(Collectors.joining(",")));
        log.setTotalDistance(BigDecimal.valueOf(totalDistance).setScale(2, RoundingMode.HALF_UP));
        log.setTotalDuration(totalDuration);
        log.setCreateTime(LocalDateTime.now());
        routeOptimizationLogMapper.insert(log);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("route", optimizedRoute);
        result.put("totalDistance", BigDecimal.valueOf(totalDistance).setScale(1, RoundingMode.HALF_UP));
        result.put("totalDuration", totalDuration);
        result.put("spotCount", validSpots.size());

        return Result.success(result);
    }

    @PostMapping("/calculate")
    public Result<Map<String, Object>> calculate(@RequestBody Map<String, Object> body) {
        List<Number> spotIdNums = (List<Number>) body.get("spotIds");
        if (spotIdNums == null || spotIdNums.size() < 2) {
            return Result.error("至少选择2个景点");
        }

        List<Long> spotIds = spotIdNums.stream().map(Number::longValue).collect(Collectors.toList());

        List<ScenicSpot> allSpots = scenicSpotMapper.selectBatchIds(spotIds);
        // Maintain the order specified by spotIds
        Map<Long, ScenicSpot> spotMap = allSpots.stream().collect(Collectors.toMap(ScenicSpot::getId, s -> s));
        List<ScenicSpot> spots = spotIds.stream()
                .map(spotMap::get)
                .filter(s -> s != null && s.getLatitude() != null && s.getLongitude() != null)
                .collect(Collectors.toList());

        if (spots.size() < 2) {
            return Result.error("有效景点不足2个");
        }

        List<Map<String, Object>> route = new ArrayList<>();
        double totalDistance = 0;
        int totalDuration = 0;

        for (int i = 0; i < spots.size(); i++) {
            ScenicSpot spot = spots.get(i);
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("index", i);
            node.put("spotId", spot.getId());
            node.put("name", spot.getName());
            node.put("address", spot.getAddress());
            node.put("latitude", spot.getLatitude());
            node.put("longitude", spot.getLongitude());
            node.put("openTime", spot.getOpenTime());
            node.put("ticketPrice", spot.getTicketPrice());
            node.put("cover", spot.getCover());
            node.put("rating", spot.getRating());

            if (i < spots.size() - 1) {
                double segDist = haversine(
                        spot.getLatitude().doubleValue(), spot.getLongitude().doubleValue(),
                        spots.get(i + 1).getLatitude().doubleValue(), spots.get(i + 1).getLongitude().doubleValue());
                int segDuration = estimateDuration(segDist);
                node.put("distanceToNext", BigDecimal.valueOf(segDist).setScale(1, RoundingMode.HALF_UP));
                node.put("durationToNext", segDuration);
                totalDistance += segDist;
                totalDuration += segDuration;
            }

            route.add(node);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("route", route);
        result.put("totalDistance", BigDecimal.valueOf(totalDistance).setScale(1, RoundingMode.HALF_UP));
        result.put("totalDuration", totalDuration);

        return Result.success(result);
    }

    @GetMapping("/spots")
    public Result<List<Map<String, Object>>> getSpotsByCity(@RequestParam String city) {
        List<ScenicSpot> spots = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>()
                        .eq("status", 1)
                        .eq("city", city)
                        .isNotNull("latitude")
                        .isNotNull("longitude")
                        .orderByDesc("rating"));

        List<Map<String, Object>> result = spots.stream().map(s -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", s.getId());
            item.put("name", s.getName());
            item.put("address", s.getAddress());
            item.put("latitude", s.getLatitude());
            item.put("longitude", s.getLongitude());
            item.put("openTime", s.getOpenTime());
            item.put("ticketPrice", s.getTicketPrice());
            item.put("cover", s.getCover());
            item.put("rating", s.getRating());
            item.put("level", s.getLevel());
            return item;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    // Nearest Neighbor heuristic with time window consideration
    private int[] nearestNeighborTSP(double[][] dist, int n, List<ScenicSpot> spots, String startTimeStr) {
        boolean[] visited = new boolean[n];
        int[] order = new int[n];

        // Find best starting point considering opening times
        int start = findBestStart(spots, startTimeStr);
        order[0] = start;
        visited[start] = true;

        for (int step = 1; step < n; step++) {
            int current = order[step - 1];
            int nearest = -1;
            double minDist = Double.MAX_VALUE;

            for (int j = 0; j < n; j++) {
                if (!visited[j] && dist[current][j] < minDist) {
                    minDist = dist[current][j];
                    nearest = j;
                }
            }

            order[step] = nearest;
            visited[nearest] = true;
        }

        return order;
    }

    // 2-opt improvement
    private int[] twoOpt(int[] order, double[][] dist, int n) {
        boolean improved = true;
        while (improved) {
            improved = false;
            for (int i = 0; i < n - 1; i++) {
                for (int j = i + 2; j < n; j++) {
                    double d1 = dist[order[i]][order[i + 1]] + (j + 1 < n ? dist[order[j]][order[j + 1 < n ? j + 1 : 0]] : 0);
                    double d2 = dist[order[i]][order[j]] + (j + 1 < n ? dist[order[i + 1]][order[j + 1 < n ? j + 1 : 0]] : 0);

                    if (d2 < d1 - 0.001) {
                        // Reverse segment between i+1 and j
                        int left = i + 1, right = j;
                        while (left < right) {
                            int tmp = order[left];
                            order[left] = order[right];
                            order[right] = tmp;
                            left++;
                            right--;
                        }
                        improved = true;
                    }
                }
            }
        }
        return order;
    }

    private int findBestStart(List<ScenicSpot> spots, String startTimeStr) {
        LocalTime startTime = LocalTime.parse(startTimeStr, DateTimeFormatter.ofPattern("HH:mm"));
        int bestIdx = 0;
        LocalTime earliestOpen = LocalTime.MAX;

        for (int i = 0; i < spots.size(); i++) {
            LocalTime openTime = parseOpenTime(spots.get(i).getOpenTime());
            if (openTime != null && !openTime.isAfter(startTime) && openTime.isBefore(earliestOpen)) {
                earliestOpen = openTime;
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private LocalTime parseOpenTime(String openTime) {
        if (openTime == null || openTime.contains("全天")) return LocalTime.of(0, 0);
        try {
            String start = openTime.split("-")[0].trim();
            return LocalTime.parse(start, DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception e) {
            return null;
        }
    }

    private static double haversine(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    private static int estimateDuration(double distanceKm) {
        // Estimate driving time: average 40km/h in city
        return (int) Math.ceil(distanceKm / 40.0 * 60);
    }
}
