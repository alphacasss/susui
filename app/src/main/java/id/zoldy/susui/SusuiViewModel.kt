package id.zoldy.susui

import android.app.Application
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.zoldy.susui.data.BackupCodec
import id.zoldy.susui.data.BackupFormatException
import id.zoldy.susui.data.EncyclopediaDomain
import id.zoldy.susui.data.FeedingCsv
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.FeedingTimer
import id.zoldy.susui.data.Side
import id.zoldy.susui.data.SoundTone
import id.zoldy.susui.data.TextScale
import id.zoldy.susui.data.ThemeMode
import id.zoldy.susui.encyclopedia.Article
import id.zoldy.susui.encyclopedia.ContentUpdateResult
import id.zoldy.susui.encyclopedia.EncyclopediaContent
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.UiMessage
import id.zoldy.susui.update.AppUpdateState
import id.zoldy.susui.tile.TimerTileService
import id.zoldy.susui.widget.SusuiWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.ZoneId

/** Single view model for the whole app: records, settings, encyclopedia content, and update state all live here. */
class SusuiViewModel(app: SusuiApplication) : AndroidViewModel(app) {
    private val container = app.container
    private val appContext = app.applicationContext

    val settings = container.settings.state
    val records: StateFlow<List<FeedingRecord>> = container.feedingRepository.records
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val content: StateFlow<EncyclopediaContent> = container.encyclopediaRepository.content
    val appUpdate: StateFlow<AppUpdateState> = container.appUpdateManager.state

    private val _messages = MutableSharedFlow<UiMessage>(extraBufferCapacity = 8)
    val messages: SharedFlow<UiMessage> = _messages.asSharedFlow()

    private val _contentChecking = MutableStateFlow(false)
    val contentChecking: StateFlow<Boolean> = _contentChecking.asStateFlow()

    private fun emit(message: UiMessage) {
        _messages.tryEmit(message)
    }

    private fun emit(text: String) = emit(UiMessage(text))

    // ---- Records ----

