package com.travel.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.entity.ReminderTemplate;
import com.travel.entity.RoutePlan;
import com.travel.entity.TripReminder;
import com.travel.mapper.ReminderTemplateMapper;
import com.travel.mapper.RoutePlanMapper;
import com.travel.mapper.TripReminderMapper;
import com.travel.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class TripReminderScheduler {

    @Autowired
    private TripReminderMapper tripReminderMapper;

    @Autowired
    private RoutePlanMapper routePlanMapper;

    @Autowired
    private ReminderTemplateMapper reminderTemplateMapper;

    @Autowired
    private NotificationService notificationService;

    @Scheduled(fixedRate = 60000)
    public void sendPendingReminders() {
        List<TripReminder> pending = tripReminderMapper.selectList(
                new QueryWrapper<TripReminder>()
                        .eq("status", "PENDING")
                        .le("remind_time", LocalDateTime.now())
                        .eq("deleted", 0));

        for (TripReminder reminder : pending) {
            RoutePlan plan = routePlanMapper.selectById(reminder.getPlanId());
            if (plan == null) {
                reminder.setStatus("CANCELLED");
                tripReminderMapper.updateById(reminder);
                continue;
            }

            ReminderTemplate tpl = reminderTemplateMapper.selectOne(
                    new QueryWrapper<ReminderTemplate>()
                            .eq("type", reminder.getReminderType())
                            .eq("enabled", 1)
                            .last("LIMIT 1"));

            String title;
            String content;
            if (tpl != null) {
                int dayNum = 1;
                if (plan.getStartDate() != null) {
                    dayNum = (int) ChronoUnit.DAYS.between(plan.getStartDate(), reminder.getRemindTime().toLocalDate()) + 1;
                }
                title = replacePlaceholders(tpl.getTitleTemplate(), plan, dayNum);
                content = replacePlaceholders(tpl.getContentTemplate(), plan, dayNum);
            } else {
                title = "行程提醒：" + plan.getTitle();
                content = "您的行程「" + plan.getTitle() + "」即将开始，请做好准备。";
            }

            notificationService.send(
                    reminder.getUserId(),
                    "TRIP_REMINDER",
                    title,
                    content,
                    reminder.getPlanId(),
                    "ROUTE_PLAN"
            );

            reminder.setStatus("SENT");
            reminder.setSentTime(LocalDateTime.now());
            tripReminderMapper.updateById(reminder);
        }
    }

    private String replacePlaceholders(String template, RoutePlan plan, int dayNum) {
        String result = template;
        result = result.replace("{title}", plan.getTitle() != null ? plan.getTitle() : "");
        result = result.replace("{city}", plan.getCity() != null ? plan.getCity() : "");
        result = result.replace("{day}", String.valueOf(dayNum));
        result = result.replace("{detail}", plan.getDetail() != null ? plan.getDetail() : "");
        return result;
    }
}
