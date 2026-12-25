package com.repforge.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.res.ResourcesCompat
import com.repforge.core.designsystem.R

/** Shares of the ball's width: the height of its number, and the room two digits have. */
private const val NUMBER = 0.44f
private const val NUMBER_ROOM = 0.5f

/** The [RepBall] as a picture, for notifications, which cannot run Compose. */
fun repBallBitmap(
    context: Context,
    reps: Int,
    sets: Int,
    setsDone: Int,
    sizePx: Int,
    color: Color,
    contentColor: Color,
): Bitmap {
    val image = ImageBitmap(sizePx, sizePx)
    val canvas = Canvas(image)
    val side = sizePx.toFloat()
    CanvasDrawScope().draw(Density(context), LayoutDirection.Ltr, canvas, Size(side, side)) {
        drawBall(reps, sets, setsDone, color)
    }
    val text = reps.toString()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.google_sans_flex)
        fontVariationSettings = "'wght' 900, 'wdth' 70"
        textAlign = Paint.Align.CENTER
        textSize = side * NUMBER
        this.color = contentColor.toArgb()
    }
    val room = side * NUMBER_ROOM
    val width = paint.measureText(text)
    if (width > room) paint.textSize *= room / width
    val middle = side / 2 - (paint.ascent() + paint.descent()) / 2
    canvas.nativeCanvas.drawText(text, side / 2, middle, paint)
    return image.asAndroidBitmap()
}
