package com.example.myapplication.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.data.Season
import com.example.myapplication.data.SeasonalChallenge
import com.example.myapplication.data.SeasonalEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun Season.title(german: Boolean): String = when (this) {
    Season.CHRISTMAS -> if (german) "Weihnachtschallenge" else "Christmas challenge"
    Season.HALLOWEEN -> if (german) "Halloweenchallenge" else "Halloween challenge"
    Season.NONE -> ""
}

private val Season.ink: Color get() = when (this) {
    Season.CHRISTMAS -> Color(0xFFB7DDC6)
    Season.HALLOWEEN -> Color(0xFFFFBC81)
    else -> Color(0xFFFFD978)
}
private val Season.surface: Color get() = when (this) {
    Season.CHRISTMAS -> Color(0xFF14291F)
    Season.HALLOWEEN -> Color(0xFF302017)
    else -> Color(0xFF2D2616)
}

@Composable
fun SeasonalLogo(season: Season, modifier: Modifier = Modifier) {
    val foreground = when (season) {
        Season.CHRISTMAS -> R.drawable.ic_launcher_christmas_foreground
        Season.HALLOWEEN -> R.drawable.ic_launcher_halloween_foreground
        Season.NONE -> R.drawable.ic_launcher_foreground
    }
    Box(modifier.size(88.dp).clip(RoundedCornerShape(20.dp))
        .background(Color(0xFFE9A82B)), contentAlignment = Alignment.Center) {
        // Launcher foregrounds include the adaptive icon safe area. Enlarge for this unmasked logo.
        Image(painterResource(foreground), contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(1.45f))
    }
}

/** Quiet, static ornaments stay outside training controls and never intercept touches. */
@Composable
fun SeasonalTrim(season: Season, modifier: Modifier = Modifier) {
    if (season == Season.NONE) return
    Canvas(modifier.fillMaxWidth().height(78.dp).testTag("seasonal-trim-${season.name}")) {
        val unit = size.width / 400f
        fun star(x: Float, y: Float, r: Float, color: Color) {
            drawLine(color, Offset(x-r,y), Offset(x+r,y), unit, StrokeCap.Round)
            drawLine(color, Offset(x,y-r), Offset(x,y+r), unit, StrokeCap.Round)
        }
        for (right in listOf(false, true)) {
            fun x(v: Float) = if (right) size.width-v*unit else v*unit
            when (season) {
                Season.CHRISTMAS -> {
                    val fir = Color(0xFF52876A)
                    for (i in 0..6) {
                        val v = i * 12f
                        drawLine(fir, Offset(x(v),0f), Offset(x(v+21),25*unit), 2*unit, StrokeCap.Round)
                        drawLine(fir, Offset(x(v),0f), Offset(x(v-5),21*unit), 2*unit, StrokeCap.Round)
                    }
                    drawLine(Color(0xFFC9AE6B), Offset(x(40f),14*unit), Offset(x(40f),40*unit), unit)
                    drawCircle(Color(0xFFCF625C), 6*unit, Offset(x(40f),45*unit))
                    drawLine(Color(0xFFC9AE6B), Offset(x(75f),4*unit), Offset(x(75f),24*unit), unit)
                    drawCircle(Color(0xFFEAC873), 4*unit, Offset(x(75f),28*unit))
                    star(x(103f), 38*unit, 4*unit, Color(0xFFB7DDC6))
                }
                Season.HALLOWEEN -> {
                    val c = Offset(x(33f),32*unit)
                    drawLine(Color(0xFF779B68), c-Offset(0f,9*unit), c-Offset(2*unit,20*unit), 4*unit, StrokeCap.Round)
                    drawOval(Color(0xFFCE772E), c-Offset(21*unit,13*unit), Size(42*unit,30*unit))
                    drawOval(Color(0xFFF29F46), c-Offset(10*unit,13*unit), Size(20*unit,30*unit))
                    val face = Path().apply { moveTo(c.x-10*unit,c.y); lineTo(c.x-5*unit,c.y-5*unit); lineTo(c.x-2*unit,c.y); close() }
                    drawPath(face, Color(0xFF302017))
                    drawLine(Color(0xFF302017), c+Offset(4*unit,0f), c+Offset(10*unit,-4*unit), 3*unit)
                    drawArc(Color(0xFF302017),0f,180f,false,c+Offset(-8*unit,3*unit),Size(17*unit,9*unit),style=Stroke(2*unit))
                    star(x(82f),20*unit,3*unit,Color(0xFFFFBC81))
                    star(x(99f),49*unit,2*unit,Color(0xFFFFBC81))
                }
                else -> Unit
            }
        }
    }
}

private fun SeasonalEvent.deadline(german: Boolean): String {
    val format = SimpleDateFormat(if (german) "dd.MM." else "MMM d", if (german) Locale.GERMAN else Locale.ENGLISH)
    format.timeZone = TimeZone.getDefault()
    return format.format(Date(endsAt - 1))
}

