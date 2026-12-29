package com.example.data.model

enum class GlucoseUnit(val code: String, val symbolEn: String, val symbolAr: String) {
    MG_DL("MG_DL", "mg/dL", "ملغ/دل"),
    MMOL_L("MMOL_L", "mmol/L", "مليمول/ل");

    companion object {
        fun fromCode(code: String?): GlucoseUnit =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MG_DL
    }
}

enum class GlucoseMeasurementType(val code: String) {
    FASTING("FASTING"),
    BEFORE_MEAL("BEFORE_MEAL"),
    TWO_HOURS_AFTER_MEAL("TWO_HOURS_AFTER_MEAL"),
    BEFORE_SLEEP("BEFORE_SLEEP"),
    RANDOM("RANDOM");

    companion object {
        fun fromCode(code: String?): GlucoseMeasurementType =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: RANDOM
    }
}

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ARABIC("ar", true),
    ENGLISH("en", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ARABIC
    }
}

enum class AppThemeMode(val code: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromCode(code: String?): AppThemeMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM
    }
}

enum class HistoryCategory {
    ALL,
    GLUCOSE,
    BLOOD_PRESSURE
}

enum class DateRangeFilter {
    ALL,
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    CUSTOM_DATE
}
