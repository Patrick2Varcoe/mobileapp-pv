package com.example.applicationproject.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.util.Log
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.core.Preview as CameraPreviewUseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.NotificationHelper
import com.example.applicationproject.PriceCheckWorker
import com.example.applicationproject.SettingsViewModel
import com.google.mlkit.vision.common.InputImage
import java.util.Locale

data class OcrSegment(
    val text: String,
    val boundingBox: Rect?,
    val yCenter: Float,
    val xLeft: Int,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0
)

@Composable
fun MainMenuScreen(
    onScreenOneClick: () -> Unit,
    onWatchListClick: () -> Unit,
    onGraphClick: () -> Unit,
    onArchiveClick: () -> Unit,
    settingsViewModel: SettingsViewModel = viewModel()
) {
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showConfirmClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130e36))
            .padding(horizontal = 24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            IconButton(onClick = { showSettingsDialog = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Settings",
                    tint = Color.White
                )
            }
        }

        if (showSettingsDialog) {
            val notificationsEnabled by settingsViewModel.notificationsEnabled.collectAsState()
            val darkModeEnabled by settingsViewModel.darkModeEnabled.collectAsState()
            val autoCaptureEnabled by settingsViewModel.autoCaptureEnabled.collectAsState()

            Dialog(onDismissRequest = { showSettingsDialog = false }) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .fillMaxHeight(0.8f),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF2A2456)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "App Settings",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(32.dp))
                        
                        SettingsToggle(
                            label = "Notifications",
                            checked = notificationsEnabled,
                            onCheckedChange = { settingsViewModel.toggleNotifications(it) }
                        )
                        SettingsToggle(
                            label = "Dark Mode",
                            checked = darkModeEnabled,
                            onCheckedChange = { settingsViewModel.toggleDarkMode(it) }
                        )
                        SettingsToggle(
                            label = "Auto-Capture",
                            checked = autoCaptureEnabled,
                            onCheckedChange = { settingsViewModel.toggleAutoCapture(it) }
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        Button(
                            onClick = { showConfirmClearDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                        ) {
                            Text("Clear User Data", color = Color.White)
                        }
                        
                        Spacer(modifier = Modifier.weight(1f))
                        
                        Button(
                            onClick = { showSettingsDialog = false },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5))
                        ) {
                            Text("Close", color = Color.White)
                        }
                    }
                }
            }
        }

        if (showConfirmClearDialog) {
            AlertDialog(
                onDismissRequest = { showConfirmClearDialog = false },
                title = { Text("Confirm Clear Data") },
                text = { Text("Are you sure you want to clear all your watchlist data? This action cannot be undone.") },
                confirmButton = {
                    Button(
                        onClick = {
                            settingsViewModel.clearUserData()
                            showConfirmClearDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                    ) {
                        Text("Clear")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmClearDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Main Menu",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(bottom = 32.dp)
            )

            MenuButton(text = "Scanner Screen", onClick = onScreenOneClick)
            MenuButton(text = "Watchlist", onClick = onWatchListClick)
            MenuButton(text = "Price History", onClick = onGraphClick)
            MenuButton(text = "Receipt Archive", onClick = onArchiveClick)
        }
    }
}

@Composable
fun SettingsToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = Color.White, style = MaterialTheme.typography.bodyLarge)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF1E88E5)
            )
        )
    }
}

@Composable
fun MenuButton(text: String, onClick: () -> Unit = {}) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF1E88E5),
            contentColor = Color.White
        )
    ) {
        Text(text = text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun WatchListScreen(navController: NavController, viewModel: WatchListViewModel = viewModel()) {
    var searchQuery by remember { mutableStateOf("") }
    val providers by viewModel.providers.collectAsState()
    val selectedProvider by viewModel.selectedProvider.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130e36))
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { navController.popBackStack() }) {
                Text("< Back", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Your Watchlist",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ProviderFilter(
            providers = providers,
            selectedProvider = selectedProvider ?: "All",
            onProviderSelected = { provider: String -> viewModel.setProviderFilter(provider) }
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    viewModel.onSearchQueryChanged(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search product to add...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedContainerColor = Color.White.copy(alpha = 0.1f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.1f)
                ),
                singleLine = true
            )

            if (viewModel.searchResults.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(max = 250.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2A2456)),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    LazyColumn {
                        items(viewModel.searchResults) { product ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.addToWatchList(product.code, product.provider)
                                        searchQuery = ""
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, color = Color.White, fontWeight = FontWeight.Bold)
                                    product.provider?.let {
                                        Text(text = "Store: $it", color = Color.Cyan, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(product.code, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Cyan)
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (viewModel.watchListItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Your watchlist is empty", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(viewModel.watchListItems) { item ->
                    WatchListItemRow(item = item, onRemove = { viewModel.removeFromWatchList(item.code, item.provider) })
                }
            }
        }
    }
}

