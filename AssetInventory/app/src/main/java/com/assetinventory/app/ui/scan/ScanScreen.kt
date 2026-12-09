package com.assetinventory.app.ui.scan

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.Executors

@Composable
fun ScanScreen(
    viewModel: ScanViewModel,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasRequestedPermissionOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        hasRequestedPermissionOnce = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            uiState.scannedBarcode != null -> {
                ScanAssetForm(
                    uiState = uiState,
                    onCategorySelected = viewModel::onCategorySelected,
                    onBrandChanged = viewModel::onBrandChanged,
                    onDeskChanged = viewModel::onDeskChanged,
                    onSectionChanged = viewModel::onSectionChanged,
                    onSave = {
                        viewModel.onSaveAndScanNext { message ->
                            onShowSnackbar(message)
                        }
                    },
                    onCancel = viewModel::onCancelForm
                )
            }

            hasCameraPermission -> {
                CameraScannerView(
                    isPaused = uiState.showManualEntryDialog,
                    isTorchOn = uiState.isTorchOn,
                    hasFlash = uiState.hasFlash,
                    onFlashAvailabilityChanged = viewModel::onFlashAvailabilityChanged,
                    onToggleTorch = viewModel::onTorchToggled,
                    onOpenManualEntry = viewModel::onOpenManualEntry,
                    onBarcodeDetected = { barcode ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onBarcodeDetected(barcode)
                    }
                )
            }

            else -> {
                CameraPermissionView(
                    onAllowCamera = {
                        val activity = context.findActivity()
                        val shouldShowRationale = activity != null &&
                            ActivityCompat.shouldShowRequestPermissionRationale(
                                activity,
                                Manifest.permission.CAMERA
                            )
                        if (hasRequestedPermissionOnce && !shouldShowRationale) {
                            val settingsIntent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(settingsIntent)
                        } else {
                            hasRequestedPermissionOnce = true
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onTypeBarcode = viewModel::onOpenManualEntry
                )
            }
        }

        if (uiState.showManualEntryDialog) {
            ManualBarcodeDialog(
                value = uiState.manualBarcodeInput,
                onValueChange = viewModel::onManualBarcodeInputChanged,
                onConfirm = viewModel::onSubmitManualBarcode,
                onDismiss = viewModel::onDismissManualEntry
            )
        }
    }
}

