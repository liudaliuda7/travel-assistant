package com.travel.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.SearchLog;
import com.travel.entity.SysUser;
import com.travel.service.SearchIndexService;
import com.travel.service.SearchService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.*;

@RestController
public class SearchController {

    @Autowired private SearchService searchService;
    @Autowired private SearchIndexService searchIndexService;

    @GetMapping("/public/search")
    public Result<Map<String, Object>> search(
            @RequestParam String keyword,
            @RequestParam(required = false) String types,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false, defaultValue = "default") String sortBy,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            HttpServletRequest request) {

        List<String> typeList = null;
        if (StrUtil.isNotBlank(types)) {
            typeList = Arrays.asList(types.split(","));
        }

        SearchIndexService.SearchResult result = searchService.search(keyword, typeList, city, minPrice, maxPrice, sortBy, page, size);

        // Log search
        Long userId = null;
        try {
            SysUser user = CurrentUserHolder.get();
            if (user != null) userId = user.getId();
        } catch (Exception ignored) {}
        String ip = request.getRemoteAddr();
        String resultTypes = result.getRecords().stream()
                .map(r -> (String) r.get("type"))
                .distinct()
                .reduce((a, b) -> a + "," + b)
                .orElse("");
        searchService.logSearch(userId, keyword, resultTypes, result.getTotal(), ip);

        Map<String, Object> data = new HashMap<>();
        data.put("total", result.getTotal());
        data.put("records", result.getRecords());
        data.put("cities", result.getCities());
        return Result.success(data);
    }

    @GetMapping("/public/search/suggest")
    public Result<List<Map<String, Object>>> suggest(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "10") int limit) {
        List<Map<String, Object>> suggestions = searchService.suggest(keyword, limit);
        return Result.success(suggestions);
    }

    @GetMapping("/public/search/hot")
    public Result<List<Map<String, Object>>> hotWords(
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(searchService.getHotSearchWords(limit));
    }

    // ---- Admin endpoints ----

    @GetMapping("/admin/search/logs")
    public Result<Page<SearchLog>> searchLogs(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        return Result.success(searchService.getSearchLogs(page, size, keyword));
    }

    @GetMapping("/admin/search/hot-ranking")
    public Result<List<Map<String, Object>>> hotRanking(
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "7") int days) {
        return Result.success(searchService.getHotRanking(limit, days));
    }

    @GetMapping("/admin/search/stats")
    public Result<Map<String, Object>> indexStats() {
        return Result.success(searchService.getStats());
    }

    @PostMapping("/admin/search/reindex")
    public Result<Void> reindex() {
        searchIndexService.rebuildIndex();
        return Result.success();
    }
}
