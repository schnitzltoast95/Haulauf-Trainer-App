package com.example.myapplication

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.example.myapplication.data.DEFAULT_MOVES
import com.example.myapplication.data.Season
import com.example.myapplication.data.SeasonalCalendar
import com.example.myapplication.data.SeasonalChallenge
import com.example.myapplication.data.SeasonalEvent
import com.example.myapplication.data.StatisticsSnapshot
import com.example.myapplication.data.TrainingPreset
import com.example.myapplication.ui.HomeScreen
import com.example.myapplication.ui.LocalStrings
import com.example.myapplication.ui.SettingsScreen
import com.example.myapplication.ui.StatisticsScreen
import com.example.myapplication.ui.StringsDe
import com.example.myapplication.ui.StringsEn
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.example.myapplication.ui.title
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/** Date previews render the real native screens; they never change the phone clock. */
class SeasonalDecorationsDeviceTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun date(year: Int, month: Int, day: Int): Calendar =
        GregorianCalendar(TimeZone.getDefault()).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }

    private fun event(season: Season, year: Int = 2026): SeasonalEvent? = when (season) {
        Season.NONE -> null
        Season.CHRISTMAS -> SeasonalCalendar.eventAt(date(year, 12, 2))
        Season.HALLOWEEN -> SeasonalCalendar.eventAt(date(year, 10, 31))
    }

    private fun screenshot(name: String) {
        compose.mainClock.advanceTimeBy(600)
        compose.waitForIdle()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(context.getExternalFilesDir(null), "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        bitmap.recycle()
    }

    @Composable
    private fun SettingsFixture(noodleKey: String?) {
        SettingsScreen(
            preset = TrainingPreset(), ttsSpeechRate = 1.4f, onTtsSpeechRateChange = {},
            ttsVoiceName = null, onTtsVoiceChange = {}, uiLanguage = "de", onUiLanguageChange = {},
            onPresetChange = {}, onClose = {}, goldenNoodleKey = noodleKey,
        )
    }

    @Test fun bothSeasonsRenderAndOpenStatisticsWhileNormalDaysStayPlain() {
        val current = mutableStateOf<SeasonalEvent?>(null)
        var statisticsOpened = 0
        compose.setContent {
            CompositionLocalProvider(LocalStrings provides StringsDe) {
                MyApplicationTheme(darkTheme = true) {
                    Surface(Modifier.fillMaxSize()) {
                        key(current.value?.key) {
                            HomeScreen(
                                preset = TrainingPreset(), allMoves = DEFAULT_MOVES, german = true,
                                onQuickstart = {}, onConfigureTraining = {}, onEditCurrentSession = {},
                                onOpenMoveDetails = {}, onOpenSettings = {}, onOpenPresets = {},
                                onOpenStatistics = { statisticsOpened++ },
                                seasonalEvent = current.value,
                                seasonalChallenge = current.value?.let { SeasonalChallenge(it, 0) },
                            )
                        }
                    }
                }
            }
        }
        Season.entries.forEach { season ->
            compose.runOnIdle { current.value = event(season) }
            if (season == Season.NONE) {
                compose.onNodeWithTag("seasonal-summary").assertDoesNotExist()
                compose.onNodeWithTag("seasonal-trim-NONE").assertDoesNotExist()
            } else {
                compose.onNodeWithTag("seasonal-trim-${season.name}").assertIsDisplayed()
                compose.onNodeWithText(season.title(true)).assertIsDisplayed()
            }
            screenshot("seasonal-home-${season.name}")
            if (season != Season.NONE) compose.onNodeWithTag("seasonal-summary").performClick()
            compose.onNodeWithTag("golden-noodle").assertDoesNotExist()
        }
        compose.runOnIdle { assertEquals(2, statisticsOpened) }
    }

    @Test fun october25KeepsHalloweenAndHidesTheNoodleOnlyAtTheBottomOfSettings() {
        val current = mutableStateOf(date(2026, 10, 24))
        val settings = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalStrings provides StringsDe) {
                MyApplicationTheme(darkTheme = true) {
                    Surface(Modifier.fillMaxSize()) {
                        key(current.value.timeInMillis, settings.value) {
                            if (settings.value) {
                                SettingsFixture(SeasonalCalendar.goldenNoodleKeyAt(current.value))
                            } else {
                                val seasonal = SeasonalCalendar.eventAt(current.value)!!
                                HomeScreen(
                                    preset = TrainingPreset(), allMoves = DEFAULT_MOVES, german = true,
                                    onQuickstart = {}, onConfigureTraining = {}, onEditCurrentSession = {},
                                    onOpenMoveDetails = {}, onOpenSettings = {}, onOpenPresets = {},
                                    onOpenStatistics = {}, seasonalEvent = seasonal,
                                    seasonalChallenge = SeasonalChallenge(seasonal, 0),
                                )
                            }
                        }
                    }
                }
            }
        }
        for (day in 24..26) {
            compose.runOnIdle { current.value = date(2026, 10, day); settings.value = false }
            compose.onNodeWithText(Season.HALLOWEEN.title(true)).assertIsDisplayed()
            compose.onNodeWithTag("seasonal-trim-HALLOWEEN").assertIsDisplayed()
            compose.onNodeWithText("Welt-Nudeltag").assertDoesNotExist()
            compose.onNodeWithText("World Pasta Day").assertDoesNotExist()
            compose.onNodeWithTag("golden-noodle").assertDoesNotExist()
            if (day == 25) screenshot("seasonal-home-OCTOBER25-halloween")
            compose.runOnIdle { settings.value = true }
            compose.onNodeWithText("Welt-Nudeltag").assertDoesNotExist()
            compose.onNodeWithText("World Pasta Day").assertDoesNotExist()
            if (day == 25) {
                compose.onNodeWithTag("golden-noodle").performScrollTo().assertIsDisplayed()
                val noodle = compose.onNodeWithTag("golden-noodle").fetchSemanticsNode().boundsInRoot
                val licenses = compose.onNodeWithText("Open-Source-Lizenzen").fetchSemanticsNode().boundsInRoot
                assertTrue("The secret belongs below the last ordinary settings action", noodle.top >= licenses.bottom)
                screenshot("seasonal-settings-OCTOBER25-hidden-noodle")
            } else {
                compose.onNodeWithTag("golden-noodle").assertDoesNotExist()
                compose.onNodeWithText("Open-Source-Lizenzen").performScrollTo().assertIsDisplayed()
                screenshot("seasonal-settings-OCTOBER$day-no-noodle")
            }
        }
    }

    @Test fun eachSeasonHasItsOwnStatisticsChallengeAndCompletionState() {
        val current = mutableStateOf(event(Season.CHRISTMAS)!!)
        val progress = mutableStateOf(0)
        compose.setContent {
            CompositionLocalProvider(LocalStrings provides StringsDe) {
                MyApplicationTheme(darkTheme = true) {
                    key(current.value.key) {
                        StatisticsScreen(
                            StatisticsSnapshot(seasonalChallenge = SeasonalChallenge(current.value, progress.value)),
                            german = true, onBack = {},
                        )
                    }
                }
            }
        }
        listOf(Season.CHRISTMAS, Season.HALLOWEEN).forEach { season ->
            val seasonal = event(season)!!
            compose.runOnIdle { current.value = seasonal; progress.value = 0 }
            compose.onNodeWithTag("seasonal-challenge").assertIsDisplayed()
            compose.onNodeWithText("0 / ${seasonal.target} Haue").assertIsDisplayed()
            screenshot("seasonal-statistics-${season.name}")
            compose.runOnIdle { progress.value = seasonal.target }
            compose.onNodeWithText("Geschafft! Deine Saisonchallenge ist erfüllt.").assertIsDisplayed()
        }
        screenshot("seasonal-statistics-HALLOWEEN-completed-fixture")
    }

    @Test fun englishAndLargeTextKeepTheChallengeReadableAndControlsReachable() {
        val seasonal = event(Season.CHRISTMAS)!!
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalStrings provides StringsEn,
                LocalDensity provides Density(density.density, fontScale = 1.5f),
            ) {
                MyApplicationTheme(darkTheme = true) {
                    Surface(Modifier.fillMaxSize()) {
                        HomeScreen(
                            preset = TrainingPreset(), allMoves = DEFAULT_MOVES, german = false,
                            onQuickstart = {}, onConfigureTraining = {}, onEditCurrentSession = {},
                            onOpenMoveDetails = {}, onOpenSettings = {}, onOpenPresets = {},
                            onOpenStatistics = {}, seasonalEvent = seasonal,
                            seasonalChallenge = SeasonalChallenge(seasonal, 0),
                        )
                    }
                }
            }
        }
        compose.onNodeWithText("Christmas challenge").assertIsDisplayed()
        screenshot("seasonal-home-CHRISTMAS-english-large-text")
        compose.onNodeWithText("Start training").performScrollTo().assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Statistics & badges").performScrollTo().assertIsDisplayed()
        screenshot("seasonal-home-CHRISTMAS-english-large-text-controls")
    }

    @Test fun goldenNoodleDiscoveryPersistsAcrossRecreationAndResetsForTheNextYear() {
        // Use distant fixture years and clean only those keys, preserving genuine discoveries.
        val firstYear = date(2098, 10, 25)
        val nextYear = date(2099, 10, 25)
        val firstKey = SeasonalCalendar.goldenNoodleKeyAt(firstYear)!!
        val nextKey = SeasonalCalendar.goldenNoodleKeyAt(nextYear)!!
        val preferences = context.getSharedPreferences("seasonal_discoveries", 0)
        val originals = listOf(firstKey, nextKey).associateWith { key ->
            if (preferences.contains(key)) preferences.getBoolean(key, false) else null
        }
        preferences.edit().remove(firstKey).remove(nextKey).commit()
        val current = mutableStateOf(firstYear)
        val generation = mutableStateOf(0)
        try {
            compose.setContent {
                CompositionLocalProvider(LocalStrings provides StringsDe) {
                    MyApplicationTheme(darkTheme = true) {
                        Surface(Modifier.fillMaxSize()) {
                            key(current.value.timeInMillis, generation.value) {
                                SettingsFixture(SeasonalCalendar.goldenNoodleKeyAt(current.value))
                            }
                        }
                    }
                }
            }
            compose.onNodeWithTag("golden-noodle").performScrollTo().performClick()
            compose.onNodeWithText("Goldene Nudel gefunden!").assertIsDisplayed()
            compose.mainClock.advanceTimeBy(1_000)
            compose.waitForIdle()
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.waitForIdleSync()
            Thread.sleep(200) // Allow the Android window compositor to finish the dialog entrance.
            val dialog = instrumentation.uiAutomation.takeScreenshot()
            File(context.getExternalFilesDir(null), "seasonal-settings-golden-noodle-found.png").outputStream().use {
                dialog.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            dialog.recycle()
            compose.onNodeWithText("Wunderbar!").performClick()
            assertTrue(preferences.getBoolean(firstKey, false))
            compose.runOnIdle { generation.value++ }
            compose.onNodeWithTag("golden-noodle").performScrollTo()
            compose.onNodeWithContentDescription("Goldene Nudel, gefunden").assertExists()
            compose.runOnIdle { current.value = nextYear }
            compose.onNodeWithTag("golden-noodle").performScrollTo()
            compose.onNodeWithContentDescription("Eine goldene Nudel").assertExists()
        } finally {
            preferences.edit().apply {
                originals.forEach { (key, value) -> if (value == null) remove(key) else putBoolean(key, value) }
            }.commit()
        }
    }
}
