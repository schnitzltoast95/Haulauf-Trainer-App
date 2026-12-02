package com.example.myapplication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.Season
import com.example.myapplication.seasonal.SeasonalIconManager
import com.example.myapplication.seasonal.SeasonalDateReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

class SeasonalLauncherInstrumentedTest {
    @Test fun allSeasonsKeepExactlyOneLaunchableEntryAndRenderDistinctIcons() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val variants = listOf(
            Triple(Season.NONE, "LauncherDefault", R.mipmap.ic_launcher),
            Triple(Season.CHRISTMAS, "LauncherChristmas", R.mipmap.ic_launcher_christmas),
            Triple(Season.HALLOWEEN, "LauncherHalloween", R.mipmap.ic_launcher_halloween),
        )
        val previous = mutableListOf<Bitmap>()
        try {
            variants.forEach { (season, alias, iconId) ->
                SeasonalIconManager.applySeason(context, season)
                // Repeated refreshes must stay idempotent and never add another entry.
                SeasonalIconManager.applySeason(context, season)
                val launchers = context.packageManager.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setPackage(context.packageName), 0,
                )
                assertEquals(listOf("com.example.myapplication.$alias"), launchers.map { it.activityInfo.name })
                assertNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName))
                val resolved = launchers.single()
                assertEquals("The launcher alias must point at its seasonal artwork", iconId, resolved.activityInfo.icon)
                // Render what the launcher resolves, so a correct resource with a wrong
                // manifest mapping cannot pass this test.
                val drawable = resolved.loadIcon(context.packageManager)
                val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
                drawable.setBounds(0, 0, 432, 432)
                drawable.draw(Canvas(bitmap))
                previous.forEach { assertFalse("Seasonal icons must be visibly distinct", it.sameAs(bitmap)) }
                previous += bitmap
                File(context.getExternalFilesDir(null), "seasonal-icon-${season.name.lowercase(Locale.ROOT)}.png")
                    .outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    assertNotNull((drawable as AdaptiveIconDrawable).monochrome)
                }
            }
        } finally {
            previous.forEach { it.recycle() }
            SeasonalIconManager.refresh(context)
        }
    }

    @Test fun calendarRefreshSelectsEachAliasAndRegistersTheMidnightReceiver() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // Future dates keep an intentionally injected past midnight from immediately
        // firing the real alarm and racing the resolver check. The phone clock is unchanged.
        val dates = listOf(
            Triple(Calendar.DECEMBER, 2, "LauncherChristmas"),
            Triple(Calendar.OCTOBER, 31, "LauncherHalloween"),
            Triple(Calendar.OCTOBER, 25, "LauncherHalloween"), // The hidden noodle never changes the app icon.
            Triple(Calendar.APRIL, 25, "LauncherDefault"), // Former Easter date has no decoration.
            Triple(Calendar.JUNE, 1, "LauncherDefault"),
        )
        try {
            dates.forEach { (month, day, expected) ->
                val now = GregorianCalendar(TimeZone.getTimeZone("Pacific/Auckland")).apply {
                    clear()
                    set(2038, month, day, 12, 0, 0)
                }
                SeasonalIconManager.refresh(context, now)
                val launchers = context.packageManager.queryIntentActivities(
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setPackage(context.packageName), 0,
                )
                assertEquals(listOf("com.example.myapplication.$expected"), launchers.map { it.activityInfo.name })
                assertNotNull(PendingIntent.getBroadcast(
                    context, 1040,
                    Intent(context, SeasonalDateReceiver::class.java)
                        .setAction("com.example.myapplication.SEASONAL_MIDNIGHT"),
                    PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
                ))
            }
        } finally {
            SeasonalIconManager.refresh(context)
        }
    }
}
