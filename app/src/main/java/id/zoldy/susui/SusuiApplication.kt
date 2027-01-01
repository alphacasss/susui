package id.zoldy.susui

import android.app.Application

class SusuiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    /** Called by the activity on every onResume; safe to call many times. */
    fun onAppForegrounded() {
        container.scheduleAutoChecks()
    }
}
