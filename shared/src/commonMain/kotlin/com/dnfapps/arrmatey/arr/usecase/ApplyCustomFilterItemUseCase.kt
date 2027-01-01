package com.dnfapps.arrmatey.arr.usecase

import com.dnfapps.arrmatey.arr.api.client.formatInstantString
import com.dnfapps.arrmatey.arr.api.model.CustomFilterItem
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class ApplyCustomFilterItemUseCase {
    operator fun invoke(
        itemValue: Any?,
        filter: CustomFilterItem,
    ): Boolean {
        val filterValue = filter.value
        return when (filter.type) {
            "equal", "is" -> compareEqual(itemValue, filterValue)
            "notEqual", "isNot" -> !compareEqual(itemValue, filterValue)
            "contains" -> compareContains(itemValue, filterValue)
            "doesNotContain" -> !compareContains(itemValue, filterValue)
            "startsWith" -> (itemValue as? String)?.startsWith(filterValue.asString(), ignoreCase = true) == true
            "doesNotStartWith" -> (itemValue as? String)?.startsWith(filterValue.asString(), ignoreCase = true) == false
            "endsWith" -> (itemValue as? String)?.endsWith(filterValue.asString(), ignoreCase = true) == true
            "doesNotEndWith" -> (itemValue as? String)?.endsWith(filterValue.asString(), ignoreCase = true) == false
            "greaterThan" -> compareNumber(itemValue, filterValue) { it > 0 }
            "greaterThanOrEqual" -> compareNumber(itemValue, filterValue) { it >= 0 }
            "lessThan" -> compareNumber(itemValue, filterValue) { it < 0 }
            "lessThanOrEqual" -> compareNumber(itemValue, filterValue) { it <= 0 }
            "between" -> compareBetween(itemValue, filterValue, inclusive = true)
            "notBetween" -> compareBetween(itemValue, filterValue, inclusive = false)
            "inLast", "notInLast", "inNext", "notInNext" -> compareDate(itemValue, filterValue, filter.type)
            "before", "after", "on", "notOn" -> compareAbsoluteDate(itemValue, filterValue, filter.type)
            else -> true
        }
    }

    private fun compareEqual(
        itemValue: Any?,
        filterValue: JsonElement,
    ): Boolean {
        if (itemValue == null) return filterValue is JsonPrimitive && filterValue.content == "null"

        return when (filterValue) {
            is JsonPrimitive -> {
                val bool = filterValue.booleanOrNull
                if (bool != null) {
                    if (itemValue is Boolean) {
                        itemValue == bool
                    } else {
                        itemValue.toString().equals(bool.toString(), ignoreCase = true)
                    }
                } else {
                    val num = filterValue.doubleOrNull
                    if (num != null) {
                        (itemValue as? Number)?.toDouble() == num
                    } else {
                        itemValue.toString().equals(filterValue.content, ignoreCase = true)
                    }
                }
            }
            is JsonArray -> {
                val list = filterValue.map { it.asString().lowercase() }
                if (itemValue is List<*>) {
                    itemValue.any { it.toString().lowercase() in list }
                } else {
                    itemValue.toString().lowercase() in list
                }
            }
            else -> false
        }
    }

    private fun compareContains(
        itemValue: Any?,
        filterValue: JsonElement,
    ): Boolean {
        if (itemValue == null) return false

        val filterValues: List<String> =
            when (filterValue) {
                is JsonArray -> filterValue.map { it.asString().lowercase() }
                else -> listOf(filterValue.asString().lowercase())
            }

        val itemStrings: List<String> =
            when (itemValue) {
                is List<*> -> itemValue.map { it.toString().lowercase() }
                else -> listOf(itemValue.toString().lowercase())
            }

        return filterValues.any { filterStr ->
            itemStrings.any { itemStr -> itemStr.contains(filterStr) }
        }
    }

    private fun compareNumber(
        itemValue: Any?,
        filterValue: JsonElement,
        predicate: (Double) -> Boolean,
    ): Boolean {
        val itemNum = (itemValue as? Number)?.toDouble() ?: return false
        val filterNum = filterValue.asDouble() ?: return false
        return predicate(itemNum - filterNum)
    }

    private fun compareBetween(
        itemValue: Any?,
        filterValue: JsonElement,
        inclusive: Boolean,
    ): Boolean {
        val itemNum = (itemValue as? Number)?.toDouble() ?: return false
        val array = filterValue as? JsonArray ?: return false
        if (array.size < 2) return false
        val min = array[0].asDouble() ?: return false
        val max = array[1].asDouble() ?: return false
        return if (inclusive) {
            itemNum in min..max
        } else {
            itemNum !in min..max
        }
    }

    private fun compareDate(
        itemValue: Any?,
        filterValue: JsonElement,
        filterType: String,
    ): Boolean {
        val unwrappedFilter =
            when (filterValue) {
                is JsonArray -> filterValue.firstOrNull() ?: filterValue
                else -> filterValue
            }
        val filterObj = unwrappedFilter as? JsonObject ?: return false
        val value = filterObj["value"]?.jsonPrimitive?.doubleOrNull ?: return false
        val timeUnit = filterObj["time"]?.jsonPrimitive?.content ?: "days"

        if (itemValue is LocalDate) {
            val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
            val daysOffset =
                when (timeUnit) {
                    "weeks" -> (value * 7).toInt()
                    "months" -> (value * 30).toInt()
                    "days" -> value.toInt()
                    "hours" -> (value / 24.0).toInt()
                    else -> value.toInt()
                }
            val pastBound = today.minus(daysOffset, DateTimeUnit.DAY)
            val futureBound = today.plus(daysOffset, DateTimeUnit.DAY)
            return when (filterType) {
                "inLast" -> itemValue in pastBound..today
                "notInLast" -> itemValue < pastBound || itemValue > today
                "inNext" -> itemValue in today..futureBound
                "notInNext" -> itemValue < today || itemValue > futureBound
                else -> true
            }
        }

        val itemInstant: Instant =
            when (itemValue) {
                is Long -> Instant.fromEpochMilliseconds(itemValue)
                is Instant -> itemValue
                else -> return false
            }

        val now = Clock.System.now()

        val duration: Duration =
            when (timeUnit) {
                "seconds" -> value.seconds
                "minutes" -> value.minutes
                "hours" -> value.hours
                "days" -> value.days
                "weeks" -> (value * 7).days
                "months" -> (value * 30).days // Approximate
                else -> value.days
            }

        return when (filterType) {
            "inLast" -> itemInstant >= now.minus(duration) && itemInstant <= now
            "notInLast" -> itemInstant < now.minus(duration) || itemInstant > now
            "inNext" -> itemInstant >= now && itemInstant <= now.plus(duration)
            "notInNext" -> itemInstant < now || itemInstant > now.plus(duration)
            else -> true
        }
    }

    private fun compareAbsoluteDate(
        itemValue: Any?,
        filterValue: JsonElement,
        filterType: String,
    ): Boolean {
        val targetRaw = filterValue.asString().takeIf { it.isNotBlank() } ?: return false
        if (itemValue is LocalDate) {
            val targetDate = parseUtcLocalDate(targetRaw) ?: return false
            return when (filterType) {
                "before" -> itemValue < targetDate
                "after" -> itemValue > targetDate
                "on" -> itemValue == targetDate
                "notOn" -> itemValue != targetDate
                else -> true
            }
        }
        val itemInstant =
            when (itemValue) {
                is Instant -> itemValue
                is Long -> Instant.fromEpochMilliseconds(itemValue)
                else -> return false
            }
        val targetInstant = runCatching { Instant.parse(formatInstantString(targetRaw)) }.getOrNull() ?: return false
        return when (filterType) {
            "before" -> itemInstant < targetInstant
            "after" -> itemInstant > targetInstant
            "on" -> itemInstant.toLocalDateTime(TimeZone.UTC).date == targetInstant.toLocalDateTime(TimeZone.UTC).date
            "notOn" -> itemInstant.toLocalDateTime(TimeZone.UTC).date != targetInstant.toLocalDateTime(TimeZone.UTC).date
            else -> true
        }
    }

    private fun parseUtcLocalDate(raw: String): LocalDate? = runCatching { LocalDate.parse(raw.trim().take(10)) }.getOrNull()
        ?: runCatching { Instant.parse(formatInstantString(raw)).toLocalDateTime(TimeZone.UTC).date }.getOrNull()

    private fun JsonElement.asString(): String = when (this) {
        is JsonPrimitive -> this.content
        is JsonArray -> this.firstOrNull()?.asString() ?: ""
        else -> ""
    }

    private fun JsonElement.asDouble(): Double? = when (this) {
        is JsonPrimitive -> this.doubleOrNull
        is JsonArray -> this.firstOrNull()?.asDouble()
        else -> null
    }
}
