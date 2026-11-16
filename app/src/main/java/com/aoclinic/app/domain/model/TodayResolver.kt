package com.aoclinic.app.domain.model

import java.time.Instant
import java.time.ZoneId

data class TodayState(
    val todayVisit: Visit?,
    val staleVisits: List<Visit>,
    val unfinishedSessions: List<Session>,
    val todaySessions: List<Session>
)

object TodayResolver {

    fun todayStart(now: Long, zone: ZoneId): Long {
        val zdt = Instant.ofEpochMilli(now).atZone(zone)
        return zdt.toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun lastActivityAt(visit: Visit, sessions: List<Session>, procedures: List<Procedure>): Long {
        var maxTime = maxOf(visit.updatedAt ?: 0L, visit.startedAt)

        val visitSessions = sessions.filter { it.visitId == visit.id }
        for (sess in visitSessions) {
            val sessTime = maxOf(sess.updatedAt ?: 0L, sess.createdAt)
            if (sessTime > maxTime) maxTime = sessTime
        }

        val visitProcedures = procedures.filter { proc ->
            proc.visitId == visit.id || visitSessions.any { s -> s.procedureId == proc.id }
        }
        for (proc in visitProcedures) {
            val procTime = maxOf(proc.updatedAt ?: 0L, proc.startedAt)
            if (procTime > maxTime) maxTime = procTime
        }

        return maxTime
    }

    fun isCurrent(
        visit: Visit,
        sessions: List<Session>,
        procedures: List<Procedure>,
        now: Long,
        zone: ZoneId
    ): Boolean {
        if (visit.status != VisitStatus.OPEN) return false
        val startOfDay = todayStart(now, zone)
        if (visit.startedAt >= startOfDay) return true
        val lastAct = lastActivityAt(visit, sessions, procedures)
        val sixHoursMs = 6 * 60 * 60 * 1000L
        return lastAct >= (now - sixHoursMs)
    }

    fun resolve(
        visits: List<Visit>,
        sessions: List<Session>,
        procedures: List<Procedure>,
        now: Long,
        zone: ZoneId
    ): TodayState {
        val openVisits = visits.filter { it.status == VisitStatus.OPEN }
        val currentVisits = openVisits.filter { isCurrent(it, sessions, procedures, now, zone) }
            .sortedByDescending { it.startedAt }

        val todayVisit = currentVisits.firstOrNull()

        val staleVisits = openVisits.filter { it.id != todayVisit?.id }

        val todayVisitId = todayVisit?.id
        val todaySessions = if (todayVisitId != null) {
            sessions.filter { it.visitId == todayVisitId }
        } else {
            emptyList()
        }

        val unfinishedSessions = sessions.filter { sess ->
            sess.status == SessionStatus.DRAFT && (todayVisitId == null || sess.visitId != todayVisitId)
        }

        return TodayState(
            todayVisit = todayVisit,
            staleVisits = staleVisits,
            unfinishedSessions = unfinishedSessions,
            todaySessions = todaySessions
        )
    }
}
