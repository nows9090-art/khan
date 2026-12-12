package com.example.domain

enum class ProtectionMode(val labelFa: String) {
    NONE("آزاد"),
    SMART_DELAY("تأخیر هوشمند"),
    FULL_BLOCK("مسدودسازی کامل"),
    SCHEDULED_BLOCK("مسدودسازی زمان‌بندی‌شده"),
    DAILY_LIMIT("محدودیت روزانه"),
}

enum class DelayPreset(val seconds: Int, val labelFa: String) {
    NONE(0, "بدون تأخیر"),
    SEC_5(5, "۵ ثانیه"),
    SEC_10(10, "۱۰ ثانیه"),
    SEC_15(15, "۱۵ ثانیه"),
    SEC_30(30, "۳۰ ثانیه"),
    SEC_60(60, "۶۰ ثانیه"),
    MIN_2(120, "۲ دقیقه"),
    CUSTOM(-1, "زمان دلخواه"),
}

enum class AttemptOutcome(val labelFa: String) {
    CANCELLED("انصراف آگاهانه"),
    PROCEEDED_AFTER_DELAY("ورود پس از تأخیر"),
    BLOCKED("مسدودشده"),
    EMERGENCY_OVERRIDE("دسترسی اضطراری"),
}

enum class BlockReason(val labelFa: String) {
    NONE("بدون محدودیت"),
    PERMANENT_BLOCK("مسدودسازی دائمی"),
    SCHEDULED_WINDOW("بازه زمان‌بندی‌شده"),
    SLEEP_HOURS("ساعات خواب"),
    DAILY_LIMIT_EXCEEDED("اتمام سهمیه روزانه"),
    FOCUS_MODE("حالت تمرکز فعال"),
    SMART_DELAY("تأخیر هوشمند"),
}

enum class MissionType {
    SOCIAL_FREE_30_MIN,
    NO_TOP_APP_60_MIN,
    COMPLETE_FOCUS_25_MIN,
    REDUCE_DISTRACTING_20_PCT,
    SLEEP_HOURS_DISCIPLINE,
    RESIST_LAUNCH_3_TIMES,
}

enum class InsightSeverity {
    INFO,
    WARNING,
    POSITIVE,
}

enum class InsightActionType {
    SET_DELAY_30S,
    START_FOCUS_25M,
    ENABLE_SLEEP_LIMIT,
    VIEW_REPORTS,
    NONE,
}

enum class ReportPeriod(val labelFa: String) {
    DAILY("روزانه"),
    WEEKLY("هفتگی"),
    MONTHLY("ماهانه"),
}

enum class AppFilter(val labelFa: String) {
    ALL("همه"),
    PROTECTED("محافظت‌شده"),
    SOCIAL_DISTRACTING("شبکه‌های اجتماعی"),
    BLOCKED("مسدودشده"),
}
