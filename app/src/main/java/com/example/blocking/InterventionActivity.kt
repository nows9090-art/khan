package com.example.blocking

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.AppikdiaApplication
import com.example.domain.AttemptOutcome
import com.example.domain.BlockReason
import com.example.ui.components.AppIconImage
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AppikdiaTheme
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.MintAccent
import com.example.ui.theme.NavyCardBorder
import com.example.ui.theme.NavySurface
import com.example.ui.theme.RoseDanger
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletBright
import com.example.ui.theme.VioletPrimary
import com.example.utils.PersianNumberUtils
import kotlinx.coroutines.delay

class InterventionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val targetPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val targetAppName = intent.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { targetPackage }
        val isBlocked = intent.getBooleanExtra(EXTRA_IS_BLOCKED, false)
        val delaySeconds = intent.getIntExtra(EXTRA_DELAY_SECONDS, 15).coerceAtLeast(1)
        val reason = runCatching {
            BlockReason.valueOf(intent.getStringExtra(EXTRA_BLOCK_REASON).orEmpty())
        }.getOrDefault(BlockReason.SMART_DELAY)
        val launchCount = intent.getIntExtra(EXTRA_LAUNCH_COUNT, 0)
        val usageMinutes = intent.getIntExtra(EXTRA_USAGE_MINUTES, 0)
        val dailyLimitMinutes = intent.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, 0)

        val app = application as AppikdiaApplication
        val appIconDrawable = runCatching { packageManager.getApplicationIcon(targetPackage) }.getOrNull()

        if (isBlocked) {
            app.interventionManager.recordAttempt(
                packageName = targetPackage,
                appName = targetAppName,
                outcome = AttemptOutcome.BLOCKED,
                delayConfiguredSeconds = 0,
                waitedSeconds = 0,
                reason = reason,
            )
        }

        setContent {
            AppikdiaTheme {
                InterventionScreen(
                    packageName = targetPackage,
                    appName = targetAppName,
                    appIconDrawable = appIconDrawable,
                    isBlocked = isBlocked,
                    delaySeconds = delaySeconds,
                    reason = reason,
                    launchCount = launchCount,
                    usageMinutes = usageMinutes,
                    dailyLimitMinutes = dailyLimitMinutes,
                    onCancelAndGoHome = { waited ->
                        if (!isBlocked) {
                            app.interventionManager.recordAttempt(
                                packageName = targetPackage,
                                appName = targetAppName,
                                outcome = AttemptOutcome.CANCELLED,
                                delayConfiguredSeconds = delaySeconds,
                                waitedSeconds = waited,
                                reason = reason,
                            )
                        }
                        app.interventionManager.navigateHome()
                        finish()
                    },
                    onProceedAfterDelay = { waited ->
                        app.interventionManager.recordAttempt(
                            packageName = targetPackage,
                            appName = targetAppName,
                            outcome = AttemptOutcome.PROCEEDED_AFTER_DELAY,
                            delayConfiguredSeconds = delaySeconds,
                            waitedSeconds = waited,
                            reason = reason,
                        )
                        app.interventionManager.grantTemporaryPass(targetPackage)
                        app.interventionManager.launchTargetApp(targetPackage)
                        finish()
                    },
                    onEmergencyOverride = {
                        app.interventionManager.recordAttempt(
                            packageName = targetPackage,
                            appName = targetAppName,
                            outcome = AttemptOutcome.EMERGENCY_OVERRIDE,
                            delayConfiguredSeconds = 0,
                            waitedSeconds = 10,
                            reason = reason,
                        )
                        app.interventionManager.grantTemporaryPass(targetPackage, customDurationSeconds = 300)
                        app.interventionManager.launchTargetApp(targetPackage)
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_IS_BLOCKED = "extra_is_blocked"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"
        const val EXTRA_BLOCK_REASON = "extra_block_reason"
        const val EXTRA_LAUNCH_COUNT = "extra_launch_count"
        const val EXTRA_USAGE_MINUTES = "extra_usage_minutes"
        const val EXTRA_DAILY_LIMIT_MINUTES = "extra_daily_limit_minutes"
    }
}

@Composable
private fun InterventionScreen(
    packageName: String,
    appName: String,
    appIconDrawable: android.graphics.drawable.Drawable?,
    isBlocked: Boolean,
    delaySeconds: Int,
    reason: BlockReason,
    launchCount: Int,
    usageMinutes: Int,
    dailyLimitMinutes: Int,
    onCancelAndGoHome: (waitedSeconds: Int) -> Unit,
    onProceedAfterDelay: (waitedSeconds: Int) -> Unit,
    onEmergencyOverride: () -> Unit,
) {
    var secondsRemaining by remember(delaySeconds) { mutableIntStateOf(if (isBlocked) 0 else delaySeconds) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var showEmergencyDialog by remember { mutableStateOf(false) }

    BackHandler {
        onCancelAndGoHome(elapsedSeconds)
    }

    if (!isBlocked) {
        LaunchedEffect(delaySeconds) {
            val startAt = SystemClock.elapsedRealtime()
            while (secondsRemaining > 0) {
                val elapsed = ((SystemClock.elapsedRealtime() - startAt) / 1000L).toInt()
                elapsedSeconds = elapsed
                secondsRemaining = (delaySeconds - elapsed).coerceAtLeast(0)
                if (secondsRemaining == 0) break
                delay(200L)
            }
        }
    }

    val progress = if (isBlocked || delaySeconds <= 0) {
        1f
    } else {
        (delaySeconds - secondsRemaining).toFloat() / delaySeconds.toFloat()
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300),
        label = "countdown_progress",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepBlack, DarkNavy, Color(0xFF141132)),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(NavySurface)
                    .border(1.dp, NavyCardBorder, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = VioletBright,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "مکث آگاهانه اپیکدیا",
                    style = MaterialTheme.typography.labelLarge,
                    color = VioletBright,
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NavySurface.copy(alpha = 0.9f),
                border = androidx.compose.foundation.BorderStroke(1.dp, NavyCardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    AppIconImage(
                        drawable = appIconDrawable,
                        appName = appName,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )

                    Text(
                        text = appName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                    )

                    if (isBlocked) {
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .clip(CircleShape)
                                .background(RoseDanger.copy(alpha = 0.14f))
                                .border(2.dp, RoseDanger.copy(alpha = 0.6f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (reason == BlockReason.FOCUS_MODE) Icons.Rounded.Lock else Icons.Rounded.Block,
                                contentDescription = null,
                                tint = RoseDanger,
                                modifier = Modifier.size(56.dp),
                            )
                        }

                        Text(
                            text = "دسترسی به این برنامه موقتاً مسدود است",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = when (reason) {
                                BlockReason.FOCUS_MODE -> "حالت تمرکز فعال است. برای حفظ تمرکز، این برنامه تا پایان جلسه قفل شده است."
                                BlockReason.PERMANENT_BLOCK -> "این برنامه را در حالت مسدودسازی دائمی قرار داده‌اید."
                                BlockReason.SLEEP_HOURS -> "اکنون در ساعات خواب و استراحت شبانه هستید."
                                BlockReason.SCHEDULED_WINDOW -> "بر اساس زمان‌بندی هفتگی شما، این برنامه در این ساعت مسدود است."
                                BlockReason.DAILY_LIMIT_EXCEEDED ->
                                    "سهمیه روزانه (${PersianNumberUtils.formatInt(dailyLimitMinutes)} دقیقه) برای این برنامه به پایان رسیده است."
                                else -> "این برنامه در حال حاضر محدود شده است."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(164.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 10.dp.toPx()
                                drawArc(
                                    color = Color(0xFF232C52),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(VioletPrimary, MintAccent, VioletBright),
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.HourglassTop,
                                    contentDescription = null,
                                    tint = VioletBright,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = PersianNumberUtils.formatInt(secondsRemaining),
                                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                )
                                Text(
                                    text = "ثانیه",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted,
                                )
                            }
                        }

                        Text(
                            text = "آیا واقعاً لازم است این برنامه را باز کنی؟",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center,
                        )

                        Text(
                            text = "چند لحظه صبر کن و آگاهانه تصمیم بگیر.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }

                    if (launchCount > 0 || usageMinutes > 0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DarkNavy.copy(alpha = 0.8f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = buildString {
                                    append("امروز ")
                                    if (launchCount > 0) {
                                        append("${PersianNumberUtils.formatInt(launchCount)} بار باز شده")
                                    }
                                    if (launchCount > 0 && usageMinutes > 0) append(" • ")
                                    if (usageMinutes > 0) {
                                        append("مصرف: ${PersianNumberUtils.formatDurationMinutes(usageMinutes.toLong())}")
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            if (isBlocked) {
                Button(
                    onClick = { onCancelAndGoHome(0) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("blocked_go_home_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletPrimary),
                ) {
                    Text(
                        text = "بازگشت و حفظ تمرکز",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                TextButton(
                    onClick = { showEmergencyDialog = true },
                    modifier = Modifier.testTag("emergency_override_trigger"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = AmberWarning,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "دسترسی اضطراری موقت",
                        color = AmberWarning,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                Button(
                    onClick = { onCancelAndGoHome(elapsedSeconds) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("cancel_launch_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MintAccent,
                        contentColor = DeepBlack,
                    ),
                ) {
                    Text(
                        text = "منصرف شدم",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                val canProceed = secondsRemaining == 0
                OutlinedButton(
                    onClick = { onProceedAfterDelay(delaySeconds) },
                    enabled = canProceed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("proceed_after_delay_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (canProceed) VioletBright else NavyCardBorder,
                    ),
                ) {
                    Text(
                        text = if (canProceed) {
                            "بله، می‌خواهم وارد شوم"
                        } else {
                            "صبر کن (${PersianNumberUtils.formatInt(secondsRemaining)} ثانیه)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (canProceed) TextPrimary else TextMuted,
                    )
                }
            }

            AnimatedVisibility(visible = !isBlocked && secondsRemaining == 0) {
                Text(
                    text = "اگر هنوز مطمئن نیستی، گزینه «منصرف شدم» زمان ارزشمندت را حفظ می‌کند.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    if (showEmergencyDialog) {
        EmergencyOverrideDialog(
            appName = appName,
            onDismiss = { showEmergencyDialog = false },
            onConfirmEmergency = {
                showEmergencyDialog = false
                onEmergencyOverride()
            },
        )
    }
}

@Composable
private fun EmergencyOverrideDialog(
    appName: String,
    onDismiss: () -> Unit,
    onConfirmEmergency: () -> Unit,
) {
    var waitSeconds by remember { mutableIntStateOf(8) }
    LaunchedEffect(Unit) {
        while (waitSeconds > 0) {
            delay(1000L)
            waitSeconds -= 1
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NavySurface,
        title = {
            Text(
                text = "تأیید دسترسی اضطراری",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
        },
        text = {
            Text(
                text = "دسترسی موقت ۵ دقیقه‌ای برای «$appName» باز خواهد شد و این مورد در گزارش عادت‌ها ثبت می‌شود. لطفاً مطمئن شوید واقعاً ضروری است.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmEmergency,
                enabled = waitSeconds == 0,
                colors = ButtonDefaults.buttonColors(containerColor = AmberWarning, contentColor = DeepBlack),
            ) {
                Text(
                    text = if (waitSeconds == 0) {
                        "باز کردن ۵ دقیقه‌ای"
                    } else {
                        "تأیید (${PersianNumberUtils.formatInt(waitSeconds)})"
                    },
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("بازگشت", color = TextSecondary)
            }
        },
    )
}
