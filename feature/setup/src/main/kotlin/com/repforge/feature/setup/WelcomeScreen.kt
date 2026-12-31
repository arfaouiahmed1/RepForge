package com.repforge.feature.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.StretchyScreen
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.designsystem.component.TextAction
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.ExercisePicture
import com.repforge.core.model.EquipmentKind

/** The id of a built-in exercise. */
private const val BENCH_PRESS = "bench"

@Composable
fun WelcomeScreen(
    onContinue: () -> Unit,
    onRestoreOrImport: () -> Unit,
    onQuickStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RepForgeTheme.colors
    SystemBarIcons(darkStatus = false)
    StretchyScreen(
        middleAtLeast = 160.dp,
        middle = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ExercisePicture(BENCH_PRESS, EquipmentKind.Barbell)
            }
        },
        modifier = modifier
            .fillMaxSize()
            .background(colors.hero)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 16.dp),
        top = {
            BigNumber(
                text = stringResource(R.string.setup_welcome_name),
                maxSize = 96.sp,
                modifier = Modifier.fillMaxWidth(),
                color = colors.accent,
            )
            Text(
                text = stringResource(R.string.setup_welcome_text),
                modifier = Modifier.padding(top = 12.dp),
                color = colors.onHero,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        bottom = {
            ActionButton(
                text = stringResource(R.string.setup_set_up_gym),
                onClick = onContinue,
                containerColor = colors.accent,
                contentColor = colors.onBlock,
            )
            TextAction(
                text = stringResource(R.string.setup_restore_or_import),
                onClick = onRestoreOrImport,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 6.dp),
                color = colors.accent,
            )
            TextAction(
                text = stringResource(R.string.setup_quick_start),
                onClick = onQuickStart,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = colors.onHero,
            )
        },
    )
}
