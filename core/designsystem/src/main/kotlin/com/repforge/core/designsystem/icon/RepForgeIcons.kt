package com.repforge.core.designsystem.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** RepForge's own icons: one 2.2 px rounded stroke on a 24 px grid. Tinted by the caller. */
object RepForgeIcons {
    val Today: ImageVector by lazy { icon("Today", "M4 11l8-7 8 7v9h-5v-6H9v6H4z") }
    val Train: ImageVector by lazy { icon("Train", "M2.5 12h19M6 7v10M9 5v14M15 5v14M18 7v10") }
    val Stats: ImageVector by lazy { icon("Stats", "M4 20v-7M10 20V8M16 20v-9M21 20V4") }
    val Food: ImageVector by lazy {
        icon(
            "Food",
            "M7 3v8M4 3v5a3 3 0 0 0 6 0V3M7 11v10M17 21v-7M17 14c-3 0-3-11 0-11z",
        )
    }
    val Tune: ImageVector by lazy {
        icon(
            "Tune",
            "M4 7h7M17 7h3M4 17h3M13 17h7 M11 7a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 M7 17a3 3 0 1 0 6 0a3 3 0 1 0 -6 0",
        )
    }
    val Back: ImageVector by lazy { icon("Back", "M19 12H5M11 5l-7 7 7 7") }
    val Plus: ImageVector by lazy { icon("Plus", "M12 5v14M5 12h14") }
    val Minus: ImageVector by lazy { icon("Minus", "M5 12h14") }
    val Close: ImageVector by lazy { icon("Close", "M6 6l12 12M18 6L6 18") }
    val Note: ImageVector by lazy { icon("Note", "M5 19l1-4L16 5l3 3L9 18z") }
    val Swap: ImageVector by lazy { icon("Swap", "M4 8h14M14 4l4 4-4 4M20 16H6M10 12l-4 4 4 4") }
    val Form: ImageVector by lazy {
        icon(
            "Form",
            "M10 5a2 2 0 1 0 4 0a2 2 0 1 0 -4 0 M12 8v6M7 10h10M12 14l-3 6M12 14l3 6",
        )
    }
    val Calendar: ImageVector by lazy { icon("Calendar", "M4 6h16v14H4zM4 10h16M8 3v4M16 3v4") }
    val SoundOn: ImageVector by lazy { icon("SoundOn", "M4 10v4h4l5 4V6L8 10zM17 9c1.5 2 1.5 4 0 6") }
    val SoundOff: ImageVector by lazy { icon("SoundOff", "M4 10v4h4l5 4V6L8 10zM17 10l4 4M21 10l-4 4") }
    val Skip: ImageVector by lazy { icon("Skip", "M5 5l9 7-9 7zM18 5v14") }
    val Search: ImageVector by lazy { icon("Search", "M5 11a6 6 0 1 0 12 0a6 6 0 1 0 -12 0M15.5 15.5L20 20") }
    val Previous: ImageVector by lazy { icon("Previous", "M15 5l-7 7 7 7") }
    val Next: ImageVector by lazy { icon("Next", "M9 5l7 7-7 7") }
    val Trash: ImageVector by lazy { icon("Trash", "M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13") }
    val Scan: ImageVector by lazy { icon("Scan", "M4 8V4h4M16 4h4v4M20 16v4h-4M8 20H4v-4M8 8v8M12 8v8M16 8v8") }
    val Help: ImageVector by lazy {
        icon(
            "Help",
            "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0 M9.6 9.6a2.5 2.5 0 1 1 3.6 2.2c-.8 .5 -1.2 .9 -1.2 1.9M12 16.9v.1",
        )
    }
    val You: ImageVector by lazy { icon("You", "M8 8a4 4 0 1 0 8 0a4 4 0 1 0 -8 0 M4 21c1-5 4-6 8-6s7 1 8 6") }
    val Play: ImageVector by lazy { icon("Play", "M7 4.5v15l12-7.5z") }
    val Up: ImageVector by lazy { icon("Up", "M12 19V5M6 11l6-6 6 6") }
    val Check: ImageVector by lazy { icon("Check", "M5 13l4.5 4.5 9.5 -10.5") }
}

private fun icon(name: String, path: String): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(path),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = 2.2f,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
).build()
