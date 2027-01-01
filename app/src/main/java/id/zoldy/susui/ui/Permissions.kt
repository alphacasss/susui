package id.zoldy.susui.ui

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import id.zoldy.susui.ui.components.PillButton
import id.zoldy.susui.ui.components.SusuiCard
import id.zoldy.susui.ui.theme.colors

data class PermissionStatus(
    val notifications: Boolean,
    val exactAlarm: Boolean,
    val fullScreen: Boolean
) {
    val allGranted: Boolean get() = notifications && exactAlarm && fullScreen
}

/** Reads the current state of the three permissions that keep reminders reliable. */
fun Context.permissionStatus(): PermissionStatus {
    val notifications = runCatching { NotificationManagerCompat.from(this).areNotificationsEnabled() }.getOrDefault(false)
    val exactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() ?: false
    } else {
        true
    }
    val fullScreen = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.canUseFullScreenIntent() ?: false
    } else {
        true
    }
    return PermissionStatus(notifications, exactAlarm, fullScreen)
}

private fun Context.startSafely(intent: Intent): Boolean {
    val flags = intent.flags or Intent.FLAG_ACTIVITY_NEW_TASK
    return try {
        startActivity(intent.setFlags(flags))
        true
    } catch (e: Exception) {
        false
    }
}

fun openAppDetails(context: Context) {
    context.startSafely(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
}

fun openNotificationSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    if (!context.startSafely(intent)) openAppDetails(context)
}

/** Opens the system settings page for one notification channel (sound, vibration, importance). */
fun openNotificationChannelSettings(context: Context, channelId: String) {
    val intent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
    if (!context.startSafely(intent)) openNotificationSettings(context)
}

/** True when the channel cannot alert: app notifications are off or the channel importance is NONE. */
fun Context.isNotificationChannelBlocked(channelId: String): Boolean {
    if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return true
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    val channel = runCatching { nm.getNotificationChannel(channelId) }.getOrNull() ?: return false
    return channel.importance == NotificationManager.IMPORTANCE_NONE
}

@Suppress("DEPRECATION")
fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        if (!context.startSafely(intent)) openAppDetails(context)
    } else {
        openAppDetails(context)
    }
}

fun openFullScreenSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${context.packageName}"))
        if (!context.startSafely(intent)) openAppDetails(context)
    } else {
        openAppDetails(context)
    }
}

@Suppress("DEPRECATION")
fun openBatterySettings(context: Context) {
    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    if (!context.startSafely(intent)) openAppDetails(context)
}

/** Live permission status that refreshes whenever the user returns from system settings. */
class PermissionState(
    val status: PermissionStatus,
    val requestNotifications: () -> Unit
)

@Composable
fun rememberPermissionState(onResume: () -> Unit = {}): PermissionState {
    val context = LocalContext.current
    var status by remember { mutableStateOf(context.permissionStatus()) }
    val latestOnResume by rememberUpdatedState(onResume)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = context.permissionStatus()
        latestOnResume()
        if (!granted) openNotificationSettings(context)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        status = context.permissionStatus()
        latestOnResume()
    }
    return PermissionState(status) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }
}

@Composable
private fun PermissionLine(
    title: String,
    description: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.warning)
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.warning.copy(alpha = 0.88f))
        }
        Spacer(Modifier.width(10.dp))
        PillButton(
            text = actionLabel,
            onClick = onAction,
            container = colors.surface,
            contentColor = colors.warning
        )
    }
}

/** Soft amber card listing only the permissions that are still missing. */
@Composable
fun PermissionWarningCard(
    state: PermissionState,
    modifier: Modifier = Modifier,
    title: String = "Lengkapi izin agar alarm berjalan",
    description: String = "Tanpa izin ini pengingat bisa terlambat atau tidak muncul."
) {
    val status = state.status
    if (status.allGranted) return
    val context = LocalContext.current
    SusuiCard(
        modifier = modifier,
        color = colors.warningContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.warningBorder),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Warning, contentDescription = null, tint = colors.warning, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.warning)
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.warning.copy(alpha = 0.9f),
            modifier = Modifier.padding(top = 4.dp)
        )
        if (!status.notifications) {
            PermissionLine(
                title = "Notifikasi",
                description = "Agar pengingat bisa muncul di layar.",
                actionLabel = "Aktifkan",
                onAction = state.requestNotifications
            )
        }
        if (!status.exactAlarm) {
            PermissionLine(
                title = "Alarm tepat waktu",
                description = "Agar alarm berbunyi sesuai jadwal.",
                actionLabel = "Aktifkan",
                onAction = { openExactAlarmSettings(context) }
            )
        }
        if (!status.fullScreen) {
            PermissionLine(
                title = "Tampilan layar kunci",
                description = "Opsional — tanpa ini alarm tetap berbunyi sebagai notifikasi biasa.",
                actionLabel = "Aktifkan",
                onAction = { openFullScreenSettings(context) }
            )
        }
    }
}

/** Sage confirmation row shown when every reminder permission is granted. */
@Composable
fun PermissionActiveChip(title: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.onSageContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.onSageContainer)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSageContainer.copy(alpha = 0.8f))
        }
    }
}
