package com.dnfapps.arrmatey.arr.api.model

import com.dnfapps.arrmatey.instances.model.InstanceType
import dev.icerock.moko.resources.StringResource
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

sealed interface CalendarItem {
    val instanceId: Long?
    val instanceIds: List<Long>
        get() = listOfNotNull(instanceId)
    val calendarId: Long

    fun getCalendarDates(): List<Instant>

    fun getCalendarLocalDates(timeZone: TimeZone = TimeZone.currentSystemDefault()): List<LocalDate> = getCalendarDates().map { it.toLocalDateTime(timeZone).date }.distinct()

    val notificationScheduledTime: Instant?
    val notificationMessage: String
    val notificationReleaseType: StringResource? get() = null

    val associatedType: InstanceType?
        get() = (this as? InstanceTypeIdentifiable)?.instanceType
}
