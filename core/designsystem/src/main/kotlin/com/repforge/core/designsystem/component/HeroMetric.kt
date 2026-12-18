package com.repforge.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.repforge.core.designsystem.R
import com.repforge.core.designsystem.token.RepForgeShapes
import com.repforge.core.designsystem.token.RepForgeTypeRoles

/** The loudest number on a screen, in the asymmetric hero shape. */
@Composable
fun HeroMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Column(
        modifier = modifier
            .clip(RepForgeShapes.Hero)
            .background(containerColor)
            .padding(horizontal = 26.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = label.uppercase(), style = RepForgeTypeRoles.LabelExpressive, color = contentColor)
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(text = value, style = RepForgeTypeRoles.MetricLarge, color = contentColor)
            if (unit != null) {
                Text(
                    text = unit,
                    style = RepForgeTypeRoles.LabelExpressive,
                    color = contentColor,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

/** Two-line display heading; the first line uses the quieter on-surface-variant colour. */
@Composable
fun ExpressiveSplitHero(
    top: String,
    bottom: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onBackground,
) {
    Column(modifier = modifier) {
        Text(
            text = top.uppercase(),
            style = RepForgeTypeRoles.DisplayHero,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = bottom.uppercase(), style = RepForgeTypeRoles.DisplayHero, color = color)
    }
}

/** Estimated one-rep max for an exercise, with its change over a period. */
@Composable
fun ProgressHero(
    exercise: String,
    estimatedOneRepMax: String,
    delta: String,
    modifier: Modifier = Modifier,
    valueLabel: String = stringResource(R.string.estimated_one_rep_max),
) {
    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    Column(
        modifier = modifier
            .clip(RepForgeShapes.Hero)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 26.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = exercise.uppercase(), style = RepForgeTypeRoles.LabelExpressive, color = contentColor)
        Text(text = estimatedOneRepMax, style = RepForgeTypeRoles.MetricLarge, color = contentColor)
        Text(text = valueLabel, style = RepForgeTypeRoles.LabelSmall, color = contentColor)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = delta, style = RepForgeTypeRoles.LabelExpressive, color = contentColor)
    }
}
