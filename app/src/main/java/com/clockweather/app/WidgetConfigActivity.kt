package com.clockweather.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.clockweather.app.ui.ClockWeatherTheme
import com.clockweather.app.ui.WidgetWizard
import com.clockweather.app.widget.ClockWidgetProvider

/**
 * Called by the launcher when a widget is added: opens the add-widget wizard (look, what to show, permissions and other apps, size).
 * The widget is accepted at once (RESULT_OK), so leaving the wizard half way still keeps a working widget that follows the global settings.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        ClockWidgetProvider.updateAll(this)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setContent {
            ClockWeatherTheme {
                WidgetWizard(id, onOpenSettings = { startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_SCREEN, "settings")); finish() }, onDone = { finish() })
            }
        }
    }
}
