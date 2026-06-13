package com.travel.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.entity.SearchLog;
import com.travel.mapper.SearchLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SearchService {

    @Autowired private SearchLogMapper searchLogMapper;
    @Autowired private SearchIndexService searchIndexService;

    public SearchIndexService.SearchResult search(String keyword, List<String> types, String city,
                                                   java.math.BigDecimal minPrice, java.math.BigDecimal maxPrice,
                                                   String sortBy, int page, int size) {
        return searchIndexService.search(keyword, types, city, minPrice, maxPrice, sortBy, page, size);
    }

    public List<Map<String, Object>> suggest(String keyword, int limit) {
        return searchIndexService.suggest(keyword, limit);
    }

    public void logSearch(Long userId, String keyword, String resultTypes, int resultCount, String ip) {
        if (StrUtil.isBlank(keyword)) return;
        SearchLog log = new SearchLog();
        log.setUserId(userId);
        log.setKeyword(keyword.trim());
        log.setResultTypes(resultTypes);
        log.setResultCount(resultCount);
        log.setIp(ip);
        log.setCreateTime(LocalDateTime.now());
        searchLogMapper.insert(log);
    }

    public List<Map<String, Object>> getHotSearchWords(int limit) {
        List<SearchLog> allLogs = searchLogMapper.selectList(
                new QueryWrapper<SearchLog>().ge("create_time", LocalDate.now().minusDays(7).atStartOfDay()));
        Map<String, Long> countMap = allLogs.stream()
                .collect(Collectors.groupingBy(l -> l.getKeyword().toLowerCase(), Collectors.counting()));
        return countMap.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("keyword", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    public List<Map<String, Object>> getHotRanking(int limit, int days) {
        List<SearchLog> logs = searchLogMapper.selectList(
                new QueryWrapper<SearchLog>().ge("create_time", LocalDate.now().minusDays(days).atStartOfDay()));
        Map<String, Long> countMap = logs.stream()
                .collect(Collectors.groupingBy(l -> l.getKeyword().toLowerCase(), Collectors.counting()));
        return countMap.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(limit)
                .map(e -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("keyword", e.getKey());
                    m.put("count", e.getValue());
                    return m;
                })
                .collect(Collectors.toList());
    }

    public Page<SearchLog> getSearchLogs(long page, long size, String keyword) {
        QueryWrapper<SearchLog> w = new QueryWrapper<>();
        if (StrUtil.isNotBlank(keyword)) w.like("keyword", keyword);
        w.orderByDesc("create_time");
        return searchLogMapper.selectPage(new Page<>(page, size), w);
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = searchIndexService.getIndexStats();
        long totalSearchCount = searchLogMapper.selectCount(null);
        long todaySearchCount = searchLogMapper.selectCount(
                new QueryWrapper<SearchLog>().ge("create_time", LocalDate.now().atStartOfDay()));
        stats.put("totalSearchCount", totalSearchCount);
        stats.put("todaySearchCount", todaySearchCount);
        return stats;
    }
}
