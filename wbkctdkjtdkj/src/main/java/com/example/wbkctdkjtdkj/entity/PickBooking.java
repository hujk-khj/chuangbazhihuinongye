package com.example.wbkctdkjtdkj.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 线下入园采摘预约
 * 用户选择日期、时段与人数，后台按每日容量控制入园规模
 */
@Entity
@Table(name = "pick_booking", indexes = {
        @Index(name = "idx_pick_date", columnList = "visitDate"),
        @Index(name = "idx_pick_user", columnList = "userId")
})
public class PickBooking {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("M月d日");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 小程序账号 id，对应 app_user.id */
    @Column(nullable = false)
    private Long userId;

    /** 预约用户名，冗余保存便于后台直接展示 */
    @Column(nullable = false, length = 50)
    private String username;

    /** 入园日期 */
    @Column(nullable = false)
    private LocalDate visitDate;

    /** 时段：MORNING / AFTERNOON */
    @Column(nullable = false, length = 10)
    private String slot;

    /** 预约人数 */
    @Column(nullable = false)
    private Integer partySize;

    /** 预约果树，可空；为空表示园区统一安排 */
    @Column(length = 40)
    private String treeName;

    /** 状态：BOOKED / CANCELLED */
    @Column(nullable = false, length = 12)
    private String status;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public LocalDate getVisitDate() {
        return visitDate;
    }

    public void setVisitDate(LocalDate visitDate) {
        this.visitDate = visitDate;
    }

    public String getSlot() {
        return slot;
    }

    public void setSlot(String slot) {
        this.slot = slot;
    }

    public Integer getPartySize() {
        return partySize;
    }

    public void setPartySize(Integer partySize) {
        this.partySize = partySize;
    }

    public String getTreeName() {
        return treeName;
    }

    public void setTreeName(String treeName) {
        this.treeName = treeName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /** 页面展示：日期，如 12月3日 */
    public String getDateText() {
        return visitDate == null ? "" : visitDate.format(DATE_FORMATTER);
    }

    /** 页面展示：星期，如 周三 */
    public String getWeekdayText() {
        return weekdayText(visitDate);
    }

    /** 页面展示：2 小时时段，如 10:00-12:00 */
    public String getSlotText() {
        String start = slotStart();
        java.time.LocalTime begin = java.time.LocalTime.parse(start);
        return begin + "-" + begin.plusHours(2);
    }

    /** 页面展示：入园时段 */
    public String getTimeText() {
        return getSlotText();
    }

    /** 页面展示：预约时长 */
    public String getDurationText() {
        return "2 小时";
    }

    /** 兼容旧的 MORNING / AFTERNOON 数据，并统一为开始时间 */
    public String slotStart() {
        if ("MORNING".equalsIgnoreCase(slot)) {
            return "10:00";
        }
        if ("AFTERNOON".equalsIgnoreCase(slot)) {
            return "14:00";
        }
        if (slot != null && slot.matches("\\d{1,2}:\\d{2}")) {
            String[] parts = slot.split(":");
            return String.format("%02d:%s", Integer.parseInt(parts[0]), parts[1]);
        }
        return "10:00";
    }

    /** 页面展示：果树 */
    public String getTreeText() {
        return treeName == null || treeName.isBlank() ? "园区统一安排" : treeName;
    }

    public boolean isBooked() {
        return "BOOKED".equalsIgnoreCase(status);
    }

    public boolean isCancellable() {
        return isBooked() && visitDate != null && !visitDate.isBefore(LocalDate.now());
    }

    public String getStatusText() {
        return isBooked() ? "已预约" : "已取消";
    }

    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(DATE_TIME_FORMATTER);
    }

    public static String weekdayText(LocalDate date) {
        if (date == null) {
            return "";
        }
        DayOfWeek day = date.getDayOfWeek();
        return switch (day) {
            case MONDAY -> "周一";
            case TUESDAY -> "周二";
            case WEDNESDAY -> "周三";
            case THURSDAY -> "周四";
            case FRIDAY -> "周五";
            case SATURDAY -> "周六";
            case SUNDAY -> "周日";
        };
    }
}
