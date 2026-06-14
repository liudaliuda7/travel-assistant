package com.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.entity.*;
import com.travel.mapper.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class QaService {

    @Autowired private QaQuestionMapper questionMapper;
    @Autowired private QaAnswerMapper answerMapper;
    @Autowired private QaAcceptRecordMapper acceptRecordMapper;
    @Autowired private SysUserMapper userMapper;
    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private TravelRouteMapper travelRouteMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private CouponService couponService;
    @Autowired private NotificationService notificationService;

    private volatile boolean globalAiEnabled = true;

    private static final String[] CITIES = {"北京", "杭州", "上海", "三亚", "黄山", "张家界", "昆明", "上饶"};
    private static final String[] SCENIC_KW = {"景点", "景区", "玩", "好玩", "推荐", "去哪", "哪里", "怎么玩"};
    private static final String[] HOTEL_KW = {"酒店", "住宿", "民宿", "宾馆", "住"};
    private static final String[] ROUTE_KW = {"路线", "行程", "线路", "几日游", "几天", "攻略", "天"};
    private static final String[] FOOD_KW = {"美食", "吃", "小吃", "特色菜"};

    public boolean isGlobalAiEnabled() {
        return globalAiEnabled;
    }

    public void setGlobalAiEnabled(boolean enabled) {
        this.globalAiEnabled = enabled;
    }

    public void generateAiAnswer(QaQuestion question) {
        if (!globalAiEnabled || question.getAiAnswerEnabled() == 0) return;

        String text = question.getTitle() + " " + (question.getContent() == null ? "" : question.getContent());
        String city = matchCity(text);
        if (city == null) city = question.getCity();

        StringBuilder reply = new StringBuilder();

        if (city != null) {
            reply.append("关于").append(city).append("旅游，为您提供以下建议：\n\n");

            if (containsAny(text, SCENIC_KW) || containsAny(text, ROUTE_KW)) {
                List<ScenicSpot> scenics = scenicSpotMapper.selectList(
                        new QueryWrapper<ScenicSpot>().eq("status", 1).eq("city", city)
                                .orderByDesc("rating").last("limit 3"));
                if (!scenics.isEmpty()) {
                    reply.append("【推荐景点】\n");
                    for (ScenicSpot s : scenics) {
                        reply.append("• ").append(s.getName());
                        if (s.getTicketPrice() != null) reply.append("（门票").append(s.getTicketPrice()).append("元）");
                        if (s.getRating() != null) reply.append(" 评分").append(s.getRating());
                        reply.append("\n");
                    }
                    reply.append("\n");
                }
            }

            if (containsAny(text, HOTEL_KW)) {
                List<Hotel> hotels = hotelMapper.selectList(
                        new QueryWrapper<Hotel>().eq("status", 1).eq("city", city)
                                .orderByDesc("rating").last("limit 3"));
                if (!hotels.isEmpty()) {
                    reply.append("【推荐住宿】\n");
                    for (Hotel h : hotels) {
                        reply.append("• ").append(h.getName())
                                .append(" ").append(h.getStar()).append("星")
                                .append(" ¥").append(h.getPrice()).append("/晚")
                                .append(" 评分").append(h.getRating()).append("\n");
                    }
                    reply.append("\n");
                }
            }

            if (containsAny(text, FOOD_KW)) {
                List<LocalFood> foods = localFoodMapper.selectList(
                        new QueryWrapper<LocalFood>().eq("status", 1).eq("city", city).last("limit 3"));
                if (!foods.isEmpty()) {
                    reply.append("【推荐美食】\n");
                    for (LocalFood f : foods) {
                        reply.append("• ").append(f.getName()).append("\n");
                    }
                    reply.append("\n");
                }
            }

            if (containsAny(text, ROUTE_KW)) {
                List<TravelRoute> routes = travelRouteMapper.selectList(
                        new QueryWrapper<TravelRoute>().eq("status", 1).eq("city", city)
                                .orderByDesc("rating").last("limit 2"));
                if (!routes.isEmpty()) {
                    reply.append("【推荐路线】\n");
                    for (TravelRoute r : routes) {
                        reply.append("• ").append(r.getTitle())
                                .append("（").append(r.getDays()).append("天）")
                                .append(" ¥").append(r.getPrice()).append("\n");
                    }
                    reply.append("\n");
                }
            }

            if (reply.toString().equals("关于" + city + "旅游，为您提供以下建议：\n\n")) {
                List<ScenicSpot> scenics = scenicSpotMapper.selectList(
                        new QueryWrapper<ScenicSpot>().eq("status", 1).eq("city", city)
                                .orderByDesc("rating").last("limit 3"));
                List<Hotel> hotels = hotelMapper.selectList(
                        new QueryWrapper<Hotel>().eq("status", 1).eq("city", city)
                                .orderByDesc("rating").last("limit 2"));
                if (!scenics.isEmpty()) {
                    reply.append("【推荐景点】\n");
                    for (ScenicSpot s : scenics) {
                        reply.append("• ").append(s.getName());
                        if (s.getTicketPrice() != null) reply.append("（门票").append(s.getTicketPrice()).append("元）");
                        reply.append("\n");
                    }
                    reply.append("\n");
                }
                if (!hotels.isEmpty()) {
                    reply.append("【推荐住宿】\n");
                    for (Hotel h : hotels) {
                        reply.append("• ").append(h.getName()).append(" ¥").append(h.getPrice()).append("/晚\n");
                    }
                }
            }
        } else {
            reply.append("根据您的问题，以下是一些旅游建议：\n\n");
            reply.append("建议您在提问时注明目的地城市，这样可以为您提供更精准的景点、酒店和路线推荐。\n");
            reply.append("目前支持的城市有：北京、杭州、上海、三亚、黄山、张家界、昆明、上饶等。");
        }

        reply.append("\n\n💡 以上为AI智能推荐，仅供参考。建议结合其他用户的回答综合考虑。");

        QaAnswer aiAnswer = new QaAnswer();
        aiAnswer.setQuestionId(question.getId());
        aiAnswer.setUserId(null);
        aiAnswer.setContent(reply.toString());
        aiAnswer.setIsAi(1);
        aiAnswer.setLikeCount(0);
        aiAnswer.setIsAccepted(0);
        aiAnswer.setCreateTime(LocalDateTime.now());
        aiAnswer.setDeleted(0);
        answerMapper.insert(aiAnswer);
    }

    @Transactional
    public void acceptAnswer(Long questionId, Long answerId, Long currentUserId) {
        QaQuestion question = questionMapper.selectById(questionId);
        if (question == null) throw new RuntimeException("问题不存在");
        if (!question.getUserId().equals(currentUserId)) throw new RuntimeException("只有提问者才能采纳答案");
        if (question.getAcceptedAnswerId() != null) throw new RuntimeException("该问题已有采纳答案");

        QaAnswer answer = answerMapper.selectById(answerId);
        if (answer == null) throw new RuntimeException("回答不存在");
        if (!answer.getQuestionId().equals(questionId)) throw new RuntimeException("回答不属于该问题");
        if (answer.getIsAi() == 1) throw new RuntimeException("不能采纳AI回答");

        answer.setIsAccepted(1);
        answerMapper.updateById(answer);

        question.setAcceptedAnswerId(answerId);
        questionMapper.updateById(question);

        int pointsAwarded = 10;
        QaAcceptRecord record = new QaAcceptRecord();
        record.setQuestionId(questionId);
        record.setAnswerId(answerId);
        record.setUserId(currentUserId);
        record.setAnswererId(answer.getUserId());
        record.setPointsAwarded(pointsAwarded);
        record.setCreateTime(LocalDateTime.now());
        acceptRecordMapper.insert(record);

        couponService.earnPoints(answer.getUserId(), BigDecimal.valueOf(pointsAwarded * 100), null, "问答采纳奖励");

        notificationService.send(answer.getUserId(), "QA_ACCEPT",
                "您的回答被采纳了",
                "您在「" + question.getTitle() + "」中的回答被采纳，获得" + pointsAwarded + "积分奖励！",
                questionId, "QA_QUESTION");
    }

    public List<QaQuestion> getHotList(int limit) {
        List<QaQuestion> all = questionMapper.selectList(
                new QueryWrapper<QaQuestion>().eq("status", 1).orderByDesc("create_time"));
        LocalDateTime now = LocalDateTime.now();
        all.forEach(q -> {
            long hours = ChronoUnit.HOURS.between(q.getCreateTime(), now);
            double score = (q.getViewCount() == null ? 0 : q.getViewCount()) * 0.3
                    + (q.getAnswerCount() == null ? 0 : q.getAnswerCount()) * 5
                    + 100.0 / Math.pow(hours + 2, 1.5);
            q.setViewCount((int) Math.round(score * 1000));
        });
        all.sort((a, b) -> Integer.compare(b.getViewCount(), a.getViewCount()));
        fillUserInfo(all);
        List<QaQuestion> result = all.subList(0, Math.min(limit, all.size()));
        result.forEach(q -> q.setViewCount(null));
        reloadViewCounts(result);
        return result;
    }

    private void reloadViewCounts(List<QaQuestion> questions) {
        for (QaQuestion q : questions) {
            QaQuestion fresh = questionMapper.selectById(q.getId());
            if (fresh != null) q.setViewCount(fresh.getViewCount());
        }
    }

    public void fillUserInfo(List<QaQuestion> questions) {
        for (QaQuestion q : questions) {
            if (q.getUserId() != null) {
                SysUser u = userMapper.selectById(q.getUserId());
                if (u != null) {
                    q.setUsername(u.getUsername());
                    q.setNickname(u.getNickname());
                    q.setAvatar(u.getAvatar());
                }
            }
        }
    }

    public void fillAnswerUserInfo(List<QaAnswer> answers) {
        for (QaAnswer a : answers) {
            if (a.getIsAi() == 1) {
                a.setNickname("AI助手");
                a.setUsername("ai-assistant");
            } else if (a.getUserId() != null) {
                SysUser u = userMapper.selectById(a.getUserId());
                if (u != null) {
                    a.setUsername(u.getUsername());
                    a.setNickname(u.getNickname());
                    a.setAvatar(u.getAvatar());
                }
            }
        }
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