@Composable
fun WatchListItemRow(item: ReceiptItem, onRemove: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.name, color = Color.White, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(text = "Store: ${item.provider}", color = Color.Cyan, style = MaterialTheme.typography.labelSmall)
                Text(text = "Code: ${item.code}", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                Text(text = "Price: £${item.price}", color = Color.Green, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = onRemove) {
                Icon(imageVector = Icons.Default.Delete, contentDescription = "Remove", tint = Color.Red)
            }
        }
    }
}

@Composable
fun ScreenOne(
    navController: NavController,
    viewModel: ScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val imageCapture = remember { ImageCapture.Builder().build() }
    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
    }

    var editingItemIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(viewModel.shouldCaptureNextFrame) {
        if (viewModel.shouldCaptureNextFrame) {
            takePicture(context, imageCapture) { bitmap ->
                viewModel.onImageCaptured(bitmap)
            }
        }
    }

    LaunchedEffect(viewModel.capturedImage) {
        if (viewModel.capturedImage == null) {
            imageAnalysis.setAnalyzer(viewModel.analysisExecutor) { imageProxy ->
                processImageProxy(viewModel.recognizer, imageProxy) { segments ->
                    viewModel.onDetectedSegments(segments)
                }
            }
        } else {
            imageAnalysis.clearAnalyzer()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130e36))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF1E88E5)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (viewModel.capturedImage == null) "Live Scanner" else "Receipt Summary",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (isLandscape && viewModel.capturedImage == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.6f)
                            .height(250.dp)
                            .background(Color.Black, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        CameraPreview(imageCapture, imageAnalysis, Modifier.fillMaxSize())
                        OcrOverlay(viewModel.currentSegments)
                    }
                    
                    Column(
                        modifier = Modifier.weight(0.4f),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val progress by animateFloatAsState(targetValue = viewModel.captureProgress)
                        if (progress > 0f) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.size(60.dp),
                                color = if (progress >= 1f) Color.Green else Color.Cyan,
                                strokeWidth = 4.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        Button(
                            onClick = { takePicture(context, imageCapture) { viewModel.onImageCaptured(it) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Extract")
                        }
                    }
                }
            } else {
                if (viewModel.capturedImage == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(450.dp)
                            .background(Color.Black, RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        CameraPreview(imageCapture, imageAnalysis, Modifier.fillMaxSize())
                        OcrOverlay(viewModel.currentSegments)
                        val progress by animateFloatAsState(targetValue = viewModel.captureProgress)
                        if (progress > 0f) {
                            CircularProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.align(Alignment.Center).size(80.dp),
                                color = if (progress >= 1f) Color.Green else Color.Cyan,
                                strokeWidth = 6.dp
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ProviderSelector(viewModel = viewModel)
                        Box(modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)) {
                            viewModel.capturedImage?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Captured Image",
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                        Text(
                            text = "Extracted Items",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.Cyan,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            viewModel.extractedItems.forEachIndexed { index, item ->
                                ReceiptItemRow(
                                    item = item,
                                    onClick = { if (!viewModel.isSubmitting) editingItemIndex = index },
                                    onWatchListToggle = { viewModel.toggleWatchList(index) }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (viewModel.capturedImage == null) {
                    Button(
                        onClick = { takePicture(context, imageCapture) { viewModel.onImageCaptured(it) } },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Freeze & Extract")
                    }
                } else {
                    Column {
                        Button(
                            onClick = {
                                viewModel.submitReceipt(
                                    onSuccess = {
                                        NotificationHelper.showNotification(context, "Saved", "Receipt uploaded.")
                                        PriceCheckWorker.runOnce(context)
                                        Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()
                                    },
                                    onError = { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            enabled = !viewModel.isSubmitting && !viewModel.isResolvingProvider && viewModel.detectedProvider != "Unknown"
                        ) {
                            Text(if (viewModel.isSubmitting) "Submitting..." else "Confirm & Submit")
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { viewModel.resumeScanning() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                            enabled = !viewModel.isSubmitting
                        ) {
                            Text("Scan New Receipt")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }

        if (viewModel.isSubmitting || viewModel.isResolvingProvider) {
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color.White)
            }
        }
    }

    editingItemIndex?.let { index ->
        val item = viewModel.extractedItems[index]
        EditItemDialog(
            item = item,
            onDismiss = { editingItemIndex = null },
            onConfirm = { updatedItem ->
                viewModel.updateItem(index, updatedItem)
                editingItemIndex = null
            }
        )
    }
}

@Composable
fun ProviderSelector(viewModel: ScannerViewModel) {
    var expanded by remember { mutableStateOf(false) }
    val providers = ReceiptExtractor.ALL_PROVIDERS

    Box(modifier = Modifier.padding(vertical = 8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !viewModel.isResolvingProvider }
                .background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (viewModel.isResolvingProvider) "Looking up provider..." else "Provider: ${viewModel.detectedProvider}",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Provider", tint = Color.White)
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF2A2456))
        ) {
            providers.forEach { provider ->
                DropdownMenuItem(
                    text = { Text(provider, color = Color.White) },
                    onClick = {
                        viewModel.selectProvider(provider)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun OcrOverlay(segments: List<OcrSegment>) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        segments.forEach { segment ->
            segment.boundingBox?.let { rect ->
                if (segment.imageWidth > 0 && segment.imageHeight > 0) {
                    val scaleX = size.width / segment.imageWidth
                    val scaleY = size.height / segment.imageHeight
                    drawRect(
                        color = Color.Green.copy(alpha = 0.5f),
                        topLeft = Offset(rect.left * scaleX, rect.top * scaleY),
                        size = Size((rect.right - rect.left) * scaleX, (rect.bottom - rect.top) * scaleY),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun EditItemDialog(item: ReceiptItem, onDismiss: () -> Unit, onConfirm: (ReceiptItem) -> Unit) {
    var name by remember { mutableStateOf(item.name) }
    var code by remember { mutableStateOf(item.code) }
    var price by remember { mutableStateOf(item.price) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") })
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Code") })
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Price") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(item.copy(code = code, name = name, price = price)) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ReceiptItemRow(item: ReceiptItem, onClick: () -> Unit, onWatchListToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.1f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = item.name, style = MaterialTheme.typography.bodyLarge, color = Color.White, fontWeight = FontWeight.Bold)
                    if (item.quantity > 1) {
                        Text(text = "${item.quantity} x £${item.unitPrice}", color = Color.Cyan, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(text = "Code: ${item.code}", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                }
                Text(text = "£${item.price}", style = MaterialTheme.typography.titleMedium, color = Color.Green)
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White.copy(alpha = 0.1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(text = "Add to watchlist", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                Checkbox(
                    checked = item.isOnWatchList,
                    onCheckedChange = { onWatchListToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF1E88E5), uncheckedColor = Color.Gray)
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processImageProxy(recognizer: com.google.mlkit.vision.text.TextRecognizer, imageProxy: ImageProxy, onResult: (List<OcrSegment>) -> Unit) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        val rotation = imageProxy.imageInfo.rotationDegrees
        val image = InputImage.fromMediaImage(mediaImage, rotation)
        val width = if (rotation == 90 || rotation == 270) mediaImage.height else mediaImage.width
        val height = if (rotation == 90 || rotation == 270) mediaImage.width else mediaImage.height
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val segments = mutableListOf<OcrSegment>()
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val rect = line.boundingBox
                        if (rect != null) {
                            segments.add(
                                OcrSegment(
                                    text = line.text.replace(",", "."),
                                    boundingBox = rect,
                                    yCenter = rect.centerY().toFloat(),
                                    xLeft = rect.left,
                                    imageWidth = width,
                                    imageHeight = height
                                )
                            )
                        }
                    }
                }
                onResult(segments) 
            }
            .addOnCompleteListener { imageProxy.close() }
    } else {
        imageProxy.close()
    }
}

private fun takePicture(context: Context, imageCapture: ImageCapture, onImageCaptured: (Bitmap) -> Unit) {
    imageCapture.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
        override fun onCaptureSuccess(image: ImageProxy) {
            val rotationDegrees = image.imageInfo.rotationDegrees
            val bitmap = image.toBitmap()
            image.close()
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            val rotatedBitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            onImageCaptured(rotatedBitmap)
        }
        override fun onError(exception: ImageCaptureException) { Log.e("CameraX", "Capture failed", exception) }
    })
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun CameraPreview(imageCapture: ImageCapture, imageAnalysis: ImageAnalysis, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    AndroidView(modifier = modifier, factory = { ctx ->
        val previewView = PreviewView(ctx)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = CameraPreviewUseCase.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture, imageAnalysis)
        }, ContextCompat.getMainExecutor(ctx))
        previewView
    })
}
