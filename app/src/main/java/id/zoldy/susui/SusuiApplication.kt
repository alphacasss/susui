package id.zoldy.susui

import android.app.Application

class SusuiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Called by the activity once the UI is up; safe to call many times. */
    fun onAppForegrounded() {
        container.scheduleAutoChecks()
    }
}