@Composable
private fun CameraPermissionView(
    onAllowCamera: () -> Unit,
    onTypeBarcode: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.CameraAlt,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Camera Access Needed",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Grant camera permission to scan equipment barcodes offline, or type a barcode manually.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onAllowCamera,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Allow camera",
                style = MaterialTheme.typography.titleMedium
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onTypeBarcode,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Type barcode",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun CameraScannerView(
    isPaused: Boolean,
    isTorchOn: Boolean,
    hasFlash: Boolean,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onToggleTorch: () -> Unit,
    onOpenManualEntry: () -> Unit,
    onBarcodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeAnalyzer = remember { BarcodeAnalyzer(onBarcodeDetected = onBarcodeDetected) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(isPaused) {
        barcodeAnalyzer.setPaused(isPaused)
    }

    LaunchedEffect(boundCamera, isTorchOn) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(isTorchOn)
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var cameraProvider: ProcessCameraProvider? = null

        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                cameraProvider = provider

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, barcodeAnalyzer)
                    }

                provider.unbindAll()
                val camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
                boundCamera = camera
                val flashAvailable = camera.cameraInfo.hasFlashUnit()
                onFlashAvailabilityChanged(flashAvailable)
                if (flashAvailable) {
                    camera.cameraControl.enableTorch(isTorchOn)
                }
            } catch (_: Exception) {
                onFlashAvailabilityChanged(false)
            }
        }, executor)

        onDispose {
            boundCamera = null
            cameraProvider?.unbindAll()
            barcodeAnalyzer.close()
            cameraExecutor.shutdown()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        ScanFrameOverlay(
            frameColor = MaterialTheme.colorScheme.primary
        )

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Point camera at barcode",
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            if (hasFlash) {
                FilledTonalIconButton(
                    onClick = onToggleTorch,
                    modifier = Modifier.size(52.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isTorchOn) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Black.copy(alpha = 0.55f)
                        },
                        contentColor = if (isTorchOn) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            Color.White
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (isTorchOn) {
                            Icons.Filled.FlashlightOn
                        } else {
                            Icons.Filled.FlashlightOff
                        },
                        contentDescription = if (isTorchOn) "Turn flashlight off" else "Turn flashlight on"
                    )
                }
            }
        }

        // Bottom one-handed manual entry button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            FilledTonalButton(
                onClick = onOpenManualEntry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Type barcode",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun ScanFrameOverlay(frameColor: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    ) {
        // Dark translucent scrim
        drawRect(color = Color.Black.copy(alpha = 0.45f))

        val frameWidth = size.width * 0.78f
        val frameHeight = (frameWidth * 0.62f).coerceAtMost(size.height * 0.42f)
        val left = (size.width - frameWidth) / 2f
        val top = (size.height - frameHeight) / 2f - size.height * 0.04f
        val cornerRadius = 20.dp.toPx()

        // Clear central viewfinder window
        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        // Subtle frame border
        drawRoundRect(
            color = Color.White.copy(alpha = 0.5f),
            topLeft = Offset(left, top),
            size = Size(frameWidth, frameHeight),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 2.dp.toPx())
        )

        // Highlighted corner accents
        val strokeWidth = 4.dp.toPx()
        val bracketLen = 28.dp.toPx()
        val right = left + frameWidth
        val bottom = top + frameHeight

        // Top-left
        drawLine(frameColor, Offset(left, top + bracketLen), Offset(left, top), strokeWidth, StrokeCap.Round)
        drawLine(frameColor, Offset(left, top), Offset(left + bracketLen, top), strokeWidth, StrokeCap.Round)
        // Top-right
        drawLine(frameColor, Offset(right - bracketLen, top), Offset(right, top), strokeWidth, StrokeCap.Round)
        drawLine(frameColor, Offset(right, top), Offset(right, top + bracketLen), strokeWidth, StrokeCap.Round)
        // Bottom-left
        drawLine(frameColor, Offset(left, bottom - bracketLen), Offset(left, bottom), strokeWidth, StrokeCap.Round)
        drawLine(frameColor, Offset(left, bottom), Offset(left + bracketLen, bottom), strokeWidth, StrokeCap.Round)
        // Bottom-right
        drawLine(frameColor, Offset(right - bracketLen, bottom), Offset(right, bottom), strokeWidth, StrokeCap.Round)
        drawLine(frameColor, Offset(right, bottom - bracketLen), Offset(right, bottom), strokeWidth, StrokeCap.Round)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanAssetForm(
    uiState: ScanUiState,
    onCategorySelected: (String) -> Unit,
    onBrandChanged: (String) -> Unit,
    onDeskChanged: (String) -> Unit,
    onSectionChanged: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val scrollState = rememberScrollState()
    val isDeskValid = uiState.desk.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Scanned barcode banner (large)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = "SCANNED BARCODE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.scannedBarcode.orEmpty(),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (uiState.isExistingRecord) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Already saved before. Saving will update it.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        // Type chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Type",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScanViewModel.ASSET_TYPES.forEach { type ->
                    val selected = uiState.category == type
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelected(type) },
                        label = {
                            Text(
                                text = type,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
        }

        // Brand chips + editable field
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Brand",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ScanViewModel.PRESET_BRANDS.forEach { brandChip ->
                    val selected = uiState.brand.trim().equals(brandChip, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onBrandChanged(brandChip) },
                        label = {
                            Text(
                                text = brandChip,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            null
                        }
                    )
                }
            }
            OutlinedTextField(
                value = uiState.brand,
                onValueChange = onBrandChanged,
                label = { Text("Brand") },
                placeholder = { Text("Samsung, Dell, HP, Lenovo...") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Desk & Section
        OutlinedTextField(
            value = uiState.desk,
            onValueChange = onDeskChanged,
            label = { Text("Desk *") },
            placeholder = { Text("D001") },
            supportingText = if (!isDeskValid) {
                { Text("Required (e.g. D001)") }
            } else {
                null
            },
            isError = !isDeskValid,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.section,
            onValueChange = onSectionChanged,
            label = { Text("Section (optional)") },
            placeholder = { Text("A1") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    if (isDeskValid) onSave()
                }
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        // One-handed large action buttons
        Button(
            onClick = {
                focusManager.clearFocus()
                onSave()
            },
            enabled = isDeskValid && !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = if (uiState.isSaving) "Saving..." else "Save and scan next",
                style = MaterialTheme.typography.titleMedium
            )
        }

        OutlinedButton(
            onClick = {
                focusManager.clearFocus()
                onCancel()
            },
            enabled = !uiState.isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Cancel",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun ManualBarcodeDialog(
    value: String,
    onValueChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Type barcode") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                label = { Text("Barcode value") },
                placeholder = { Text("Enter serial or asset barcode") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (value.isNotBlank()) onConfirm()
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = value.isNotBlank()
            ) {
                Text("Continue")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
