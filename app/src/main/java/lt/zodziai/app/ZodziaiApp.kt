package lt.zodziai.app

import android.app.Application
import lt.zodziai.app.data.StudyApi
import lt.zodziai.app.data.StudyEngine
import lt.zodziai.app.notify.Reminders

class ZodziaiApp : Application() {
    lateinit var study: StudyApi
        private set

    override fun onCreate() {
        super.onCreate()
        study = StudyEngine(this)
        Reminders.createChannel(this)
        Reminders.schedule(this, study.settings())
    }
}
