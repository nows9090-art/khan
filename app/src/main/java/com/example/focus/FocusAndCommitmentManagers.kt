package com.example.focus

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.AppPreferencesDataStore
import com.example.database.CommitmentLock
import com.example.database.FocusSession
import com.example.database.FocusSessionDao
import com.example.database.CommitmentLockDao
import com.example.service.FocusTimerForegroundService
import com.example.utils.PersianDateUtils
import kotlinx.coroutines.flow.Flow

class FocusSessionManager(
    private val context: Context,
    private val focusSessionDao: FocusSessionDao,
    private val prefs: AppPreferencesDataStore,
) {
    fun observeAllSessions(): Flow<List<FocusSession>> = focusSessionDao.observeAll()

    suspend fun getActiveSession(): FocusSession? {
        val latest = focusSessionDao.getLatestUnfinished() ?: return null
        val now = System.currentTimeMillis()
        if (now >= latest.endTimeMillis) {
            val completed = latest.copy(
                completed = true,
                actualFocusedMinutes = latest.targetDurationMinutes,
            )
            focusSessionDao.update(completed)
            prefs.clearActiveFocusState()
            return null
        }
        return latest
    }

    suspend fun startSession(
        title: String,
        durationMinutes: Int,
        blockedPackages: List<String>,
    ): FocusSession {
        val existing = getActiveSession()
        if (existing != null) return existing

        val now = System.currentTimeMillis()
        val endMillis = now + durationMinutes * 60_000L
        val session = FocusSession(
            title = title.ifBlank { "جلسه تمرکز عمیق" },
            targetDurationMinutes = durationMinutes,
            startTimeMillis = now,
            endTimeMillis = endMillis,
            completed = false,
            interrupted = false,
            interruptionCount = 0,
            actualFocusedMinutes = 0,
            blockedPackagesCsv = blockedPackages.joinToString(","),
            dateKey = PersianDateUtils.todayDateKey(),
        )
        val id = focusSessionDao.insert(session)
        val saved = session.copy(id = id)
        prefs.saveActiveFocusState(id, endMillis)
        startForegroundService(id, saved.title, endMillis)
        return saved
    }

    suspend fun recordInterruption(session: FocusSession) {
        focusSessionDao.update(
            session.copy(interruptionCount = session.interruptionCount + 1),
        )
    }

    suspend fun emergencyExitSession(session: FocusSession) {
        val now = System.currentTimeMillis()
        val actualMinutes = ((now - session.startTimeMillis) / 60_000L).toInt().coerceAtLeast(0)
        focusSessionDao.update(
            session.copy(
                interrupted = true,
                interruptionCount = session.interruptionCount + 1,
                actualFocusedMinutes = actualMinutes,
            ),
        )
        prefs.clearActiveFocusState()
        stopForegroundService()
    }

    suspend fun completeIfExpired() {
        getActiveSession()
    }

    suspend fun restoreAfterBoot() {
        val active = getActiveSession()
        if (active != null) {
            startForegroundService(active.id, active.title, active.endTimeMillis)
        }
    }

    private fun startForegroundService(sessionId: Long, title: String, endMillis: Long) {
        val intent = Intent(context, FocusTimerForegroundService::class.java).apply {
            action = FocusTimerForegroundService.ACTION_START
            putExtra(FocusTimerForegroundService.EXTRA_SESSION_ID, sessionId)
            putExtra(FocusTimerForegroundService.EXTRA_TITLE, title)
            putExtra(FocusTimerForegroundService.EXTRA_END_MILLIS, endMillis)
        }
        runCatching {
            ContextCompat.startForegroundService(context, intent)
        }
    }

    private fun stopForegroundService() {
        val intent = Intent(context, FocusTimerForegroundService::class.java).apply {
            action = FocusTimerForegroundService.ACTION_STOP
        }
        runCatching {
            context.startService(intent)
        }
    }
}

class CommitmentLockManager(
    private val commitmentLockDao: CommitmentLockDao,
    private val prefs: AppPreferencesDataStore,
) {
    fun observeActiveLock(): Flow<CommitmentLock?> = commitmentLockDao.observeActive()

    suspend fun getActiveLock(): CommitmentLock? {
        val lock = commitmentLockDao.getActive() ?: return null
        if (System.currentTimeMillis() >= lock.endTimeMillis) {
            commitmentLockDao.update(lock.copy(isActive = false))
            prefs.saveCommitmentEndMillis(0L)
            return null
        }
        return lock
    }

    suspend fun activateLock(
        title: String,
        durationMinutes: Int,
        coolingOffSeconds: Int = 20,
    ): CommitmentLock {
        val now = System.currentTimeMillis()
        val endMillis = now + durationMinutes * 60_000L
        val existing = getActiveLock()
        if (existing != null) {
            commitmentLockDao.update(existing.copy(isActive = false))
        }
        val lock = CommitmentLock(
            title = title.ifBlank { "قفل تعهد شخصی" },
            startTimeMillis = now,
            endTimeMillis = endMillis,
            isActive = true,
            coolingOffSeconds = coolingOffSeconds,
            brokenEarly = false,
        )
        val id = commitmentLockDao.insert(lock)
        prefs.saveCommitmentEndMillis(endMillis)
        return lock.copy(id = id)
    }

    suspend fun breakLockAfterCoolingOff(lock: CommitmentLock) {
        commitmentLockDao.update(
            lock.copy(
                isActive = false,
                brokenEarly = true,
            ),
        )
        prefs.saveCommitmentEndMillis(0L)
    }
}
