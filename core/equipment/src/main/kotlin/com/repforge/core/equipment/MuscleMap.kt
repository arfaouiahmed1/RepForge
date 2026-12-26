package com.repforge.core.equipment

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.repforge.core.designsystem.component.describedAs
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.model.Muscle

private const val MAP_ASPECT = 0.998f
private const val HELPER_ALPHA = 0.48f
private const val BASE_ALPHA = 0.24f

/**
 * Front and back anatomical muscle diagram coloured from [primary] and [helpers].
 * Uses layered monochrome VectorDrawables tinted strictly with theme tokens.
 */
@Composable
fun MuscleMap(
    primary: Set<Muscle>,
    description: String,
    modifier: Modifier = Modifier,
    helpers: Set<Muscle> = emptySet(),
) {
    val base = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = BASE_ALPHA)
    val mainColor = RepForgeTheme.colors.second
    val helperColor = mainColor.copy(alpha = HELPER_ALPHA)
    fun fill(vararg muscles: Muscle): Color = when {
        muscles.any { it in primary } -> mainColor
        muscles.any { it in helpers } -> helperColor
        else -> base
    }
    Box(
        modifier = modifier
            .describedAs(description)
            .aspectRatio(MAP_ASPECT),
    ) {
        MuscleLayer(R.drawable.muscle_base, base)
        MuscleLayer(R.drawable.muscle_chest, fill(Muscle.Chest))
        MuscleLayer(R.drawable.muscle_upper_chest, fill(Muscle.UpperChest, Muscle.Chest))
        MuscleLayer(R.drawable.muscle_shoulders, fill(Muscle.Shoulders))
        MuscleLayer(R.drawable.muscle_side_delts, fill(Muscle.SideDelts, Muscle.Shoulders))
        MuscleLayer(R.drawable.muscle_biceps, fill(Muscle.Biceps))
        MuscleLayer(R.drawable.muscle_triceps, fill(Muscle.Triceps))
        MuscleLayer(R.drawable.muscle_forearms, fill(Muscle.Forearms))
        MuscleLayer(R.drawable.muscle_quads, fill(Muscle.Quads))
        MuscleLayer(R.drawable.muscle_upper_back, fill(Muscle.UpperBack, Muscle.Back))
        MuscleLayer(R.drawable.muscle_lats, fill(Muscle.Lats, Muscle.Back))
        MuscleLayer(R.drawable.muscle_lower_back, fill(Muscle.LowerBack, Muscle.Back))
        MuscleLayer(R.drawable.muscle_glutes, fill(Muscle.Glutes))
        MuscleLayer(R.drawable.muscle_hamstrings, fill(Muscle.Hamstrings))
        MuscleLayer(R.drawable.muscle_calves, fill(Muscle.Calves))
    }
}

@Composable
private fun MuscleLayer(@DrawableRes drawable: Int, tint: Color) {
    Image(
        painter = painterResource(drawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(tint),
        modifier = Modifier.fillMaxSize(),
    )
}