    fun saveRecord(
        id: Long?,
        side: Side,
        startTime: Long,
        durationMinutes: Int?,
        note: String? = null,
        timerSplit: id.zoldy.susui.data.SideSplit? = null
    ) {
        viewModelScope.launch {
            val existing = if (id != null) records.value.firstOrNull { it.id == id } else null
            // Editing the duration invalidates the old per-side split; keeping it would lie about the parts.
            val keepSplit = existing != null && durationMinutes != null && existing.durationMinutes == durationMinutes
            val record = FeedingRecord(
                id = id ?: 0L,
                startTime = startTime,
                side = side,
                durationMinutes = durationMinutes,
                leftMinutes = timerSplit?.leftMinutes ?: if (keepSplit) existing?.leftMinutes else null,
                rightMinutes = timerSplit?.rightMinutes ?: if (keepSplit) existing?.rightMinutes else null,
                note = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() },
                createdAt = existing?.createdAt ?: System.currentTimeMillis()
            )
            val saved = runCatching {
                if (id == null) container.feedingRepository.add(record) else container.feedingRepository.update(record)
            }
            if (saved.isFailure) {
                emit("Gagal menyimpan catatan")
                return@launch
            }
            container.coordinator.refreshNow()
            SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
            val s = container.settings.state.value
            val next = s.nextReminderAt
            emit(
                if (s.reminderEnabled && next != null) {
                    "Catatan tersimpan. Pengingat berikutnya pukul ${ReminderPolicy.formatClock(next)}"
                } else {
                    "Catatan tersimpan."
                }
            )
        }
    }

    fun deleteRecord(record: FeedingRecord, withUndo: Boolean = true) {
        viewModelScope.launch {
            val deleted = runCatching { container.feedingRepository.delete(record) }
            if (deleted.isFailure) {
                emit("Gagal menghapus catatan")
                return@launch
            }
            container.coordinator.refreshNow()
            SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
            if (withUndo) {
                emit(UiMessage("Catatan dihapus", actionLabel = "Urungkan", action = { undoDelete(record) }))
            } else {
                emit("Catatan dihapus")
            }
        }
    }

    fun undoDelete(record: FeedingRecord) {
        viewModelScope.launch {
            val restored = runCatching { container.feedingRepository.add(record) }
            if (restored.isFailure) {
                emit("Gagal mengembalikan catatan")
                return@launch
            }
            container.coordinator.refreshNow()
            SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
            emit("Catatan dikembalikan")
        }
    }

    fun deleteAllRecords() {
        viewModelScope.launch {
            val deleted = runCatching { container.feedingRepository.deleteAll() }
            if (deleted.isFailure) {
                emit("Gagal menghapus catatan")
                return@launch
            }
            container.coordinator.refreshNow()
            SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
            emit("Semua catatan dihapus")
        }
    }

    // ---- Reminder settings ----

    fun setReminderEnabled(enabled: Boolean) {
        container.settings.setReminderEnabled(enabled)
        viewModelScope.launch {
            container.coordinator.refreshNow()
        }
    }

    fun setInterval(minutes: Int) {
        container.settings.setIntervalMinutes(minutes)
        viewModelScope.launch {
            container.coordinator.refreshNow()
        }
    }

    fun setAutoSwitchSide(enabled: Boolean) {
        container.settings.setAutoSwitchSide(enabled)
    }

    fun setManualNextSide(side: Side) {
        container.settings.setManualNextSide(side)
    }

    fun setSoundTone(tone: SoundTone) {
        container.settings.setSoundTone(tone)
        refreshChannels()
    }

    fun setVibration(enabled: Boolean) {
        container.settings.setVibrationEnabled(enabled)
        refreshChannels()
    }

    fun setQuietHoursEnabled(enabled: Boolean) {
        container.settings.setQuietHoursEnabled(enabled)
        viewModelScope.launch {
            container.coordinator.rescheduleAfterBoot()
        }
    }

    fun setQuietHours(startMinute: Int, endMinute: Int) {
        container.settings.setQuietHours(startMinute, endMinute)
    }

    fun setSnoozeMinutes(minutes: Int) {
        container.settings.setSnoozeMinutes(ReminderPolicy.normalizeSnooze(minutes))
    }

    private fun refreshChannels() {
        val snapshot = container.settings.state.value
        container.appScope.launch {
            runCatching { container.notificationHelper.ensureChannels(snapshot) }
        }
    }

    // ---- Live feeding timer ----

    fun startFeeding(side: Side) {
        val snapshot = container.settings.state.value
        if (snapshot.activeFeedStart != null) return
        container.settings.startFeeding(System.currentTimeMillis(), side)
        container.notificationHelper.syncTimer(container.settings.state.value)
        SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
        emit("Timer menyusui dimulai · ${side.label}")
    }

    fun switchFeedingSide() {
        val snapshot = container.settings.state.value
        val current = snapshot.activeFeedSide ?: return
        if (snapshot.activeFeedStart == null || current == Side.BOTH) return
        val next = FeedingTimer.otherSide(current)
        container.settings.switchFeedingSide()
        container.notificationHelper.syncTimer(container.settings.state.value)
        SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
        emit("Pindah ke ${next.label}")
    }

    /** Stops the timer and saves the session as a feeding record (which also reschedules the reminder). */
    fun finishFeeding() {
        val snapshot = container.settings.state.value
        val start = snapshot.activeFeedStart ?: return
        val side = FeedingTimer.finalSide(snapshot.activeFeedSide ?: Side.LEFT, snapshot.activeFeedBoth)
        val end = System.currentTimeMillis()
        val minutes = FeedingTimer.durationMinutes(start, end)
        val split = snapshot.activeFeedFirstSide?.let {
            FeedingTimer.sideSplit(start, end, it, snapshot.activeFeedSwitchAt)
        }
        container.settings.clearFeeding()
        container.notificationHelper.cancelTimer()
        saveRecord(id = null, side = side, startTime = start, durationMinutes = minutes, timerSplit = split)
    }

    fun cancelFeeding() {
        if (container.settings.state.value.activeFeedStart == null) return
        container.settings.clearFeeding()
        container.notificationHelper.cancelTimer()
        SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
        emit("Timer menyusui dibatalkan")
    }

    // ---- Onboarding & appearance ----

    fun completeOnboarding() = container.settings.setOnboardingDone(true)

    fun setTheme(mode: ThemeMode) = container.settings.setThemeMode(mode)

    fun setTextScale(scale: TextScale) = container.settings.setTextScale(scale)

    fun setDomain(domain: EncyclopediaDomain) = container.settings.setEncyclopediaDomain(domain)

    // ---- Content updates ----

    fun setContentAutoUpdate(enabled: Boolean) = container.settings.setContentAutoUpdate(enabled)

    fun setContentWifiOnly(enabled: Boolean) = container.settings.setContentWifiOnly(enabled)

    fun refreshContentNow() {
        if (_contentChecking.value) return
        _contentChecking.value = true
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { container.contentUpdateManager.checkNow() }
                    .getOrElse { ContentUpdateResult.Failed(it.message ?: "unexpected") }
            }
            _contentChecking.value = false
            emit(
                when (result) {
                    is ContentUpdateResult.Updated -> "Konten diperbarui ke v${result.version}"
                    ContentUpdateResult.UpToDate, ContentUpdateResult.Skipped -> "Konten sudah versi terbaru"
                    ContentUpdateResult.NotConfigured -> "Pembaruan konten belum diatur"
                    is ContentUpdateResult.Failed -> "Belum dapat terhubung. Konten yang ada tetap dipakai"
                }
            )
        }
    }

    // ---- App updates ----

    fun setAppAutoUpdate(enabled: Boolean) = container.settings.setAppAutoUpdate(enabled)

    fun checkAppUpdateNow() = container.appUpdateManager.checkNow()

    fun refreshAppUpdate() = container.appUpdateManager.refreshIfStale()

    /** Cheap due-check called by the foreground ticker; hits the network only when due. */
    fun autoCheckAppUpdate() = container.appUpdateManager.autoCheckIfDue()

    fun downloadAppUpdate() = container.appUpdateManager.download()

    fun snoozeAppUpdate() = container.appUpdateManager.snooze()

    fun dismissAppUpdate() = container.appUpdateManager.dismiss()

    fun openReleasePage() = container.appUpdateManager.openReleasePage()

    fun clearAppUpdateMessage() = container.appUpdateManager.clearMessage()

    // ---- Backup & restore ----

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val all = container.feedingRepository.getAll()
                    val json = BackupCodec.encode(all, System.currentTimeMillis())
                    val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("stream")
                    stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                    all.size
                }
            }
            emit(if (outcome.isSuccess) "Cadangan tersimpan · ${outcome.getOrThrow()} catatan" else "Gagal menyimpan cadangan")
        }
    }

    /** Writes all feeding records as UTF-8 CSV (with BOM so Excel reads Indonesian labels correctly). */
    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val all = container.feedingRepository.getAll()
                    val csv = FeedingCsv.BOM + FeedingCsv.encode(all, ZoneId.systemDefault())
                    val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                        ?: throw IOException("stream")
                    stream.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                    all.size
                }
            }
            emit(if (outcome.isSuccess) "CSV tersimpan · ${outcome.getOrThrow()} catatan" else "Gagal menyimpan CSV")
        }
    }

    /** Writes the CSV into the app cache and opens the system share sheet (WhatsApp, email, drive, ...). */
    fun shareCsv() {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val all = container.feedingRepository.getAll()
                    if (all.isEmpty()) throw IOException("empty")
                    val dir = File(appContext.cacheDir, "share").apply { mkdirs() }
                    val file = File(dir, FeedingCsv.suggestedFileName(System.currentTimeMillis()))
                    file.writeText(
                        FeedingCsv.BOM + FeedingCsv.encode(all, ZoneId.systemDefault()),
                        Charsets.UTF_8
                    )
                    val uri = FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        file
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Catatan menyusui Susui")
                        clipData = ClipData.newRawUri("catatan", uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    appContext.startActivity(
                        Intent.createChooser(send, "Bagikan CSV").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    all.size
                }
            }
            if (outcome.isSuccess) {
                emit("CSV siap dibagikan · ${outcome.getOrThrow()} catatan")
            } else {
                emit("Gagal membagikan CSV")
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val stream = appContext.contentResolver.openInputStream(uri) ?: throw BackupFormatException("File tidak dapat dibuka.")
                    val text = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                    val decoded = BackupCodec.decode(text)
                    val now = System.currentTimeMillis()
                    val restored = decoded.map {
                        FeedingRecord(
                            startTime = it.startTime, side = it.side, durationMinutes = it.durationMinutes,
                            leftMinutes = it.leftMinutes, rightMinutes = it.rightMinutes, note = it.note,
                            createdAt = now
                        )
                    }
                    container.feedingRepository.replaceAll(restored)
                    restored.size
                }
            }
            if (outcome.isSuccess) {
                container.coordinator.refreshNow()
                SusuiWidget.requestUpdate(appContext)
        TimerTileService.requestUpdate(appContext)
                emit("${outcome.getOrThrow()} catatan dipulihkan")
            } else {
                emit(if (outcome.exceptionOrNull() is BackupFormatException) "File cadangan tidak dikenali" else "Gagal memulihkan cadangan")
            }
        }
    }

    // ---- Alarm actions ----

    fun onAlarmOpened() {
        container.notificationHelper.cancelReminder()
    }

    /** Posts a sample notification on the alarm channel so the user can check sound, vibration, and style. */
    fun sendTestAlarmNotification() {
        val snapshot = container.settings.state.value
        val posted = runCatching {
            container.notificationHelper.showTestAlarm(snapshot.soundTone, snapshot.vibrationEnabled)
        }.getOrDefault(false)
        emit(
            if (posted) {
                "Notifikasi alarm dikirim. Cek panel notifikasi."
            } else {
                "Izin notifikasi belum aktif. Aktifkan dulu untuk mencoba alarm."
            }
        )
    }

    fun snoozeReminderFromAlarm(minutes: Int) {
        val safeMinutes = ReminderPolicy.normalizeSnooze(minutes)
        container.notificationHelper.cancelReminder()
        container.coordinator.onSnoozeRequested(safeMinutes)
        emit("Pengingat ditunda $safeMinutes menit")
    }

    /** Re-arms the alarm after the user returns from system settings (exact alarm permission may have changed). */
    fun onPermissionsChanged() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.coordinator.rescheduleAfterBoot() }
        }
    }

    // ---- Helpers for screens ----

    fun articlesByQuery(query: String): List<Article> =
        id.zoldy.susui.encyclopedia.EncyclopediaSearch.search(content.value.articles, query)

    companion object {
        fun factory(app: SusuiApplication): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(SusuiViewModel::class.java)) return SusuiViewModel(app) as T
                throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
            }
        }
    }
}
