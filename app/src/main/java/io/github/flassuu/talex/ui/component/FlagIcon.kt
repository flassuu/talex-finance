package io.github.flassuu.talex.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.flassuu.talex.core.locale.AppLanguage

/**
 * A small round country flag drawn locally, so no emoji or third-party flag
 * asset is needed. The system option draws a centred "S" glyph in the same size
 * circle as the flags.
 */
@Composable
fun FlagIcon(language: AppLanguage, modifier: Modifier = Modifier) {
    val size = modifier.size(24.dp)
    when (language) {
        AppLanguage.SYSTEM -> {
            val background = MaterialTheme.colorScheme.surfaceContainerHighest
            val foreground = MaterialTheme.colorScheme.onSurfaceVariant
            val measurer = rememberTextMeasurer()
            Canvas(modifier = size.clip(CircleShape)) {
                drawCircle(color = background)
                val layout = measurer.measure(
                    text = AnnotatedString("S"),
                    style = TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = foreground,
                    ),
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        (this.size.width - layout.size.width) / 2f,
                        (this.size.height - layout.size.height) / 2f,
                    ),
                )
            }
        }

        AppLanguage.ENGLISH -> Canvas(modifier = size.clip(CircleShape)) {
            val w = this.size.width
            val h = this.size.height
            drawRect(Color(0xFF012169))
            drawLine(Color.White, Offset(0f, 0f), Offset(w, h), strokeWidth = w * 0.22f)
            drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.22f)
            drawLine(Color(0xFFC8102E), Offset(0f, 0f), Offset(w, h), strokeWidth = w * 0.10f)
            drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), strokeWidth = w * 0.10f)
            drawRect(Color.White, Offset(w * 0.38f, 0f), Size(w * 0.24f, h))
            drawRect(Color.White, Offset(0f, h * 0.38f), Size(w, h * 0.24f))
            drawRect(Color(0xFFC8102E), Offset(w * 0.44f, 0f), Size(w * 0.12f, h))
            drawRect(Color(0xFFC8102E), Offset(0f, h * 0.44f), Size(w, h * 0.12f))
        }

        AppLanguage.UKRAINIAN -> Canvas(modifier = size.clip(CircleShape)) {
            val w = this.size.width
            val h = this.size.height
            drawRect(Color(0xFF0057B7), Offset.Zero, Size(w, h / 2f))
            drawRect(Color(0xFFFFD700), Offset(0f, h / 2f), Size(w, h / 2f))
        }

        // German: the black, red and gold horizontal bands.
        AppLanguage.GERMAN -> Canvas(modifier = size.clip(CircleShape)) {
            val w = this.size.width
            val h = this.size.height
            drawRect(Color(0xFF000000), Offset.Zero, Size(w, h / 3f))
            drawRect(Color(0xFFDD0000), Offset(0f, h / 3f), Size(w, h / 3f))
            drawRect(Color(0xFFFFCE00), Offset(0f, h * 2f / 3f), Size(w, h / 3f))
        }
    }
}
