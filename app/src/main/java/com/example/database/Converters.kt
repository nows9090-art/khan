package com.example.database

import androidx.room.TypeConverter
import com.example.domain.AttemptOutcome
import com.example.domain.BlockReason
import com.example.domain.InsightActionType
import com.example.domain.InsightSeverity
import com.example.domain.MissionType
import com.example.domain.ProtectionMode

class AppikdiaTypeConverters {
    @TypeConverter
    fun fromProtectionMode(value: ProtectionMode): String = value.name

    @TypeConverter
    fun toProtectionMode(value: String): ProtectionMode =
        runCatching { ProtectionMode.valueOf(value) }.getOrDefault(ProtectionMode.NONE)

    @TypeConverter
    fun fromAttemptOutcome(value: AttemptOutcome): String = value.name

    @TypeConverter
    fun toAttemptOutcome(value: String): AttemptOutcome =
        runCatching { AttemptOutcome.valueOf(value) }.getOrDefault(AttemptOutcome.CANCELLED)

    @TypeConverter
    fun fromBlockReason(value: BlockReason): String = value.name

    @TypeConverter
    fun toBlockReason(value: String): BlockReason =
        runCatching { BlockReason.valueOf(value) }.getOrDefault(BlockReason.NONE)

    @TypeConverter
    fun fromMissionType(value: MissionType): String = value.name

    @TypeConverter
    fun toMissionType(value: String): MissionType =
        runCatching { MissionType.valueOf(value) }.getOrDefault(MissionType.COMPLETE_FOCUS_25_MIN)

    @TypeConverter
    fun fromInsightSeverity(value: InsightSeverity): String = value.name

    @TypeConverter
    fun toInsightSeverity(value: String): InsightSeverity =
        runCatching { InsightSeverity.valueOf(value) }.getOrDefault(InsightSeverity.INFO)

    @TypeConverter
    fun fromInsightActionType(value: InsightActionType): String = value.name

    @TypeConverter
    fun toInsightActionType(value: String): InsightActionType =
        runCatching { InsightActionType.valueOf(value) }.getOrDefault(InsightActionType.NONE)
}
