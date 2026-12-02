package com.example.myapplication.seasonal

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.myapplication.data.Season
import com.example.myapplication.data.SeasonalCalendar
import java.util.Calendar

/** Local, offline calendar switching. The alarm is inexact; opening the app also refreshes. */
object SeasonalIconManager {
    private val aliases = mapOf(
        Season.NONE to "com.example.myapplication.LauncherDefault",
        Season.CHRISTMAS to "com.example.myapplication.LauncherChristmas",
        Season.HALLOWEEN to "com.example.myapplication.LauncherHalloween",
    )

    fun refresh(context: Context, now: Calendar = Calendar.getInstance()) {
        applySeason(context, SeasonalCalendar.eventAt(now)?.season ?: Season.NONE)
        val nextMidnight = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val operation = PendingIntent.getBroadcast(
            context, 1040,
            Intent(context, SeasonalDateReceiver::class.java).setAction("com.example.myapplication.SEASONAL_MIDNIGHT"),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        // Decoration is not urgent enough to wake a sleeping phone. The launcher may
        // update after Android's next maintenance window; foreground UI refreshes immediately.
        context.getSystemService(AlarmManager::class.java).set(
            AlarmManager.RTC, nextMidnight.timeInMillis, operation,
        )
    }

    fun applySeason(context: Context, season: Season) {
        val manager = context.packageManager
        val desired = aliases.getValue(season)
        val changes = aliases.mapNotNull { (key, name) ->
            val component = ComponentName(context.packageName, name)
            val state = if (key == season) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            // DEFAULT already matches the manifest for the normal alias and disabled variants.
            val current = manager.getComponentEnabledSetting(component)
            val currentlyEnabled = current == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (current == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && key == Season.NONE)
            if (currentlyEnabled == (key == season)) null else Triple(component, state, name)
        }
        if (changes.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            manager.setComponentEnabledSettings(changes.map { (component, state, _) ->
                PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            })
        } else {
            // Keep a launchable entry throughout switching, including a process interruption.
            changes.sortedBy { if (it.third == desired) 0 else 1 }.forEach { (component, state, _) ->
                manager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
        }
    }
}

class SeasonalDateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED,
            "com.example.myapplication.SEASONAL_MIDNIGHT" -> SeasonalIconManager.refresh(context)
        }
    }
}
