package com.travel.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.travel.common.CurrentUserHolder;
import com.travel.common.Result;
import com.travel.entity.QaAnswer;
import com.travel.entity.QaQuestion;
import com.travel.entity.SysUser;
import com.travel.mapper.QaAnswerMapper;
import com.travel.mapper.QaQuestionMapper;
import com.travel.service.QaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
public class QaController {

    @Autowired private QaQuestionMapper questionMapper;
    @Autowired private QaAnswerMapper answerMapper;
    @Autowired private QaService qaService;

    // ========== Public endpoints ==========

    @GetMapping("/public/qa/list")
    public Result<Page<QaQuestion>> list(@RequestParam(defaultValue = "1") long page,
                                         @RequestParam(defaultValue = "10") long size,
                                         @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String city,
                                         @RequestParam(defaultValue = "latest") String sort) {
        QueryWrapper<QaQuestion> w = new QueryWrapper<>();
        w.eq("status", 1);
        if (keyword != null && !keyword.isEmpty()) {
            w.and(q -> q.like("title", keyword).or().like("content", keyword).or().like("tags", keyword));
        }
        if (city != null && !city.isEmpty()) {
            w.eq("city", city);
        }
        if ("hot".equals(sort)) {
            w.orderByDesc("view_count");
        } else {
            w.orderByDesc("create_time");
        }
        Page<QaQuestion> p = questionMapper.selectPage(new Page<>(page, size), w);
        qaService.fillUserInfo(p.getRecords());
        return Result.success(p);
    }

