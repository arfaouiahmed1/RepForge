package com.repforge.feature.food

import android.util.Size
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors
import kotlinx.coroutines.awaitCancellation

/** Enough pixels to tell the thin bars apart at arm's length. */
private val AnalysisSize = Size(1280, 720)

/** The back camera, reading barcodes while it is on screen. Needs the camera permission. */
@Composable
internal fun BarcodeCamera(onBarcode: (String) -> Unit, onNoCamera: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    val currentOnBarcode by rememberUpdatedState(onBarcode)
    val currentOnNoCamera by rememberUpdatedState(onNoCamera)
    var surface by remember { mutableStateOf<SurfaceRequest?>(null) }
    LaunchedEffect(owner) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        if (!provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
            currentOnNoCamera()
            return@LaunchedEffect
        }
        val executor = Executors.newSingleThreadExecutor()
        val preview = Preview.Builder().build()
        preview.setSurfaceProvider { surface = it }
        val strategy = ResolutionStrategy(
            AnalysisSize,
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
        )
        val analysis = ImageAnalysis.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setResolutionStrategy(strategy).build())
            .setOutputImageRotationEnabled(true)
            .build()
        analysis.setAnalyzer(executor, BarcodeReader { currentOnBarcode(it) })
        try {
            provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            awaitCancellation()
        } finally {
            provider.unbind(preview, analysis)
            executor.shutdown()
        }
    }
    surface?.let { CameraXViewfinder(surfaceRequest = it, modifier = modifier) }
}
