package com.heykay.snapkeymap

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Experimental home-screen widget: shows the active profile, and a tap switches to the next one. */
class ProfileWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, views(context)) }
    }

    /** Not exported, so only this app's own widget taps can switch profiles. */
    class SwitchReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            SnapEngine.store.update { config ->
                if (!config.experimental) config else config.nextProfileName()?.let(config::switchProfile) ?: config
            }
            refresh(context)
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, ProfileWidget::class.java))
            if (ids.isNotEmpty()) ids.forEach { manager.updateAppWidget(it, views(context)) }
        }

        private fun views(context: Context): RemoteViews {
            val config = SnapEngine.store.config.value
            val text = when {
                !config.experimental -> "Turn on Experimental"
                config.exp.profiles.isEmpty() -> "No profiles yet"
                else -> config.exp.activeProfile ?: "Tap to pick"
            }
            val tap = if (config.experimental && config.exp.profiles.isNotEmpty()) {
                PendingIntent.getBroadcast(
                    context, 0, Intent(context, SwitchReceiver::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            } else {
                PendingIntent.getActivity(
                    context, 1,
                    Intent(context, com.heykay.snapkeymap.ui.MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE,
                )
            }
            return RemoteViews(context.packageName, R.layout.widget_profile).apply {
                setTextViewText(R.id.widget_profile, text)
                setOnClickPendingIntent(R.id.widget_root, tap)
            }
        }
    }
}
