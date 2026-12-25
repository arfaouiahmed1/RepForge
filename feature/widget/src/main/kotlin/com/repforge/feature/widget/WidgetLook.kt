package com.repforge.feature.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.background
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.repforge.core.designsystem.theme.RepForgeColors
import com.repforge.core.designsystem.theme.colorsFor
import com.repforge.core.model.Settings
import com.repforge.core.model.ThemeChoice

/** The colours chosen in the app, for its widgets. */
internal fun widgetColors(settings: Settings, context: Context): RepForgeColors {
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val dark = when (settings.theme) {
        ThemeChoice.System -> night == Configuration.UI_MODE_NIGHT_YES
        ThemeChoice.Light -> false
        ThemeChoice.Dark -> true
    }
    return colorsFor(settings.look.colors, dark, context)
}

internal fun GlanceModifier.widgetBlock(colors: RepForgeColors): GlanceModifier = fillMaxSize()
    .background(ImageProvider(R.drawable.widget_background), colorFilter = tint(colors.hero))
    .padding(18.dp)

internal fun tint(color: Color) = ColorFilter.tint(ColorProvider(color))

@Composable
internal fun WidgetText(text: String, color: Color, size: TextUnit = 15.sp, weight: FontWeight = FontWeight.Medium) {
    Text(
        text = text,
        style = TextStyle(color = ColorProvider(color), fontSize = size, fontWeight = weight),
        maxLines = 1,
    )
}
