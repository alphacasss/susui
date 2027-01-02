package id.zoldy.susui.ui.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.SoftButton
import id.zoldy.susui.ui.components.SusuiDialog
import id.zoldy.susui.ui.theme.colors
import id.zoldy.susui.update.ReleaseInfo
import id.zoldy.susui.update.UpdatePolicy

/** Confirmation shown at the root when a newer release is found. Closing it never snoozes. */
@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    onDownload: () -> Unit,
    onSnooze: () -> Unit,
    onBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val tag = if (release.tagName.startsWith("v", ignoreCase = true)) release.tagName else "v${release.tagName}"
    SusuiDialog(
        title = "Versi baru tersedia",
        onDismissRequest = onDismiss,
        // An update prompt must not vanish from an accidental tap outside or the Back button:
        // the user picks "Unduh & pasang", "Buka di GitHub", or "Nanti" (snooze 24 jam).
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        content = {
            Text(
                text = "Susui $tag sudah tersedia.",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            if (release.notes.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = release.notes.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Unduhan dipasang lewat dialog sistem setelah kamu menyetujuinya.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(top = 2.dp)
            )
        },
        actions = {
            PrimaryButton(
                text = UpdatePolicy.DOWNLOAD,
                onClick = onDownload,
                modifier = Modifier.fillMaxWidth()
            )
            SoftButton(
                text = UpdatePolicy.BROWSER,
                onClick = onBrowser,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                onClick = onSnooze,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = UpdatePolicy.SNOOZE,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.muted
                )
            }
        }
    )
}
