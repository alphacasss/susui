package id.zoldy.susui.ui

/** One-shot navigation or UI intents raised by the activity from notification taps. */
sealed interface AppEvent {
    data object OpenAlarm : AppEvent
    data object OpenRecord : AppEvent
}

/** Transient snackbar message; [action] runs when the user taps the action label (e.g. "Urungkan"). */
data class UiMessage(
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null
)
