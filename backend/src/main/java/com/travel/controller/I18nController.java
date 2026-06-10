package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.Result;
import com.travel.entity.I18nTranslation;
import com.travel.mapper.I18nTranslationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/i18n")
public class I18nController {

    @Autowired
    private I18nTranslationMapper translationMapper;

    @GetMapping("/list")
    public Result<Page<I18nTranslation>> list(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "20") long size,
                                               @RequestParam(required = false) String locale,
                                               @RequestParam(required = false) String keyword) {
        QueryWrapper<I18nTranslation> w = new QueryWrapper<>();
        if (locale != null && !locale.isEmpty()) w.eq("locale", locale);
        if (keyword != null && !keyword.isEmpty()) {
            w.and(q -> q.like("message_key", keyword).or().like("message_value", keyword));
        }
        w.orderByAsc("message_key").orderByAsc("locale");
        return Result.success(translationMapper.selectPage(new Page<>(page, size), w));
    }

    @PostMapping("/save")
    public Result<I18nTranslation> save(@RequestBody I18nTranslation body) {
        QueryWrapper<I18nTranslation> w = new QueryWrapper<>();
        w.eq("locale", body.getLocale()).eq("message_key", body.getMessageKey());
        I18nTranslation existing = translationMapper.selectOne(w);
        if (existing != null) {
            existing.setMessageValue(body.getMessageValue());
            existing.setUpdateTime(LocalDateTime.now());
            translationMapper.updateById(existing);
            return Result.success(existing);
        }
        body.setUpdateTime(LocalDateTime.now());
        translationMapper.insert(body);
        return Result.success(body);
    }

    @PostMapping("/batch-save")
    public Result<Void> batchSave(@RequestBody List<I18nTranslation> items) {
        for (I18nTranslation item : items) {
            QueryWrapper<I18nTranslation> w = new QueryWrapper<>();
            w.eq("locale", item.getLocale()).eq("message_key", item.getMessageKey());
            I18nTranslation existing = translationMapper.selectOne(w);
            if (existing != null) {
                existing.setMessageValue(item.getMessageValue());
                existing.setUpdateTime(LocalDateTime.now());
                translationMapper.updateById(existing);
            } else {
                item.setUpdateTime(LocalDateTime.now());
                translationMapper.insert(item);
            }
        }
        return Result.success();
    }

    @DeleteMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        translationMapper.deleteById(id);
        return Result.success();
    }

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        Map<String, Object> stats = new HashMap<>();
        Long total = translationMapper.selectCount(null);
        Long zhCount = translationMapper.selectCount(new QueryWrapper<I18nTranslation>().eq("locale", "zh-CN"));
        Long enCount = translationMapper.selectCount(new QueryWrapper<I18nTranslation>().eq("locale", "en-US"));
        stats.put("total", total);
        stats.put("zhCount", zhCount);
        stats.put("enCount", enCount);
        return Result.success(stats);
    }

    @GetMapping("/export/{locale}")
    public Result<Map<String, String>> export(@PathVariable String locale) {
        List<I18nTranslation> list = translationMapper.selectList(
                new QueryWrapper<I18nTranslation>().eq("locale", locale));
        Map<String, String> result = new HashMap<>();
        for (I18nTranslation t : list) {
            result.put(t.getMessageKey(), t.getMessageValue());
        }
        return Result.success(result);
    }
}
