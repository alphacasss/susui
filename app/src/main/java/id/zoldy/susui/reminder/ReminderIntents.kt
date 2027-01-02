package id.zoldy.susui.reminder

/** Shared intent and notification identifiers for the reminder subsystem. */
object ReminderIntents {
    const val ACTION_FIRE_MAIN = "id.zoldy.susui.action.FIRE_MAIN"
    const val ACTION_FIRE_SNOOZE = "id.zoldy.susui.action.FIRE_SNOOZE"
    const val ACTION_SNOOZE_REQUEST = "id.zoldy.susui.action.SNOOZE_REQUEST"
    const val REQUEST_MAIN = 1001
    const val REQUEST_SNOOZE = 1002
    const val NOTIF_ID = 2001

    /** Ongoing "timer is running" notification and its actions (notification + home-screen widget). */
    const val NOTIF_ID_TIMER = 2003
    const val ACTION_TIMER_START = "id.zoldy.susui.action.TIMER_START"
    const val ACTION_TIMER_SWITCH = "id.zoldy.susui.action.TIMER_SWITCH"
    const val ACTION_TIMER_FINISH = "id.zoldy.susui.action.TIMER_FINISH"
    const val REQUEST_OPEN_TIMER = 3010
    const val REQUEST_TIMER_SWITCH = 3011
    const val REQUEST_TIMER_FINISH = 3012
}

/** Activity extras used by notification actions and the alarm screen. */
object SusuiIntents {
    const val EXTRA_OPEN_ALARM = "open_alarm"
    const val EXTRA_OPEN_RECORD = "open_record"
}
