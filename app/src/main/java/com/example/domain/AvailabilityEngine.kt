package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

data class TimeShift(
    val startMinute: Int,
    val endMinute: Int
) {
    fun label(): String =
        "${ArgentinaTimeUtils.formatMinutes(startMinute)} a ${ArgentinaTimeUtils.formatMinutes(endMinute)} hs"
}

data class DaySchedule(
    val dayOfWeekIso: Int, // 1 = Lunes .. 7 = Domingo
    val isOpen: Boolean,
    val shifts: List<TimeShift>
)

data class SlotAvailability(
    val startMinute: Int,
    val endMinute: Int,
    val isAvailable: Boolean,
    val blockedReason: String? = null
) {
    val label: String get() = ArgentinaTimeUtils.formatMinutes(startMinute)
}

data class ExistingSlotInterval(
    val appointmentId: Long,
    val startMinute: Int,
    val endMinute: Int,
    val status: String
)

object AvailabilityEngine {

    const val DEFAULT_STEP_MINUTES = 30

    fun defaultSchedules(): List<DaySchedule> {
        val weekdayShifts = listOf(
            TimeShift(startMinute = 8 * 60, endMinute = 12 * 60),
            TimeShift(startMinute = 16 * 60, endMinute = 21 * 60)
        )
        val saturdayShifts = listOf(
            TimeShift(startMinute = 14 * 60, endMinute = 22 * 60)
        )
        return listOf(
            DaySchedule(1, true, weekdayShifts),
            DaySchedule(2, true, weekdayShifts),
            DaySchedule(3, true, weekdayShifts),
            DaySchedule(4, true, weekdayShifts),
            DaySchedule(5, true, weekdayShifts),
            DaySchedule(6, true, saturdayShifts),
            DaySchedule(7, false, emptyList())
        )
    }

    fun serializeSchedules(schedules: List<DaySchedule>): String {
        val arr = JSONArray()
        schedules.sortedBy { it.dayOfWeekIso }.forEach { day ->
            val obj = JSONObject().apply {
                put("day", day.dayOfWeekIso)
                put("open", day.isOpen)
                val shiftsArr = JSONArray()
                day.shifts.forEach { shift ->
                    shiftsArr.put(JSONObject().apply {
                        put("start", shift.startMinute)
                        put("end", shift.endMinute)
                    })
                }
                put("shifts", shiftsArr)
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun parseSchedules(json: String): List<DaySchedule> {
        if (json.isBlank()) return defaultSchedules()
        return try {
            val arr = JSONArray(json)
            val result = mutableListOf<DaySchedule>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val day = obj.getInt("day")
                val open = obj.optBoolean("open", false)
                val shiftsArr = obj.optJSONArray("shifts") ?: JSONArray()
                val shifts = mutableListOf<TimeShift>()
                for (j in 0 until shiftsArr.length()) {
                    val s = shiftsArr.getJSONObject(j)
                    val start = s.getInt("start")
                    val end = s.getInt("end")
                    if (end > start) {
                        shifts.add(TimeShift(start, end))
                    }
                }
                result.add(DaySchedule(day, open && shifts.isNotEmpty(), shifts))
            }
            if (result.size == 7) result.sortedBy { it.dayOfWeekIso } else defaultSchedules()
        } catch (_: Exception) {
            defaultSchedules()
        }
    }

    fun computeSlotsForDate(
        dateIso: String,
        serviceDurationMinutes: Int,
        schedules: List<DaySchedule>,
        existingAppointments: List<ExistingSlotInterval>,
        ignoreAppointmentId: Long? = null,
        stepMinutes: Int = DEFAULT_STEP_MINUTES,
        allowPastToday: Boolean = false
    ): List<SlotAvailability> {
        if (serviceDurationMinutes <= 0) return emptyList()
        val dow = ArgentinaTimeUtils.dayOfWeekIso(dateIso)
        val daySchedule = schedules.firstOrNull { it.dayOfWeekIso == dow }
        if (daySchedule == null || !daySchedule.isOpen || daySchedule.shifts.isEmpty()) {
            return emptyList()
        }

        val todayIso = ArgentinaTimeUtils.todayIso()
        if (dateIso < todayIso && !allowPastToday) {
            return emptyList()
        }
        val nowMin = if (dateIso == todayIso && !allowPastToday) {
            ArgentinaTimeUtils.currentMinuteOfDay()
        } else {
            -1
        }

        val activeBlocks = existingAppointments.filter {
            it.status != "CANCELADO" && it.appointmentId != ignoreAppointmentId
        }

        val step = if (serviceDurationMinutes < 30 && serviceDurationMinutes % 15 == 0) {
            15
        } else {
            stepMinutes
        }

        val slots = mutableListOf<SlotAvailability>()
        daySchedule.shifts.sortedBy { it.startMinute }.forEach { shift ->
            var cursor = shift.startMinute
            while (cursor + serviceDurationMinutes <= shift.endMinute) {
                val end = cursor + serviceDurationMinutes
                val isPast = nowMin >= 0 && cursor < nowMin
                val overlaps = activeBlocks.any { block ->
                    cursor < block.endMinute && end > block.startMinute
                }
                val reason = when {
                    isPast -> "Horario pasado"
                    overlaps -> "Ocupado"
                    else -> null
                }
                slots.add(
                    SlotAvailability(
                        startMinute = cursor,
                        endMinute = end,
                        isAvailable = !isPast && !overlaps,
                        blockedReason = reason
                    )
                )
                cursor += step
            }
        }
        return slots
    }

    fun validateSlotSelection(
        dateIso: String,
        startMinute: Int,
        durationMinutes: Int,
        schedules: List<DaySchedule>,
        existingAppointments: List<ExistingSlotInterval>,
        ignoreAppointmentId: Long? = null
    ): String? {
        val dow = ArgentinaTimeUtils.dayOfWeekIso(dateIso)
        val daySchedule = schedules.firstOrNull { it.dayOfWeekIso == dow }
            ?: return "Horario no configurado para este día."
        if (!daySchedule.isOpen || daySchedule.shifts.isEmpty()) {
            return "La barbería permanece cerrada los días ${ArgentinaTimeUtils.dayNameSpanish(dow)}."
        }
        val endMinute = startMinute + durationMinutes
        val fitsInShift = daySchedule.shifts.any { shift ->
            startMinute >= shift.startMinute && endMinute <= shift.endMinute
        }
        if (!fitsInShift) {
            return "El horario seleccionado excede el horario comercial de atención."
        }
        val hasOverlap = existingAppointments.any { block ->
            block.status != "CANCELADO" &&
                block.appointmentId != ignoreAppointmentId &&
                startMinute < block.endMinute &&
                endMinute > block.startMinute
        }
        if (hasOverlap) {
            return "Ya existe otro turno superpuesto en ese horario."
        }
        return null
    }
}
