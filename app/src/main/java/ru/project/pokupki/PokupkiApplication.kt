package ru.project.pokupki

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

class PokupkiApplication : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(russian(base))
    }

    override fun onCreate() {
        super.onCreate()
        Locale.setDefault(Locale("ru"))
    }
}

private fun russian(base: Context): Context {
    val locale = Locale("ru")
    Locale.setDefault(locale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(locale)
    return base.createConfigurationContext(config)
}
