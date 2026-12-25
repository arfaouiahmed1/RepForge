package com.repforge.core.model

/** How the app is dressed. Lift stays orange and rest stays blue whatever is chosen here. */
data class Look(
    val colors: ColorChoice = ColorChoice.Forge,
    val background: BackgroundChoice = BackgroundChoice.Dots,
    val typeWidth: TypeWidth = TypeWidth.Normal,
    val icon: AppIcon = AppIcon.Forest,
)

/** [Wallpaper] takes Android's own colours, which exist from Android 12 on. */
enum class ColorChoice { Forge, Ember, Cobalt, Plum, Iron, Wallpaper }

enum class BackgroundChoice { Plain, Dots, Lines, Knurl, Plates }

/** How wide headings and numbers are set. */
enum class TypeWidth { Narrow, Normal, Wide }

enum class AppIcon { Forest, Lime, Orange, Black }
