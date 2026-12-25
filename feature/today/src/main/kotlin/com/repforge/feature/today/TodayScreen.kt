package com.repforge.feature.today

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.RoundIconButton
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SectionTitle
import com.repforge.core.designsystem.component.SegmentedColumn
import com.repforge.core.designsystem.component.SegmentedRow
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.designsystem.component.Tile
import com.repforge.core.designsystem.icon.RepForgeIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.EquipmentThumbnail
import com.repforge.core.equipment.ExercisePicture
import com.repforge.core.equipment.sampleWeight
import com.repforge.core.equipment.unitName
import com.repforge.core.model.EquipmentKind
import com.repforge.core.model.WeightUnit
import com.repforge.core.model.format
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TodayScreen(
    state: TodayUiState,
    onStart: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenExercise: (id: String) -> Unit,
    onEditPlan: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SystemBarIcons(darkStatus = if (state is TodayUiState.Ready) false else null, darkNavigation = null)
    when (state) {
        TodayUiState.Loading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }

        TodayUiState.NoPlan -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.padding(ScreenPadding), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = stringResource(R.string.today_no_plan), style = MaterialTheme.typography.headlineSmall)
                ActionButton(
                    text = stringResource(R.string.today_edit_plan),
                    onClick = onEditPlan,
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }

        is TodayUiState.Ready -> Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Box {
                Hero(state, onOpenSettings)
                StartButton(
                    text = stringResource(if (state.isInProgress) R.string.today_resume else R.string.today_start),
                    onClick = onStart,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-10).dp, y = StartOverlap),
                )
            }
            Column(modifier = Modifier.padding(horizontal = ScreenPadding, vertical = 14.dp)) {
                WeekTile(state)
                SectionTitle(stringResource(R.string.today_lifts))
                SegmentedColumn {
                    state.lifts.forEachIndexed { index, lift ->
                        SegmentedRow(
                            index = index,
                            count = state.lifts.size,
                            title = lift.name,
                            supporting = lift.summary(state.unit),
                            onClick = { onOpenExercise(lift.exerciseId) },
                            trailing = {
                                EquipmentThumbnail(
                                    kind = lift.kind,
                                    weight = lift.weight ?: sampleWeight(lift.kind),
                                    perSide = lift.perSide,
                                    gym = state.gym,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

private val StartOverlap = 58.dp

@Composable
private fun Hero(state: TodayUiState.Ready, onOpenSettings: () -> Unit) {
    val colors = RepForgeTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.forest, RoundedCornerShape(bottomStart = 52.dp, bottomEnd = 52.dp))
            .statusBarsPadding()
            .padding(start = 22.dp, top = 8.dp, end = 14.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = dayText(state),
                modifier = Modifier.weight(1f),
                color = colors.onForest,
                style = MaterialTheme.typography.titleMedium,
            )
            RoundIconButton(
                icon = RepForgeIcons.Tune,
                contentDescription = stringResource(R.string.today_open_settings),
                onClick = onOpenSettings,
                containerColor = colors.forest,
                contentColor = colors.onForest,
            )
        }
        BigNumber(
            text = state.workoutName,
            maxSize = 138.sp,
            modifier = Modifier.fillMaxWidth(),
            color = colors.lime,
        )
        state.lifts.firstOrNull()?.let {
            ExercisePicture(exerciseId = it.exerciseId, kind = it.kind, modifier = Modifier.fillMaxWidth(0.74f))
        }
    }
}

@Composable
private fun dayText(state: TodayUiState.Ready): String {
    val weekday = state.weekday?.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale)
    return when {
        state.isInProgress -> stringResource(R.string.today_in_progress)
        state.daysAway == 0 -> stringResource(R.string.today_today)
        weekday != null -> stringResource(R.string.today_next_on, weekday)
        else -> stringResource(R.string.today_next_up)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StartButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val turn by animateFloatAsState(if (pressed) 1f else 0f, spec, label = "turn")
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(144.dp)
            .graphicsLayer {
                scaleX = 1f - turn * 0.08f
                scaleY = 1f - turn * 0.08f
            }
            .semantics { role = Role.Button },
        shape = MaterialShapes.Cookie12Sided.toShape(),
        color = colors.coral,
        contentColor = colors.onBlock,
        interactionSource = interactionSource,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = text, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
        }
    }
}

@Composable
private fun WeekTile(state: TodayUiState.Ready) {
    Tile(color = RepForgeTheme.colors.sky, modifier = Modifier.fillMaxWidth(0.58f)) {
        val tonnage = state.weekTonnage
        if (tonnage == null) {
            Text(text = stringResource(R.string.today_nothing_this_week), style = MaterialTheme.typography.titleMedium)
        } else {
            BigNumber(text = tonnage.format(state.unit), maxSize = 42.sp)
            Text(
                text = stringResource(R.string.today_lifted_this_week, unitName(state.unit)),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@Composable
private fun TodayLift.summary(unit: WeightUnit): String {
    val plan = pluralStringResource(R.plurals.today_sets_of_reps, sets, sets, reps.first, reps.last)
    val load = weight ?: return plan
    val name = unitName(unit)
    val weightText = when (kind) {
        EquipmentKind.Barbell, EquipmentKind.Stack -> stringResource(R.string.today_weight, load.format(unit), name)
        EquipmentKind.Dumbbell -> stringResource(R.string.today_weight_each, load.format(unit), name)
        EquipmentKind.BodyWeight -> stringResource(R.string.today_weight_added, load.format(unit), name)
    }
    return stringResource(R.string.today_weight_and_plan, weightText, plan)
}
