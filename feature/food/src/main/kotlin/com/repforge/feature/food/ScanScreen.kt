package com.repforge.feature.food

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.repforge.core.designsystem.component.ActionButton
import com.repforge.core.designsystem.component.ScreenHeader
import com.repforge.core.designsystem.component.ScreenPadding
import com.repforge.core.designsystem.theme.RepForgeTheme

private const val MAX_BARCODE = 14
private const val MIN_BARCODE = 8
private val FrameShape = RoundedCornerShape(44.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScanScreen(
    state: ScanUiState,
    viewModel: ScanViewModel,
    onBack: () -> Unit,
    onLogged: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isFillingIn by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(horizontal = ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader(
            title = stringResource(R.string.food_scan),
            backLabel = stringResource(R.string.food_back),
            onBack = onBack,
        )
        CameraFrame(onBarcode = viewModel::onBarcode, modifier = Modifier.weight(1f))
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (state) {
                ScanUiState.Looking -> TypedBarcode(viewModel::onBarcode)

                is ScanUiState.Checking -> LoadingIndicator(Modifier.align(Alignment.CenterHorizontally))

                is ScanUiState.Found -> PortionTile(
                    food = state.food,
                    addLabel = stringResource(R.string.food_add_to, mealName(viewModel.meal)),
                    onAdd = { viewModel.log(state.food, it, onLogged) },
                    onFillIn = { isFillingIn = true },
                )

                is ScanUiState.NotFound -> {
                    Text(stringResource(R.string.food_not_found, state.barcode))
                    ActionButton(stringResource(R.string.food_own_new), { isFillingIn = true }, height = 64.dp)
                }

                is ScanUiState.Unavailable -> {
                    Text(stringResource(R.string.food_unavailable))
                    ActionButton(
                        text = stringResource(R.string.food_try_again),
                        onClick = { viewModel.tryAgain(state.barcode) },
                        height = 64.dp,
                    )
                }
            }
            if (state != ScanUiState.Looking) {
                ActionButton(
                    text = stringResource(R.string.food_scan_another),
                    onClick = viewModel::lookAgain,
                    height = 56.dp,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
    if (isFillingIn) {
        val (barcode, food) = when (state) {
            is ScanUiState.Found -> state.barcode to state.food
            is ScanUiState.NotFound -> state.barcode to null
            else -> return
        }
        OwnFoodSheet(
            start = food,
            id = barcode,
            onSave = viewModel::saveOwnFood,
            onDismiss = { isFillingIn = false },
        )
    }
}

/** The camera, or why there is none. Asks for the permission once, on opening. */
@Composable
private fun CameraFrame(onBarcode: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var isAllowed by remember {
        val permission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        mutableStateOf(permission == PackageManager.PERMISSION_GRANTED)
    }
    var hasCamera by remember { mutableStateOf(true) }
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(RequestPermission()) { isAllowed = it }
    LaunchedEffect(Unit) {
        if (!isAllowed && !hasAsked) {
            hasAsked = true
            ask.launch(Manifest.permission.CAMERA)
        }
    }
    val colors = RepForgeTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(FrameShape)
            .background(colors.onBlock)
            .border(5.dp, colors.lime, FrameShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isAllowed && hasCamera) {
            BarcodeCamera(onBarcode, onNoCamera = { hasCamera = false }, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = stringResource(if (hasCamera) R.string.food_no_permission else R.string.food_no_camera),
                modifier = Modifier.padding(24.dp),
                color = colors.onForest,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun TypedBarcode(onBarcode: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val isReady = text.length >= MIN_BARCODE
    OutlinedTextField(
        value = text,
        onValueChange = { typed -> text = typed.filter { it in '0'..'9' }.take(MAX_BARCODE) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(R.string.food_type_barcode)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { if (isReady) onBarcode(text) }),
        singleLine = true,
    )
    ActionButton(
        text = stringResource(R.string.food_look_up),
        onClick = { onBarcode(text) },
        height = 64.dp,
        enabled = isReady,
    )
}
