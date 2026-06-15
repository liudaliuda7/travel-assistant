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
        appendLine(sb, "BEGIN:VCALENDAR");
        appendLine(sb, "VERSION:2.0");
        appendLine(sb, "PRODID:-//SmartTravel//TripCalendar//CN");
        appendLine(sb, "CALSCALE:GREGORIAN");
        appendLine(sb, "METHOD:PUBLISH");
        appendLine(sb, "X-WR-CALNAME:" + escapeIcsText(plan.getTitle()));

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

            appendLine(sb, "BEGIN:VEVENT");
            appendLine(sb, "UID:" + uid + "@smarttravel");
            appendLine(sb, "DTSTART;VALUE=DATE:" + eventDate.format(DateTimeFormatter.BASIC_ISO_DATE));
            appendLine(sb, "DTEND;VALUE=DATE:" + eventDate.plusDays(1).format(DateTimeFormatter.BASIC_ISO_DATE));
            appendLine(sb, "SUMMARY:" + escapeIcsText(plan.getTitle()) + " - 第" + (day + 1) + "天");
            appendLine(sb, "DESCRIPTION:" + escapeIcsText(dayDetail));
            appendLine(sb, "LOCATION:" + escapeIcsText(plan.getCity() != null ? plan.getCity() : ""));

            appendLine(sb, "BEGIN:VALARM");
            appendLine(sb, "TRIGGER:-PT8H");
            appendLine(sb, "ACTION:DISPLAY");
            appendLine(sb, "DESCRIPTION:" + escapeIcsText(plan.getTitle()) + " - 第" + (day + 1) + "天即将开始");
            appendLine(sb, "END:VALARM");

            appendLine(sb, "END:VEVENT");
        }

        appendLine(sb, "END:VCALENDAR");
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

    private void appendLine(StringBuilder sb, String line) {
        byte[] bytes = line.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length <= 75) {
            sb.append(line).append("\r\n");
            return;
        }
        int byteCount = 0;
        int i = 0;
        boolean firstLine = true;
        while (i < line.length()) {
            int cp = line.codePointAt(i);
            int cpBytes = Character.toString(cp).getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
            int limit = firstLine ? 75 : 74;
            if (byteCount + cpBytes > limit) {
                sb.append("\r\n ");
                byteCount = 1;
                firstLine = false;
            }
            sb.appendCodePoint(cp);
            byteCount += cpBytes;
            i += Character.charCount(cp);
        }
        sb.append("\r\n");
    }
}
