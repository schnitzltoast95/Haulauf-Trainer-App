package com.example.myapplication.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.example.myapplication.data.badgeArtworkAsset

/** Temporary motif series B from the badge gallery; gold only for earned levels. */
@Composable
internal fun BadgeEmblem(moveId: String, level: Int, earned: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val asset = badgeArtworkAsset(moveId, level, earned)
    val request = remember(context, asset) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/$asset")
            .decoderFactory(SvgDecoder.Factory())
            .build()
    }
    AsyncImage(
        model = request,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier,
    )
}