    @GetMapping("/public/qa/hot")
    public Result<List<QaQuestion>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(qaService.getHotList(limit));
    }

    @GetMapping("/public/qa/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        QaQuestion question = questionMapper.selectById(id);
        if (question == null || question.getStatus() == 0) {
            return Result.error("问题不存在");
        }
        question.setViewCount((question.getViewCount() == null ? 0 : question.getViewCount()) + 1);
        questionMapper.updateById(question);

        if (question.getUserId() != null) {
            List<QaQuestion> list = List.of(question);
            qaService.fillUserInfo(list);
        }

        List<QaAnswer> answers = answerMapper.selectList(
                new QueryWrapper<QaAnswer>().eq("question_id", id).orderByDesc("is_accepted").orderByDesc("is_ai").orderByDesc("like_count").orderByAsc("create_time"));
        qaService.fillAnswerUserInfo(answers);

        Map<String, Object> result = new HashMap<>();
        result.put("question", question);
        result.put("answers", answers);
        return Result.success(result);
    }

    // ========== User endpoints ==========

    @PostMapping("/user/qa/question")
    public Result<QaQuestion> postQuestion(@RequestBody Map<String, String> body) {
        SysUser me = CurrentUserHolder.require();
        String title = body.getOrDefault("title", "").trim();
        String content = body.getOrDefault("content", "").trim();
        String city = body.getOrDefault("city", "").trim();
        String tags = body.getOrDefault("tags", "").trim();

        if (title.isEmpty()) return Result.error("标题不能为空");
        if (title.length() > 200) return Result.error("标题不能超过200字");

        QaQuestion q = new QaQuestion();
        q.setUserId(me.getId());
        q.setTitle(title);
        q.setContent(content.isEmpty() ? null : content);
        q.setCity(city.isEmpty() ? null : city);
        q.setTags(tags.isEmpty() ? null : tags);
        q.setViewCount(0);
        q.setAnswerCount(0);
        q.setStatus(1);
        q.setAiAnswerEnabled(1);
        q.setCreateTime(LocalDateTime.now());
        q.setUpdateTime(LocalDateTime.now());
        q.setDeleted(0);
        questionMapper.insert(q);

        qaService.generateAiAnswer(q);

        return Result.success(q);
    }

    @PostMapping("/user/qa/answer")
    public Result<QaAnswer> postAnswer(@RequestBody Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        Long questionId = body.get("questionId") == null ? null : Long.valueOf(String.valueOf(body.get("questionId")));
        String content = body.getOrDefault("content", "").toString().trim();

        if (questionId == null) return Result.error("问题ID不能为空");
        if (content.isEmpty()) return Result.error("回答内容不能为空");

        QaQuestion question = questionMapper.selectById(questionId);
        if (question == null || question.getStatus() != 1) return Result.error("问题不存在或已关闭");

        QaAnswer a = new QaAnswer();
        a.setQuestionId(questionId);
        a.setUserId(me.getId());
        a.setContent(content);
        a.setIsAi(0);
        a.setLikeCount(0);
        a.setIsAccepted(0);
        a.setCreateTime(LocalDateTime.now());
        a.setDeleted(0);
        answerMapper.insert(a);

        question.setAnswerCount((question.getAnswerCount() == null ? 0 : question.getAnswerCount()) + 1);
        questionMapper.updateById(question);

        return Result.success(a);
    }

    @PostMapping("/user/qa/accept/{answerId}")
    public Result<Void> accept(@PathVariable Long answerId, @RequestBody(required = false) Map<String, Object> body) {
        SysUser me = CurrentUserHolder.require();
        Long questionId = null;
        if (body != null && body.get("questionId") != null) {
            questionId = Long.valueOf(String.valueOf(body.get("questionId")));
        }
        if (questionId == null) {
            QaAnswer answer = answerMapper.selectById(answerId);
            if (answer == null) return Result.error("回答不存在");
            questionId = answer.getQuestionId();
        }
        try {
            qaService.acceptAnswer(questionId, answerId, me.getId());
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/user/qa/my-questions")
    public Result<Page<QaQuestion>> myQuestions(@RequestParam(defaultValue = "1") long page,
                                                @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        Page<QaQuestion> p = questionMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<QaQuestion>().eq("user_id", me.getId()).orderByDesc("create_time"));
        qaService.fillUserInfo(p.getRecords());
        return Result.success(p);
    }

    @GetMapping("/user/qa/my-answers")
    public Result<Page<QaAnswer>> myAnswers(@RequestParam(defaultValue = "1") long page,
                                            @RequestParam(defaultValue = "10") long size) {
        SysUser me = CurrentUserHolder.require();
        Page<QaAnswer> p = answerMapper.selectPage(new Page<>(page, size),
                new QueryWrapper<QaAnswer>().eq("user_id", me.getId()).orderByDesc("create_time"));
        qaService.fillAnswerUserInfo(p.getRecords());
        return Result.success(p);
    }

    @DeleteMapping("/user/qa/question/{id}")
    public Result<Void> deleteMyQuestion(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        QaQuestion q = questionMapper.selectById(id);
        if (q == null || !q.getUserId().equals(me.getId())) return Result.error("无权删除");
        questionMapper.deleteById(id);
        return Result.success();
    }

    @DeleteMapping("/user/qa/answer/{id}")
    public Result<Void> deleteMyAnswer(@PathVariable Long id) {
        SysUser me = CurrentUserHolder.require();
        QaAnswer a = answerMapper.selectById(id);
        if (a == null || !a.getUserId().equals(me.getId())) return Result.error("无权删除");
        answerMapper.deleteById(id);
        QaQuestion q = questionMapper.selectById(a.getQuestionId());
        if (q != null && q.getAnswerCount() != null && q.getAnswerCount() > 0) {
            q.setAnswerCount(q.getAnswerCount() - 1);
            questionMapper.updateById(q);
        }
        return Result.success();
    }

    // ========== Admin endpoints ==========

    @GetMapping("/admin/qa/list")
    public Result<Page<QaQuestion>> adminList(@RequestParam(defaultValue = "1") long page,
                                              @RequestParam(defaultValue = "10") long size,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer status) {
        QueryWrapper<QaQuestion> w = new QueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.like("title", keyword).or().like("content", keyword);
        }
        if (status != null) {
            w.eq("status", status);
        }
        w.orderByDesc("create_time");
        Page<QaQuestion> p = questionMapper.selectPage(new Page<>(page, size), w);
        qaService.fillUserInfo(p.getRecords());
        return Result.success(p);
    }

    @PostMapping("/admin/qa/audit/{id}")
    public Result<Void> audit(@PathVariable Long id, @RequestParam int status) {
        QaQuestion q = questionMapper.selectById(id);
        if (q == null) return Result.error("问题不存在");
        q.setStatus(status);
        q.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(q);
        return Result.success();
    }

    @DeleteMapping("/admin/qa/{id}")
    public Result<Void> adminDeleteQuestion(@PathVariable Long id) {
        questionMapper.deleteById(id);
        return Result.success();
    }

    @DeleteMapping("/admin/qa/answer/{id}")
    public Result<Void> adminDeleteAnswer(@PathVariable Long id) {
        QaAnswer a = answerMapper.selectById(id);
        if (a != null) {
            answerMapper.deleteById(id);
            QaQuestion q = questionMapper.selectById(a.getQuestionId());
            if (q != null && q.getAnswerCount() != null && q.getAnswerCount() > 0) {
                q.setAnswerCount(q.getAnswerCount() - 1);
                questionMapper.updateById(q);
            }
        }
        return Result.success();
    }

    @GetMapping("/admin/qa/hot")
    public Result<List<QaQuestion>> adminHot(@RequestParam(defaultValue = "20") int limit) {
        return Result.success(qaService.getHotList(limit));
    }

    @PostMapping("/admin/qa/ai-switch")
    public Result<Map<String, Object>> aiSwitch(@RequestBody(required = false) Map<String, Object> body) {
        if (body != null && body.get("enabled") != null) {
            qaService.setGlobalAiEnabled(Boolean.parseBoolean(String.valueOf(body.get("enabled"))));
        }
        Map<String, Object> result = new HashMap<>();
        result.put("enabled", qaService.isGlobalAiEnabled());
        return Result.success(result);
    }

    @GetMapping("/admin/qa/ai-switch")
    public Result<Map<String, Object>> getAiSwitch() {
        Map<String, Object> result = new HashMap<>();
        result.put("enabled", qaService.isGlobalAiEnabled());
        return Result.success(result);
    }
}
