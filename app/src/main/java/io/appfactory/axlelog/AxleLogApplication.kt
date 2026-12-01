package io.appfactory.axlelog

import android.app.Application

class AxleLogApplication : Application() {
    val appContainer: AppContainer by lazy {
        AppContainer(applicationContext)
    }
}