@Composable
fun SeasonalChallengeSummary(challenge: SeasonalChallenge, german: Boolean, onOpen: () -> Unit) {
    val event = challenge.event
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth().testTag("seasonal-summary"),
        shape = RoundedCornerShape(14.dp), color = event.season.surface, contentColor = event.season.ink) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(event.season.title(german), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(if (german) "${challenge.progress.coerceAtMost(event.target)} / ${event.target} Haue · bis ${event.deadline(true)}"
                else "${challenge.progress.coerceAtMost(event.target)} / ${event.target} cuts · until ${event.deadline(false)}",
                style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SeasonalChallengeCard(challenge: SeasonalChallenge, german: Boolean) {
    val event = challenge.event
    Surface(Modifier.fillMaxWidth().testTag("seasonal-challenge"), shape = RoundedCornerShape(16.dp),
        color = event.season.surface, contentColor = event.season.ink) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                SeasonalLogo(event.season, Modifier.size(56.dp))
                Column(Modifier.weight(1f)) {
                    Text(event.season.title(german), style = MaterialTheme.typography.titleLarge)
                    Text(if (german) "Bis ${event.deadline(true)} · jedes Jahr aufs Neue" else "Until ${event.deadline(false)} · back every year",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            val phrase = when(event.season) {
                Season.CHRISTMAS -> if (german) "Klingen im Kerzenschein" else "Blades by candlelight"
                Season.HALLOWEEN -> if (german) "Haue im Kürbislicht" else "Cuts by pumpkin light"
                Season.NONE -> ""
            }
            Text(phrase, style = MaterialTheme.typography.bodyLarge)
            Text(if (german) "Sammle ${event.target} abgeschlossene Hau-Ansagen in dieser Saison."
                else "Complete ${event.target} cut calls during this season.", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(progress = { (challenge.progress.toFloat()/event.target).coerceIn(0f,1f) },
                modifier = Modifier.fillMaxWidth(), color = event.season.ink, trackColor = event.season.ink.copy(alpha=.18f))
            Text(if (challenge.progress >= event.target) {
                if (german) "Geschafft! Deine Saisonchallenge ist erfüllt." else "Done! Your seasonal challenge is complete."
            } else if (german) "${challenge.progress} / ${event.target} Haue" else "${challenge.progress} / ${event.target} cuts",
                style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** An optional discovery with its own annual collection state; no effect on training statistics. */
@Composable
fun GoldenNoodle(discoveryKey: String, german: Boolean) {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("seasonal_discoveries", 0) }
    var found by remember(discoveryKey) { mutableStateOf(preferences.getBoolean(discoveryKey, false)) }
    var show by remember(discoveryKey) { mutableStateOf(false) }
    AppIconButton(onClick = {
        found = true
        preferences.edit().putBoolean(discoveryKey, true).apply()
        show = true
    }, modifier = Modifier.testTag("golden-noodle")) {
        GoldenNoodleEmblem(Modifier.size(17.dp).semantics {
            contentDescription = if (german) { if (found) "Goldene Nudel, gefunden" else "Eine goldene Nudel" }
                else if (found) "Golden noodle, found" else "A golden noodle"
        })
    }
    if (show) AlertDialog(onDismissRequest = { show = false },
        icon = { GoldenNoodleEmblem(Modifier.size(56.dp)) },
        title = { Text(if (german) "Goldene Nudel gefunden!" else "Golden noodle found!") },
        text = { Text(if (german) "En garde, al dente! Du hast die goldene Nudel zum Welt-Nudeltag am 25. Oktober entdeckt. Dein Fund bleibt für dieses Jahr gespeichert."
            else "En garde, al dente! You found the golden noodle for World Pasta Day on October 25. Your discovery is saved for this year.") },
        confirmButton = { TextButton(onClick = { show = false }) { Text(if (german) "Wunderbar!" else "Wonderful!") } })
}

/** A tiny farfalle silhouette stays legible without a glow, label or discovery hint. */
@Composable
private fun GoldenNoodleEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val bow = Path().apply {
            moveTo(12*u,11*u)
            lineTo(2*u,4*u); lineTo(1*u,7*u); lineTo(3*u,9*u)
            lineTo(1*u,12*u); lineTo(3*u,15*u); lineTo(1*u,17*u); lineTo(2*u,20*u)
            lineTo(12*u,13*u)
            lineTo(22*u,20*u); lineTo(23*u,17*u); lineTo(21*u,15*u)
            lineTo(23*u,12*u); lineTo(21*u,9*u); lineTo(23*u,7*u); lineTo(22*u,4*u)
            close()
        }
        drawPath(bow, Color(0xFFEAC05A))
        drawPath(bow, Color(0xFFB88C30), style = Stroke(.7f*u))
        drawLine(Color(0xFFFFE7A6), Offset(4*u,7*u), Offset(10*u,11*u), u, StrokeCap.Round)
        drawLine(Color(0xFFFFE7A6), Offset(20*u,7*u), Offset(14*u,11*u), u, StrokeCap.Round)
        drawLine(Color(0xFFB88C30), Offset(11*u,11*u), Offset(11*u,13*u), u, StrokeCap.Round)
        drawLine(Color(0xFFB88C30), Offset(13*u,11*u), Offset(13*u,13*u), u, StrokeCap.Round)
    }
}
