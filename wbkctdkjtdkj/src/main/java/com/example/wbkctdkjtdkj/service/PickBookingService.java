package com.example.wbkctdkjtdkj.service;

import com.example.wbkctdkjtdkj.dto.PickBookingForm;
import com.example.wbkctdkjtdkj.entity.AppUser;
import com.example.wbkctdkjtdkj.entity.PickBooking;
import com.example.wbkctdkjtdkj.entity.PickCapacity;
import com.example.wbkctdkjtdkj.repository.AppUserRepository;
import com.example.wbkctdkjtdkj.repository.PickBookingRepository;
import com.example.wbkctdkjtdkj.repository.PickCapacityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 线下入园采摘预约
 * 开放时间 10:00-20:00，按 2 小时分段；所有时段共享当天的总入园人数（默认 20 人）
 */
@Service
public class PickBookingService {

    public static final String STATUS_BOOKED = "BOOKED";
    public static final String STATUS_CANCELLED = "CANCELLED";

    /** 每天 10:00-20:00，每 2 小时一个时段 */
    private static final List<String> SLOT_STARTS =
            List.of("10:00", "12:00", "14:00", "16:00", "18:00");
    /** 默认全天可入园人数 */
    private static final int DEFAULT_LIMIT = 20;
    /** 小程序可预约的天数窗口 */
    private static final int WINDOW_DAYS = 14;
    /** 单个账号一次最多预约人数 */
    private static final int MAX_PARTY_SIZE = 6;

    private final PickBookingRepository bookingRepository;
    private final PickCapacityRepository capacityRepository;
    private final AppUserRepository appUserRepository;

    public PickBookingService(PickBookingRepository bookingRepository,
                              PickCapacityRepository capacityRepository,
                              AppUserRepository appUserRepository) {
        this.bookingRepository = bookingRepository;
        this.capacityRepository = capacityRepository;
        this.appUserRepository = appUserRepository;
    }

    /** 小程序：查询未来 14 天的全天余量 */
    public List<Map<String, Object>> options() {
        return buildDays();
    }

    /** 小程序：提交预约 */
    @Transactional
    public PickBooking book(PickBookingForm form) {
        if (form == null || form.getUserId() == null) {
            throw new IllegalArgumentException("请先登录后再预约");
        }
        AppUser user = appUserRepository.findById(form.getUserId())
                .orElseThrow(() -> new IllegalArgumentException("账号不存在，请重新登录"));
        if (user.isFarmer() && !user.isApproved()) {
            throw new IllegalArgumentException("农户账号尚未通过审核，暂不能预约");
        }

        LocalDate date;
        try {
            date = LocalDate.parse(form.getVisitDate());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("请选择正确的入园日期");
        }
        LocalDate today = LocalDate.now();
        if (date.isBefore(today)) {
            throw new IllegalArgumentException("不能预约过去的日期");
        }
        if (date.isAfter(today.plusDays(WINDOW_DAYS - 1L))) {
            throw new IllegalArgumentException("目前只开放未来 14 天的预约");
        }

        String slot = normalizeSlot(form.getSlot());
        int partySize = form.getPartySize() == null ? 1 : form.getPartySize();
        if (partySize < 1 || partySize > MAX_PARTY_SIZE) {
            throw new IllegalArgumentException("单次预约人数需在 1-" + MAX_PARTY_SIZE + " 人之间");
        }

        if (bookingRepository.existsByUserIdAndVisitDateAndStatus(
                user.getId(), date, STATUS_BOOKED)) {
            throw new IllegalArgumentException("同一天只能预约一次，可在“我的预约”中查看");
        }

        PickCapacity capacity = capacityRepository.findByVisitDate(date).orElse(null);
        if (capacity != null && Boolean.TRUE.equals(capacity.getClosed())) {
            throw new IllegalArgumentException("该日期已闭园，请选择其他日期");
        }
        int limit = capacity == null ? DEFAULT_LIMIT : safeLimit(capacity.getDailyLimit());
        int used = bookingRepository.findByVisitDateAndStatus(date, STATUS_BOOKED)
                .stream()
                .mapToInt(b -> b.getPartySize() == null ? 0 : b.getPartySize())
                .sum();
        if (used + partySize > limit) {
            throw new IllegalArgumentException("当天预约人数已满，请选择其他日期");
        }

        String treeName = form.getTreeName() == null ? "" : form.getTreeName().trim();
        if (treeName.length() > 40) {
            treeName = treeName.substring(0, 40);
        }

        PickBooking booking = new PickBooking();
        booking.setUserId(user.getId());
        booking.setUsername(user.getUsername());
        booking.setVisitDate(date);
        booking.setSlot(slot);
        booking.setPartySize(partySize);
        booking.setTreeName(treeName);
        booking.setStatus(STATUS_BOOKED);
        booking.setCreatedAt(LocalDateTime.now());
        return bookingRepository.save(booking);
    }

