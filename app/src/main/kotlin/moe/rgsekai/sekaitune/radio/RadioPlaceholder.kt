/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.radio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.DrawableCompat
import moe.rgsekai.sekaitune.R
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

object RadioPlaceholder {
    private val paletteArgb = intArrayOf(
        0xFF2E3440.toInt(),
        0xFF353B45.toInt(),
        0xFF3B3540.toInt(),
        0xFF2F3B3A.toInt(),
        0xFF3D3833.toInt(),
        0xFF303846.toInt(),
        0xFF393338.toInt(),
        0xFF2F3A34.toInt(),
    )

    private val bitmapCache = ConcurrentHashMap<Long, Bitmap>()

    fun colorIntForStation(stationName: String): Int {
        val index = (stationName.hashCode() and 0x7FFFFFFF) % paletteArgb.size
        return paletteArgb[index]
    }

    fun colorForStation(stationName: String): Color = Color(colorIntForStation(stationName))

    fun getOrCreateBitmap(
        context: Context,
        stationName: String,
        sizePx: Int = 256,
    ): Bitmap {
        val bgColor = colorIntForStation(stationName)
        val safeSize = sizePx.coerceIn(64, 512)
        val cacheKey = (bgColor.toLong() shl 32) or (safeSize.toLong() and 0xFFFFFFFFL)
        bitmapCache[cacheKey]?.let { cached ->
            if (!cached.isRecycled) return cached
        }

        val bitmap = createBitmap(safeSize, safeSize)
        val canvas = Canvas(bitmap)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, safeSize.toFloat(), safeSize.toFloat(), bgPaint)

        val drawable = ContextCompat.getDrawable(context, R.drawable.radio)?.mutate()
        if (drawable != null) {
            DrawableCompat.setTint(drawable, 0xFFE6E6E6.toInt())
            val iconSize = (safeSize * 0.5f).roundToInt()
            val left = (safeSize - iconSize) / 2
            val top = (safeSize - iconSize) / 2
            drawable.setBounds(left, top, left + iconSize, top + iconSize)
            drawable.draw(canvas)
        }

        bitmapCache[cacheKey] = bitmap
        return bitmap
    }
}

@Composable
fun rememberRadioPlaceholderPainter(stationName: String): Painter {
    val iconPainter = painterResource(R.drawable.radio)
    val bgColor = remember(stationName) { RadioPlaceholder.colorForStation(stationName) }
    return remember(bgColor, iconPainter) {
        RadioTilePainter(
            backgroundColor = bgColor,
            iconPainter = iconPainter,
            iconTint = Color.White.copy(alpha = 0.88f),
        )
    }
}

private class RadioTilePainter(
    private val backgroundColor: Color,
    private val iconPainter: Painter,
    private val iconTint: Color,
) : Painter() {
    override val intrinsicSize: Size = Size.Unspecified

    override fun DrawScope.onDraw() {
        drawRect(color = backgroundColor)
        val iconSide = minOf(size.width, size.height) * 0.5f
        val left = (size.width - iconSide) / 2f
        val top = (size.height - iconSide) / 2f
        translate(left = left, top = top) {
            with(iconPainter) {
                draw(
                    size = Size(iconSide, iconSide),
                    colorFilter = ColorFilter.tint(iconTint),
                )
            }
        }
    }
}
