package id.zoldy.susui.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import id.zoldy.susui.BuildConfig
import id.zoldy.susui.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class AppUpdateState(
    val checking: Boolean = false,
    val downloading: Boolean = false,
    val progress: Int = 0,
    val available: ReleaseInfo? = null,
    val dialogVisible: Boolean = false,
    val upToDate: Boolean = false,
    val lastChecked: Long = 0L,
    val message: String? = null
)

/** Coordinates checking GitHub Releases, downloading, and handing the APK to the system installer. */
class AppUpdateManager(
    context: Context,
    private val settings: SettingsStore,
    private val scope: CoroutineScope,
    private val repo: String,
    private val token: String,
    private val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val checker: AppUpdateChecker = AppUpdateChecker(repo, token),
    private val installer: ApkInstaller = ApkInstaller(context.applicationContext),
    private val download: (String, String, File, (Int) -> Unit) -> File = { url, tok, file, progress ->
        ApkDownload.downloadTo(url, tok, file, onProgress = progress)
    }
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(AppUpdateState(lastChecked = settings.state.value.appLastChecked))
    val state: StateFlow<AppUpdateState> = _state.asStateFlow()

    /** Wall time of the last failed automatic/manual check, used for the short retry backoff. */
    @Volatile
    private var lastFailureAt: Long = 0L

    fun autoCheckIfDue() {
        val s = settings.state.value
        if (!s.appAutoUpdate) return
        val now = clock()
        val snapshot = _state.value
        // A known release is offered again on the next foreground/tick when its dialog was closed
        // without "Nanti" (or once the 24-hour snooze has expired), even before the next check.
        val known = snapshot.available
        val snoozed = known != null && settings.isAppVersionSnoozed(known.versionCode, now)
        if (UpdatePolicy.shouldReoffer(
                availableCode = known?.versionCode,
                currentCode = currentVersionCode,
                snoozed = snoozed,
                visible = snapshot.dialogVisible,
                busy = snapshot.checking || snapshot.downloading
            )
        ) {
            _state.update { it.copy(dialogVisible = true) }
        }
        val due = UpdatePolicy.shouldAutoCheckForVersion(
            autoEnabled = true,
            checkedVersion = s.appCheckedVersion,
            currentVersion = currentVersionCode,
            lastChecked = s.appLastChecked,
            now = now
        )
        if (!due) return
        if (!UpdatePolicy.shouldRetryAfterFailure(lastFailureAt, now)) return
        launchCheck(showErrors = false)
    }

    fun checkNow() = launchCheck(showErrors = true)

    /**
     * Called when the update screen opens: silently re-checks when the cached result is stale, so the
     * screen never keeps showing an old "up to date" card from before a release existed.
     */
    fun refreshIfStale() {
        val snapshot = _state.value
        val now = clock()
        val last = if (snapshot.lastChecked > 0L) snapshot.lastChecked else settings.state.value.appLastChecked
        if (!UpdatePolicy.shouldRefreshOnScreen(snapshot.checking, snapshot.downloading, last, now)) return
        launchCheck(showErrors = false)
    }

    private fun launchCheck(showErrors: Boolean) {
        val snapshot = _state.value
        if (snapshot.checking || snapshot.downloading) return
        _state.update { it.copy(checking = true, upToDate = false, message = null) }
        scope.launch {
            val startedAt = clock()
            val release = withContext(Dispatchers.IO) {
                runCatching { checker.checkLatest() }.getOrNull()
            }
            if (release == null) {
                // Transient failure (offline, timeout, rate limit): do NOT mark the daily check as done,
                // so the next foreground retries after RETRY_MS instead of waiting a full 24 hours.
                lastFailureAt = startedAt
                _state.update {
                    it.copy(
                        checking = false,
                        message = if (showErrors) MSG_CHECK_FAILED else null
                    )
                }
                return@launch
            }
            lastFailureAt = 0L
            val now = clock()
            settings.setAppLastChecked(now, currentVersionCode)
            if (Version.isNewer(release.versionCode, currentVersionCode)) {
                val snoozed = settings.isAppVersionSnoozed(release.versionCode, now)
                _state.update {
                    it.copy(
                        checking = false,
                        lastChecked = now,
                        available = release,
                        dialogVisible = UpdatePolicy.shouldOffer(release.versionCode, currentVersionCode, snoozed),
                        upToDate = false,
                        message = null
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        checking = false,
                        lastChecked = now,
                        available = null,
                        dialogVisible = false,
                        upToDate = true,
                        message = null
                    )
                }
            }
        }
    }

    fun download() {
        val release = _state.value.available ?: return
        val snapshot = _state.value
        if (snapshot.checking || snapshot.downloading) return
        _state.update {
            it.copy(downloading = true, progress = 0, dialogVisible = false, message = null, upToDate = false)
        }
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val file = download(release.apkUrl, token, installer.targetFile()) { percent ->
                        _state.update { it.copy(progress = percent.coerceIn(0, 100)) }
                    }
                    if (!installer.verifyApk(file, release.versionCode)) {
                        file.delete()
                        throw IOException("APK tidak sesuai dengan rilis.")
                    }
                    if (!installer.canRequestInstall()) {
                        installer.requestInstallPermission()
                        Outcome.NEEDS_PERMISSION
                    } else if (installer.installFile(file)) {
                        Outcome.INSTALL_STARTED
                    } else {
                        Outcome.FAILED
                    }
                }.getOrElse { Outcome.FAILED }
            }
            _state.update {
                it.copy(
                    downloading = false,
                    progress = if (outcome == Outcome.INSTALL_STARTED) 100 else it.progress,
                    message = when (outcome) {
                        Outcome.NEEDS_PERMISSION -> MSG_NEEDS_PERMISSION
                        Outcome.INSTALL_STARTED -> MSG_INSTALL_STARTED
                        Outcome.FAILED -> MSG_DOWNLOAD_FAILED
                    }
                )
            }
        }
    }

    fun snooze() {
        val release = _state.value.available ?: return
        settings.snoozeAppVersion(release.versionCode, clock() + UpdatePolicy.SNOOZE_MS)
        _state.update { it.copy(dialogVisible = false) }
    }

    /** Closing the dialog never snoozes; the next auto check may offer the release again. */
    fun dismiss() {
        _state.update { it.copy(dialogVisible = false) }
    }

    /** Called when the app returns to the foreground: checks now if the cadence allows it. */
    fun onForeground() = autoCheckIfDue()

    fun openReleasePage() {
        val release = _state.value.available
        val url = release?.releaseUrl?.takeIf { it.isNotBlank() }
            ?: "https://github.com/${repo.trim().trim('/')}/releases/latest"
        _state.update { it.copy(dialogVisible = false) }
        runCatching {
            appContext.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            _state.update { it.copy(message = MSG_NO_BROWSER) }
        }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private enum class Outcome { NEEDS_PERMISSION, INSTALL_STARTED, FAILED }

    companion object {
        const val MSG_CHECK_FAILED = "Tidak dapat memeriksa pembaruan"
        const val MSG_NEEDS_PERMISSION = "Izinkan pemasangan dari sumber ini, lalu tekan Unduh & pasang lagi."
        const val MSG_INSTALL_STARTED = "Lanjutkan pemasangan di dialog sistem."
        const val MSG_DOWNLOAD_FAILED = "Unduhan gagal. Coba lagi atau buka di GitHub."
        const val MSG_NO_BROWSER = "Tidak ada peramban untuk membuka GitHub."
    }
}
