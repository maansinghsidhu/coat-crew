package com.northfield.coatcrew.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.northfield.coatcrew.MainActivity
import com.northfield.coatcrew.R
import com.northfield.coatcrew.domain.model.JobTimerState
import com.northfield.coatcrew.domain.model.TimerPhase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

class JobTimerCoordinator(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val timerPrefs = appContext.getSharedPreferences(TIMER_PREFS, Context.MODE_PRIVATE)
    private var tickerJob: Job? = null

    private val _timerState = MutableStateFlow(restoreTimerState())
    val timerState: StateFlow<JobTimerState> = _timerState.asStateFlow()

    fun ensureNotificationChannel() {
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.timer_notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = appContext.getString(R.string.timer_notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun toggleRunning() {
        val currentlyRunning = _timerState.value.isRunning
        if (currentlyRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        if (_timerState.value.isRunning) return
        _timerState.update { it.copy(isRunning = true) }
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                _timerState.update { state ->
                    if (!state.isRunning) {
                        state
                    } else if (state.phase == TimerPhase.PREP) {
                        state.copy(prepElapsedSeconds = state.prepElapsedSeconds + 1L)
                    } else {
                        state.copy(coatElapsedSeconds = state.coatElapsedSeconds + 1L)
                    }
                }
                persistTimerState()
                postOngoingNotification()
            }
        }
        persistTimerState()
        postOngoingNotification()
    }

    fun pause() {
        _timerState.update { it.copy(isRunning = false) }
        tickerJob?.cancel()
        tickerJob = null
        persistTimerState()
        postOngoingNotification()
    }

    fun switchPhase() {
        _timerState.update { state ->
            val next = if (state.phase == TimerPhase.PREP) TimerPhase.SPRAY_COAT else TimerPhase.PREP
            state.copy(phase = next)
        }
        persistTimerState()
        postOngoingNotification()
    }

    fun reset() {
        tickerJob?.cancel()
        tickerJob = null
        _timerState.update {
            JobTimerState(areaCoveredSqFt = it.areaCoveredSqFt)
        }
        persistTimerState()
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        }
    }

    fun setAreaCoveredSqFt(areaSqFt: Double) {
        _timerState.update { it.copy(areaCoveredSqFt = areaSqFt.coerceIn(20.0, 20000.0)) }
        persistTimerState()
    }

    private fun persistTimerState() {
        val state = _timerState.value
        timerPrefs.edit()
            .putBoolean("running", state.isRunning)
            .putString("phase", state.phase.name)
            .putLong("prep_sec", state.prepElapsedSeconds)
            .putLong("coat_sec", state.coatElapsedSeconds)
            .putFloat("area_sqft", state.areaCoveredSqFt.toFloat())
            .apply()
    }

    private fun restoreTimerState(): JobTimerState {
        val phaseName = timerPrefs.getString("phase", TimerPhase.PREP.name) ?: TimerPhase.PREP.name
        val phase = runCatching { TimerPhase.valueOf(phaseName) }.getOrDefault(TimerPhase.PREP)
        return JobTimerState(
            isRunning = false,
            phase = phase,
            prepElapsedSeconds = timerPrefs.getLong("prep_sec", 0L),
            coatElapsedSeconds = timerPrefs.getLong("coat_sec", 0L),
            areaCoveredSqFt = timerPrefs.getFloat("area_sqft", 450.0f).toDouble(),
        )
    }

    // Zero-permission policy: avoid POST_NOTIFICATIONS runtime prompt; post only if permitted/enabled.
    @SuppressLint("MissingPermission", "NotificationPermission")
    private fun postOngoingNotification() {
        val manager = NotificationManagerCompat.from(appContext)
        val hasPerm =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm || !manager.areNotificationsEnabled()) return

        val state = _timerState.value
        val phaseLabel = if (state.phase == TimerPhase.PREP) {
            appContext.getString(R.string.timer_phase_prep)
        } else {
            appContext.getString(R.string.timer_phase_spray)
        }
        val elapsed = state.totalElapsedSeconds
        val mins = elapsed / 60
        val secs = elapsed % 60
        val timeText = String.format(Locale.US, "%02d:%02d", mins, secs)

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_OPEN_TIMER
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            appContext,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleIntent = Intent(appContext, JobTimerActionReceiver::class.java).apply {
            action = ACTION_TIMER_TOGGLE
        }
        val togglePending = PendingIntent.getBroadcast(
            appContext,
            11,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val switchIntent = Intent(appContext, JobTimerActionReceiver::class.java).apply {
            action = ACTION_TIMER_SWITCH_PHASE
        }
        val switchPending = PendingIntent.getBroadcast(
            appContext,
            12,
            switchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleLabel = if (state.isRunning) {
            appContext.getString(R.string.timer_pause)
        } else {
            appContext.getString(R.string.timer_start)
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_coatcrew_notify)
            .setContentTitle("$phaseLabel • $timeText")
            .setContentText(
                String.format(
                    Locale.US,
                    appContext.getString(R.string.timer_calibrated_rate),
                    state.calibratedSqFtPerHour,
                ),
            )
            .setOngoing(state.isRunning)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(0, toggleLabel, togglePending)
            .addAction(0, appContext.getString(R.string.timer_switch_phase), switchPending)
            .build()

        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignored when system notification permission is revoked
        }
    }

    companion object {
        private const val TIMER_PREFS = "coatcrew_timer_state"
        const val CHANNEL_ID = "coatcrew_job_timer"
        const val NOTIFICATION_ID = 6301
        const val ACTION_TIMER_TOGGLE = "com.northfield.coatcrew.ACTION_TIMER_TOGGLE"
        const val ACTION_TIMER_SWITCH_PHASE = "com.northfield.coatcrew.ACTION_TIMER_SWITCH_PHASE"
        const val ACTION_TIMER_STOP = "com.northfield.coatcrew.ACTION_TIMER_STOP"
        const val ACTION_OPEN_TIMER = "com.northfield.coatcrew.SHORTCUT_CREW_TIMER"
    }
}

class JobTimerActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? com.northfield.coatcrew.CoatCrewApplication ?: return
        when (intent.action) {
            JobTimerCoordinator.ACTION_TIMER_TOGGLE -> app.jobTimerCoordinator.toggleRunning()
            JobTimerCoordinator.ACTION_TIMER_SWITCH_PHASE -> app.jobTimerCoordinator.switchPhase()
            JobTimerCoordinator.ACTION_TIMER_STOP -> app.jobTimerCoordinator.reset()
        }
    }
}
