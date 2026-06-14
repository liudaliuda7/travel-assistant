package com.travel.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.travel.entity.ReminderTemplate;
import com.travel.entity.RoutePlan;
import com.travel.entity.TripReminder;
import com.travel.mapper.ReminderTemplateMapper;
import com.travel.mapper.RoutePlanMapper;
import com.travel.mapper.TripReminderMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class TripCalendarService {

    @Autowired
    private RoutePlanMapper routePlanMapper;

    @Autowired
    private TripReminderMapper tripReminderMapper;

    @Autowired
    private ReminderTemplateMapper reminderTemplateMapper;

    public String generateIcs(RoutePlan plan) {
        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCALENDAR\r\n");
        sb.append("VERSION:2.0\r\n");
        sb.append("PRODID:-//SmartTravel//TripCalendar//CN\r\n");
        sb.append("CALSCALE:GREGORIAN\r\n");
        sb.append("METHOD:PUBLISH\r\n");
        sb.append("X-WR-CALNAME:").append(plan.getTitle()).append("\r\n");

        LocalDate start = plan.getStartDate();
        LocalDate end = plan.getEndDate();
        if (start == null) {
            start = LocalDate.now().plusDays(1);
        }
        if (end == null) {
            end = start.plusDays(2);
        }

        String detail = plan.getDetail() != null ? plan.getDetail() : "";
        String[] dayDetails = detail.split("\\n---\\n|\\nDay\\s*\\d+|\\n第\\d+天");

        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
        for (int day = 0; day < totalDays; day++) {
            LocalDate eventDate = start.plusDays(day);
            String uid = UUID.randomUUID().toString();
            String dayDetail = (day < dayDetails.length) ? dayDetails[day].trim() : "";
            if (dayDetail.isEmpty()) {
                dayDetail = plan.getCity() + " - 第" + (day + 1) + "天行程";
            }

            sb.append("BEGIN:VEVENT\r\n");
            sb.append("UID:").append(uid).append("@smarttravel\r\n");
            sb.append("DTSTART;VALUE=DATE:").append(eventDate.format(DateTimeFormatter.BASIC_ISO_DATE)).append("\r\n");
            sb.append("DTEND;VALUE=DATE:").append(eventDate.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE)).append("\r\n");
            sb.append("SUMMARY:").append(plan.getTitle()).append(" - 第").append(day + 1).append("天\r\n");
            sb.append("DESCRIPTION:").append(escapeIcsText(dayDetail)).append("\r\n");
            sb.append("LOCATION:").append(plan.getCity() != null ? plan.getCity() : "").append("\r\n");

            sb.append("BEGIN:VALARM\r\n");
            sb.append("TRIGGER:-PT8H\r\n");
            sb.append("ACTION:DISPLAY\r\n");
            sb.append("DESCRIPTION:").append(plan.getTitle()).append(" - 第").append(day + 1).append("天即将开始\r\n");
            sb.append("END:VALARM\r\n");

            sb.append("END:VEVENT\r\n");
        }

        sb.append("END:VCALENDAR\r\n");
        return sb.toString();
    }

    public void createReminders(Long planId, Long userId) {
        cancelReminders(planId, userId);

        RoutePlan plan = routePlanMapper.selectById(planId);
        if (plan == null || plan.getStartDate() == null) return;

        List<ReminderTemplate> templates = reminderTemplateMapper.selectList(
                new QueryWrapper<ReminderTemplate>().eq("enabled", 1));

        for (ReminderTemplate tpl : templates) {
            if ("DEPARTURE_24H".equals(tpl.getType())) {
                LocalDateTime remindTime = plan.getStartDate().atTime(LocalTime.of(9, 0))
                        .minusMinutes(tpl.getAdvanceMinutes());
                if (remindTime.isAfter(LocalDateTime.now())) {
                    TripReminder r = new TripReminder();
                    r.setUserId(userId);
                    r.setPlanId(planId);
                    r.setReminderType("DEPARTURE_24H");
                    r.setRemindTime(remindTime);
                    r.setStatus("PENDING");
                    r.setCreateTime(LocalDateTime.now());
                    r.setDeleted(0);
                    tripReminderMapper.insert(r);
                }
            } else if ("DAILY_ITINERARY".equals(tpl.getType())) {
                LocalDate start = plan.getStartDate();
                LocalDate end = plan.getEndDate() != null ? plan.getEndDate() : start.plusDays(2);
                long totalDays = java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
                for (int day = 0; day < totalDays; day++) {
                    LocalDateTime remindTime = start.plusDays(day).atTime(LocalTime.of(8, 0));
                    if (remindTime.isAfter(LocalDateTime.now())) {
                        TripReminder r = new TripReminder();
                        r.setUserId(userId);
                        r.setPlanId(planId);
                        r.setReminderType("DAILY_ITINERARY");
                        r.setRemindTime(remindTime);
                        r.setStatus("PENDING");
                        r.setCreateTime(LocalDateTime.now());
                        r.setDeleted(0);
                        tripReminderMapper.insert(r);
                    }
                }
            }
        }
    }

    public void cancelReminders(Long planId, Long userId) {
        tripReminderMapper.update(null, new UpdateWrapper<TripReminder>()
                .eq("plan_id", planId)
                .eq("user_id", userId)
                .eq("status", "PENDING")
                .set("status", "CANCELLED"));
    }

    public boolean hasActiveReminders(Long planId, Long userId) {
        return tripReminderMapper.selectCount(new QueryWrapper<TripReminder>()
                .eq("plan_id", planId)
                .eq("user_id", userId)
                .eq("status", "PENDING")) > 0;
    }

    private String escapeIcsText(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\n", "\\n")
                .replace(",", "\\,")
                .replace(";", "\\;");
    }
}