    /** 小程序：我的预约 */
    public List<PickBooking> listMine(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("请先登录后再查看预约");
        }
        return bookingRepository.findByUserIdOrderByVisitDateDescCreatedAtDesc(userId);
    }

    /** 小程序：取消预约 */
    @Transactional
    public void cancel(Long id, Long userId) {
        PickBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("预约不存在或已被删除"));
        if (userId == null || !userId.equals(booking.getUserId())) {
            throw new IllegalArgumentException("只能取消自己的预约");
        }
        if (!booking.isBooked()) {
            throw new IllegalArgumentException("该预约已经取消");
        }
        if (booking.getVisitDate() != null && booking.getVisitDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("已过入园日期，无法取消");
        }
        booking.setStatus(STATUS_CANCELLED);
    }

    /** 后台：取消预约并释放名额 */
    @Transactional
    public void cancelByAdmin(Long id) {
        PickBooking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("预约不存在或已被删除"));
        if (!booking.isBooked()) {
            throw new IllegalArgumentException("该预约已经取消");
        }
        booking.setStatus(STATUS_CANCELLED);
    }

    /** 后台：全部预约明细 */
    public List<PickBooking> allBookings() {
        return bookingRepository.findAllByOrderByVisitDateAscSlotAscCreatedAtAsc();
    }

    /** 后台：设置某天的全天入园总人数 */
    @Transactional
    public void saveCapacity(String dateText, int dailyLimit, boolean closed) {
        LocalDate date;
        try {
            date = LocalDate.parse(dateText);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("请选择正确的日期");
        }
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("不能调整过去日期的容量");
        }
        if (dailyLimit < 0 || dailyLimit > 500) {
            throw new IllegalArgumentException("全天入园人数需在 0-500 人之间");
        }

        PickCapacity capacity = capacityRepository.findByVisitDate(date).orElseGet(() -> {
            PickCapacity created = new PickCapacity();
            created.setVisitDate(date);
            return created;
        });
        capacity.setDailyLimit(dailyLimit);
        capacity.setClosed(closed);
        capacity.setUpdatedAt(LocalDateTime.now());
        capacityRepository.save(capacity);
    }

    /** 后台：工作台统计 + 14 天容量表 + 错峰建议 */
    public Map<String, Object> dashboard() {
        LocalDate today = LocalDate.now();
        List<PickBooking> active = bookingRepository
                .findByVisitDateBetweenAndStatusOrderByVisitDateAscSlotAsc(
                        today.minusDays(30), today.plusDays(29), STATUS_BOOKED);

        int todayParties = 0;
        int todayVisitors = 0;
        int weekVisitors = 0;
        int upcomingParties = 0;
        LocalDate weekEnd = today.plusDays(6);
        for (PickBooking booking : active) {
            int party = booking.getPartySize() == null ? 0 : booking.getPartySize();
            if (today.equals(booking.getVisitDate())) {
                todayParties++;
                todayVisitors += party;
            }
            if (!booking.getVisitDate().isBefore(today)) {
                upcomingParties++;
                if (!booking.getVisitDate().isAfter(weekEnd)) {
                    weekVisitors += party;
                }
            }
        }

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("todayParties", todayParties);
        stats.put("todayVisitors", todayVisitors);
        stats.put("weekVisitors", weekVisitors);
        stats.put("upcomingParties", upcomingParties);

        List<Map<String, Object>> days = buildDays();
        List<String> recommendations = buildRecommendations(days, active);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stats", stats);
        result.put("days", days);
        result.put("recommendations", recommendations);
        return result;
    }

    /** 小程序接口用的预约视图 */
    public Map<String, Object> view(PickBooking booking) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", booking.getId());
        data.put("visitDate", booking.getVisitDate() == null ? "" : booking.getVisitDate().toString());
        data.put("dateText", booking.getDateText());
        data.put("weekdayText", booking.getWeekdayText());
        data.put("slotText", booking.getSlotText());
        data.put("timeText", booking.getTimeText());
        data.put("durationText", booking.getDurationText());
        data.put("partySize", booking.getPartySize());
        data.put("treeText", booking.getTreeText());
        data.put("statusText", booking.getStatusText());
        data.put("booked", booking.isBooked());
        data.put("cancellable", booking.isCancellable());
        data.put("createdAtText", booking.getCreatedAtText());
        return data;
    }

    /**
     * 生成未来 14 天容量表
     * 每天所有 2 小时时段共享同一个全天总人数
     */
    private List<Map<String, Object>> buildDays() {
        LocalDate today = LocalDate.now();
        LocalDate end = today.plusDays(WINDOW_DAYS - 1L);
        Map<LocalDate, PickCapacity> capacityMap = new HashMap<>();
        for (PickCapacity capacity : capacityRepository.findByVisitDateBetweenOrderByVisitDateAsc(today, end)) {
            capacityMap.put(capacity.getVisitDate(), capacity);
        }

        Map<String, Integer> usedMap = new HashMap<>();
        for (PickBooking booking : bookingRepository
                .findByVisitDateBetweenAndStatusOrderByVisitDateAscSlotAsc(today, end, STATUS_BOOKED)) {
            int party = booking.getPartySize() == null ? 0 : booking.getPartySize();
            usedMap.merge(booking.getVisitDate().toString(), party, Integer::sum);
        }

        List<Map<String, Object>> days = new ArrayList<>();
        for (int i = 0; i < WINDOW_DAYS; i++) {
            LocalDate date = today.plusDays(i);
            PickCapacity capacity = capacityMap.get(date);
            int dailyLimit = capacity == null ? DEFAULT_LIMIT : safeLimit(capacity.getDailyLimit());
            boolean closed = capacity != null && Boolean.TRUE.equals(capacity.getClosed());
            int dailyBooked = usedMap.getOrDefault(date.toString(), 0);
            int totalLeft = Math.max(0, dailyLimit - dailyBooked);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", date.toString());
            row.put("dateText", date.getMonthValue() + "月" + date.getDayOfMonth() + "日");
            row.put("dayText", String.format("%02d", date.getDayOfMonth()));
            row.put("monthText", date.getMonthValue() + "月");
            row.put("weekdayText", PickBooking.weekdayText(date));
            row.put("dailyLimit", dailyLimit);
            row.put("dailyBooked", dailyBooked);
            row.put("totalLeft", totalLeft);
            row.put("closed", closed);
            row.put("full", closed || totalLeft <= 0);
            row.put("statusText", dayStatusText(closed, totalLeft, dailyLimit));
            days.add(row);
        }
        return days;
    }

    /** 根据预约分布生成错峰建议 */
    private List<String> buildRecommendations(List<Map<String, Object>> days, List<PickBooking> active) {
        List<String> recommendations = new ArrayList<>();

        List<Map<String, Object>> openDays = days.stream()
                .filter(day -> !Boolean.TRUE.equals(day.get("closed")))
                .sorted(Comparator.comparingInt(day -> -intValue(day.get("totalLeft"))))
                .limit(3)
                .toList();
        for (Map<String, Object> day : openDays) {
            recommendations.add(day.get("dateText") + " " + day.get("weekdayText")
                    + "：全天余 " + day.get("totalLeft") + " 位（10:00-20:00），适合优先安排入园");
        }

        long fullDays = days.stream().filter(day -> Boolean.TRUE.equals(day.get("full"))).count();
        if (fullDays > 0) {
            recommendations.add("未来 14 天有 " + fullDays + " 天已约满，建议引导用户改约余量较多的日期");
        }

        // 统计各 2 小时时段的预约人数，找出最集中的时段
        Map<String, Integer> slotVisitors = new HashMap<>();
        for (PickBooking booking : active) {
            int party = booking.getPartySize() == null ? 0 : booking.getPartySize();
            slotVisitors.merge(booking.getSlotText(), party, Integer::sum);
        }
        slotVisitors.entrySet().stream()
                .filter(entry -> entry.getValue() > 0)
                .max(Map.Entry.comparingByValue())
                .ifPresent(entry -> recommendations.add("近期 " + entry.getKey()
                        + " 预约最集中，建议引导游客选择其他 2 小时时段"));

        // 按星期统计近期预约人数，找出最集中的一天
        Map<DayOfWeek, Integer> weekdayVisitors = new HashMap<>();
        for (PickBooking booking : active) {
            if (booking.getVisitDate() == null) {
                continue;
            }
            int party = booking.getPartySize() == null ? 0 : booking.getPartySize();
            weekdayVisitors.merge(booking.getVisitDate().getDayOfWeek(), party, Integer::sum);
        }
        DayOfWeek busiest = weekdayVisitors.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
        if (busiest != null && weekdayVisitors.get(busiest) > 0) {
            recommendations.add("近期 " + PickBooking.weekdayText(nextDateOfWeek(busiest))
                    + " 预约最集中，团队采摘建议错峰安排到其他日期");
        }
        if (recommendations.isEmpty()) {
            recommendations.add("当前预约量较少，全天各时段余量充足，可按用户需求灵活安排");
        }
        return recommendations;
    }

    private LocalDate nextDateOfWeek(DayOfWeek dayOfWeek) {
        LocalDate date = LocalDate.now();
        while (date.getDayOfWeek() != dayOfWeek) {
            date = date.plusDays(1);
        }
        return date;
    }

    /** 只接受 10:00-20:00 之间的 2 小时时段 */
    private String normalizeSlot(String slotName) {
        if (slotName == null) {
            throw new IllegalArgumentException("请选择入园时段");
        }
        String value = slotName.trim();
        if ("上午".equals(value) || "MORNING".equalsIgnoreCase(value)) {
            return "10:00";
        }
        if ("下午".equals(value) || "AFTERNOON".equalsIgnoreCase(value)) {
            return "14:00";
        }
        String normalized = value;
        if (value.matches("\\d{1,2}")) {
            normalized = String.format("%02d:00", Integer.parseInt(value));
        }
        if (SLOT_STARTS.contains(normalized)) {
            return normalized;
        }
        throw new IllegalArgumentException("请选择 10:00-20:00 之间的 2 小时时段");
    }

    private int safeLimit(Integer value) {
        return value == null ? DEFAULT_LIMIT : Math.max(0, value);
    }

    private String dayStatusText(boolean closed, int totalLeft, int totalLimit) {
        if (closed) {
            return "已闭园";
        }
        if (totalLeft <= 0) {
            return "已约满";
        }
        if (totalLimit > 0 && totalLeft * 100 / totalLimit <= 20) {
            return "余量紧张";
        }
        return "可预约";
    }

    private int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }
}
