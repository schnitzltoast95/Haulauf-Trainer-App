package com.example.myapplication

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.myapplication.data.*
import com.example.myapplication.ui.StatisticsScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class StatisticsScreenDeviceTest {
    @get:Rule val compose = createComposeRule()
    private fun scrollTo(text: String) { compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text)) }
    private fun screenshot(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val image = instrumentation.uiAutomation.takeScreenshot()
        val file = File(instrumentation.targetContext.getExternalFilesDir(null), "$name.png")
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
    private val rows = listOf(
        MoveStat("oberhau","Oberhau",MoveCategory.HAU,10000,false),
        MoveStat("krumphau","Krumphau",MoveCategory.HAU,1000,false),
        MoveStat("ochs","Ochs",MoveCategory.HUT,24,false),
        MoveStat("removed","Custom",MoveCategory.HAU,2,true))

    @Test fun threeHighlightsOpenDetailsAndFullCollection() {
        compose.setContent { MyApplicationTheme(darkTheme=true) {
            StatisticsScreen(StatisticsSnapshot(totalCalls=11026,totalCuts=11002,finishedTrainings=3,
                moves=rows,challenge=WeeklyChallenge(0,1000,30)),true,{})
        } }
        compose.onNodeWithText("Dein Training auf einen Blick").assertIsDisplayed()
        scrollTo("Aus eins mach zwei"); compose.onNodeWithText("Aus eins mach zwei").performClick()
        compose.onNodeWithText("10000 Aufrufe · Erreicht").assertExists()
        screenshot("badges-earned")
        compose.onNodeWithContentDescription("Schließen").performClick()
        scrollTo("Sturkopf"); compose.onNodeWithText("Sturkopf").assertIsDisplayed()
        compose.onNodeWithText("Custom (gelöscht)").assertDoesNotExist()
        compose.onNodeWithText("Alle Abzeichen").assertDoesNotExist(); compose.onNodeWithContentDescription("Alle Abzeichen ansehen").performClick()
        compose.onNodeWithText("6 von 16 Titeln erreicht").assertIsDisplayed()
        scrollTo("Custom (gelöscht)"); compose.onNodeWithText("Custom (gelöscht)").assertIsDisplayed()
        compose.onNodeWithContentDescription("Zurück").performClick()
        compose.onNodeWithText("Dein Training auf einen Blick").assertIsDisplayed()
    }

    @Test fun startedBadgeRevealsAllTitlesBeforeAnyLevelIsEarned() {
        compose.setContent { MyApplicationTheme(darkTheme=true) {
            StatisticsScreen(StatisticsSnapshot(moves=listOf(MoveStat("schielhau","Schielhau",MoveCategory.HAU,1,false))),true,{})
        } }
        scrollTo("Platzmacher"); compose.onNodeWithText("Platzmacher").performClick()
        compose.onAllNodesWithText("Platzmacher").onLast().assertIsDisplayed()
        compose.onNodeWithText("Kante zeigen").assertExists()
        compose.onNodeWithText("Kurz und schneidig").assertExists()
        compose.onNodeWithText("Platzhirsch").assertExists()
        compose.onNodeWithText("???").assertDoesNotExist()
        compose.onNodeWithText("250 Aufrufe · Noch gesperrt").assertExists()
        screenshot("badges-started")
        compose.onNodeWithContentDescription("Schließen").performClick()
    }

    @Test fun emptyProgressAndEnglishLabelsShowLockedLevels() {
        compose.setContent { MyApplicationTheme(darkTheme=true) {
            StatisticsScreen(StatisticsSnapshot(moves=listOf(MoveStat("oberhau","Oberhau",MoveCategory.HAU,0,false))),false,{})
        } }
        compose.onNodeWithText("Weekly challenge").assertIsDisplayed()
        scrollTo("???")
        compose.onNodeWithText("Oberhau · Apprentice").assertDoesNotExist()
        compose.onNodeWithText("???").performClick()
        compose.onNodeWithText("250 calls · Locked").assertExists()
        compose.onNodeWithText("Oberhau · Apprentice").assertDoesNotExist()
        compose.onNodeWithText("Oberhau · Adept").assertDoesNotExist()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(0); compose.onNodeWithContentDescription("View all badges").performClick()
        compose.onNodeWithText("0 of 4 titles earned").assertIsDisplayed()
        scrollTo("???")
        compose.onNodeWithText("Oberhau · Apprentice").assertDoesNotExist()
    }

    @Test fun allBadgeArtworkDecodesOffline() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val loader = ImageLoader.Builder(context).components { add(SvgDecoder.Factory()) }.build()
        try {
            val groups = context.assets.list("badges").orEmpty()
            assertEquals(20, groups.size)
            groups.forEach { group ->
                val moveId = if (group == "custom") "my/custom-exercise" else group
                for (level in 1..4) for (earned in listOf(false, true)) {
                    val asset = badgeArtworkAsset(moveId, level, earned)
                    val result = loader.execute(ImageRequest.Builder(context)
                        .data("file:///android_asset/$asset").size(192, 224).build())
                    assertTrue("Cannot decode $asset: $result", result is SuccessResult)
                    val drawable = (result as SuccessResult).drawable
                    assertTrue(asset, drawable.intrinsicWidth > 0 && drawable.intrinsicHeight > 0)
                }
            }
        } finally {
            loader.shutdown()
        }
    }
}
