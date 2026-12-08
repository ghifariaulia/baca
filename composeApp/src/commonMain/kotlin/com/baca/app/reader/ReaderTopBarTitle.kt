package com.baca.app.reader

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baca.app.ui.Type

private val TITLE_FADE_WIDTH = 12.dp
private const val TITLE_MARQUEE_DELAY_MS = 1500
private val TITLE_MARQUEE_VELOCITY = 30.dp

/**
 * Single-line reader top-bar title. Stays centered and still when it fits;
 * loops as a marquee with soft edge fades when wider than its slot.
 */
@Composable
internal fun ReaderTopBarTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    var containerWidthPx by remember { mutableStateOf(0) }
    var textWidthPx by remember(title) { mutableStateOf(0) }
    val overflows = containerWidthPx > 0 && textWidthPx > containerWidthPx

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clipToBounds()
            .onSizeChanged { containerWidthPx = it.width }
            .then(
                if (overflows) {
                    Modifier
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            val fadeFraction = (TITLE_FADE_WIDTH.toPx() / size.width).coerceIn(0f, 0.25f)
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0f to Color.Transparent,
                                    fadeFraction to Color.Black,
                                    1f - fadeFraction to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                } else {
                    Modifier
                }
            ),
    ) {
        Text(
            text = title,
            style = Type.body,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center,
            onTextLayout = { textWidthPx = it.size.width },
            modifier = Modifier.basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = TITLE_MARQUEE_DELAY_MS,
                repeatDelayMillis = TITLE_MARQUEE_DELAY_MS,
                velocity = TITLE_MARQUEE_VELOCITY,
            ),
        )
    }
}
