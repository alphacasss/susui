package id.zoldy.susui.ui.record

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.zoldy.susui.SusuiViewModel
import id.zoldy.susui.data.FeedingRecord
import id.zoldy.susui.data.Side
import id.zoldy.susui.reminder.ReminderPolicy
import id.zoldy.susui.ui.components.PrimaryButton
import id.zoldy.susui.ui.components.Segmented
import id.zoldy.susui.ui.theme.colors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

sealed interface RecordSheetTarget {
    data object New : RecordSheetTarget
    data class Edit(val record: FeedingRecord) : RecordSheetTarget
}

private val DURATION_PRESETS = listOf(10, 15, 20, 25, 30)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecordSheet(
    vm: SusuiViewModel,
    target: RecordSheetTarget,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
    onDeleted: () -> Unit
) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val records by vm.records.collectAsStateWithLifecycle()
    val record = (target as? RecordSheetTarget.Edit)?.record
    val isEdit = record != null
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val latest = records.maxByOrNull { it.startTime }
    val suggestedSide = ReminderPolicy.suggestNextSide(settings.autoSwitchSide, settings.manualNextSide, latest?.side)
    var side by remember { mutableStateOf(record?.side ?: suggestedSide) }
    var pickedTime by remember { mutableStateOf(record?.startTime) }
    var showTimePicker by remember { mutableStateOf(false) }
    var durationText by remember { mutableStateOf(record?.durationMinutes?.toString() ?: "") }
    var noteText by remember { mutableStateOf(record?.note ?: "") }
    var useOther by remember {
        mutableStateOf(record?.durationMinutes?.let { it !in DURATION_PRESETS } ?: false)
    }
    var confirmDelete by remember { mutableStateOf(false) }

    val parsedDuration = durationText.trim().toIntOrNull()
    val durationInvalid = useOther && durationText.isNotBlank() && (parsedDuration == null || parsedDuration !in 1..240)
    val saveEnabled = !durationInvalid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = if (isEdit) "Ubah catatan" else "Catat menyusui",
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            Spacer(Modifier.height(16.dp))

            FieldLabel("Sisi payudara")
            Spacer(Modifier.height(6.dp))
            Segmented(
                options = Side.entries.map { it.shortLabel },
                selectedIndex = side.ordinal,
                onSelect = { side = Side.entries[it] }
            )

            Spacer(Modifier.height(16.dp))
            FieldLabel("Waktu")
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(
                    text = "Sekarang",
                    selected = pickedTime == null,
                    onClick = { pickedTime = null },
                    modifier = Modifier.weight(1f)
                )
                ChoiceChip(
                    text = if (pickedTime != null) "Pilih waktu · ${ReminderPolicy.formatClock(pickedTime!!)}" else "Pilih waktu",
                    selected = pickedTime != null,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
            pickedTime?.let { picked ->
                Text(
                    text = pickedTimeCaption(picked, System.currentTimeMillis()),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Durasi (opsional)")
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DURATION_PRESETS.forEach { preset ->
                    ChoiceChip(
                        text = "$preset mnt",
                        selected = !useOther && durationText == preset.toString(),
                        onClick = {
                            if (!useOther && durationText == preset.toString()) {
                                durationText = ""
                            } else {
                                durationText = preset.toString()
                                useOther = false
                            }
                        }
                    )
                }
                ChoiceChip(
                    text = "Lainnya",
                    selected = useOther,
                    onClick = {
                        if (useOther) {
                            useOther = false
                            if (durationText.toIntOrNull() !in DURATION_PRESETS) durationText = ""
                        } else {
                            useOther = true
                            if (durationText.toIntOrNull() in DURATION_PRESETS) durationText = ""
                        }
                    }
                )
            }
            if (useOther) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { value -> durationText = value.filter { it.isDigit() }.take(3) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Lama menyusui (menit)") },
                    placeholder = { Text("Contoh: 18", color = colors.muted) },
                    singleLine = true,
                    isError = durationInvalid,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text(
                            when {
                                durationInvalid -> "Isi 1–240 menit"
                                durationText.isBlank() -> "Boleh dikosongkan bila tidak dicatat."
                                else -> "Masukkan antara 1 dan 240 menit."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = colors.outline,
                        errorBorderColor = colors.danger,
                        cursorColor = colors.primary,
                        focusedTextColor = colors.ink,
                        unfocusedTextColor = colors.ink,
                        focusedLabelColor = colors.primary,
                        unfocusedLabelColor = colors.muted,
                        errorLabelColor = colors.danger,
                        focusedSupportingTextColor = colors.muted,
                        unfocusedSupportingTextColor = colors.muted,
                        errorSupportingTextColor = colors.danger
                    )
                )
            }

            Spacer(Modifier.height(16.dp))
            FieldLabel("Memo (opsional)")
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(200) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Contoh: payudara kiri nyeri, menyusu sambil mengantuk", color = colors.muted) },
                shape = RoundedCornerShape(14.dp),
                minLines = 2,
                maxLines = 4,
                supportingText = { Text("${noteText.length}/200", style = MaterialTheme.typography.bodySmall) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.outline,
                    errorBorderColor = colors.danger,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    focusedLabelColor = colors.primary,
                    unfocusedLabelColor = colors.muted,
                    focusedSupportingTextColor = colors.muted,
                    unfocusedSupportingTextColor = colors.muted
                )
            )

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Pengingat berikutnya diatur ${ReminderPolicy.intervalLabel(settings.intervalMinutes)} dari waktu mulai menyusui.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.tipBackground)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            )

            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = if (isEdit) "Simpan perubahan" else "Simpan catatan",
                onClick = {
                    val start = pickedTime ?: System.currentTimeMillis()
                    val duration: Int? = if (useOther) {
                        parsedDuration?.takeIf { it in 1..240 }
                    } else {
                        durationText.toIntOrNull()?.takeIf { it in DURATION_PRESETS }
                    }
                    vm.saveRecord(record?.id, side, start, duration, note = noteText)
                    onSaved()
                },
                enabled = saveEnabled,
                modifier = Modifier.fillMaxWidth()
            )

            if (record != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Hapus catatan",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.danger
                    )
                }
            }
        }
    }

    if (showTimePicker) {
        val initial = pickedTime ?: System.currentTimeMillis()
        val zoned = Instant.ofEpochMilli(initial).atZone(ZoneId.systemDefault())
        TimePickerDialog(
            initialHour = zoned.hour,
            initialMinute = zoned.minute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                pickedTime = ReminderPolicy.resolveRecordTime(System.currentTimeMillis(), hour, minute)
                showTimePicker = false
            }
        )
    }

    if (confirmDelete && record != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = colors.surface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Hapus catatan?", style = MaterialTheme.typography.headlineSmall, color = colors.ink) },
            text = { Text("Catatan menyusui ini akan dihapus.", style = MaterialTheme.typography.bodyMedium, color = colors.muted) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.deleteRecord(record)
                    onDeleted()
                }) {
                    Text("Hapus", style = MaterialTheme.typography.labelLarge, color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Batal", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                }
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, color = colors.muted)
}

@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.primaryContainer else colors.surface)
            .border(1.dp, if (selected) colors.primary else colors.outline, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, fontSize = 13.sp),
            color = if (selected) colors.onPrimaryContainer else colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** "08.53" for today, "Kemarin, 22.10" for yesterday, otherwise with a date. */
private fun pickedTimeCaption(picked: Long, now: Long, zone: ZoneId = ZoneId.systemDefault()): String {
    val date = Instant.ofEpochMilli(picked).atZone(zone).toLocalDate()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val clock = ReminderPolicy.formatClock(picked, zone)
    return when (date) {
        today -> "Dicatat hari ini pukul $clock"
        today.minusDays(1) -> "Dicatat kemarin pukul $clock"
        else -> "Dicatat ${date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID")))} pukul $clock"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit
) {
    val state = rememberTimePickerState(initialHour = initialHour, initialMinute = initialMinute, is24Hour = true)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Pilih waktu",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink,
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp)
                )
                TimePicker(state = state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Batal", style = MaterialTheme.typography.labelLarge, color = colors.muted)
                    }
                    TextButton(onClick = { onConfirm(state.hour, state.minute) }) {
                        Text("Pilih", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }
                }
            }
        }
    }
}
