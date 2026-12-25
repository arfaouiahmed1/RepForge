package com.repforge.feature.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.BigNumber
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.component.SystemBarIcons
import com.repforge.core.designsystem.theme.RepForgeTheme
import com.repforge.core.equipment.R as EquipmentR

@Composable
fun WelcomeScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RepForgeTheme.colors
    SystemBarIcons(darkStatus = false)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.hero)
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 16.dp),
    ) {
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
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(EquipmentR.drawable.figure_bench_press),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        ActionButton(
            text = stringResource(R.string.setup_set_up_gym),
            onClick = onContinue,
            containerColor = colors.accent,
            contentColor = colors.onBlock,
        )
    }
}
