package com.example.applicationproject.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.core.Preview as CameraPreviewUseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.applicationproject.NotificationHelper
import com.example.applicationproject.PriceCheckWorker
import com.google.mlkit.vision.common.InputImage

data class OcrSegment(
    val text: String,
    val yCenter: Float,
    val xLeft: Int
)

@Composable
fun MainMenuScreen(
    onScreenOneClick: () -> Unit,
    onWatchListClick: () -> Unit,
    onGraphClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF130e36))
            .padding(horizontal = 24.dp)
    ) {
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
        }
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
                                        viewModel.addToWatchList(product.code)
                                        searchQuery = ""
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(product.code, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                }
                                Icon(Icons.Default.Add, contentDescription = null, tint = Color.Cyan)
                            }
                            Divider(color = Color.White.copy(alpha = 0.1f))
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
                    WatchListItemRow(item = item, onRemove = { viewModel.removeFromWatchList(item.code) })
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
    val imageCapture = remember { ImageCapture.Builder().build() }
    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
    }

    var editingItemIndex by remember { mutableStateOf<Int?>(null) }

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

    Box(modifier = Modifier.fillMaxSize()) {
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
                    text = if (viewModel.capturedImage == null) "Live Scanner" else "Receipt Summary",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black)
            ) {
                if (viewModel.capturedImage == null) {
                    CameraPreview(
                        imageCapture = imageCapture,
                        imageAnalysis = imageAnalysis,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF130e36))) {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                            viewModel.capturedImage?.let { bitmap ->
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Captured Image",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                        
                        Text(
                            text = "Extracted Items (Tap to edit)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.Cyan,
                            modifier = Modifier.padding(16.dp)
                        )

                        if (viewModel.extractedItems.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No items recognized", color = Color.Gray)
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(viewModel.extractedItems) { index, item ->
                                    ReceiptItemRow(
                                        item = item,
                                        onClick = { if (!viewModel.isSubmitting) editingItemIndex = index },
                                        onWatchListToggle = { viewModel.toggleWatchList(index) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (viewModel.capturedImage == null && viewModel.ocrResult != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .heightIn(max = 150.dp)
                    ) {
                        Text(
                            text = viewModel.ocrResult ?: "",
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp).verticalScroll(rememberScrollState())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (viewModel.capturedImage == null) {
                Button(
                    onClick = {
                        takePicture(context, imageCapture) { bitmap ->
                            viewModel.onImageCaptured(bitmap)
                        }
                    },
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
                                    NotificationHelper.showNotification(context, "Receipt Saved", "Your receipt has been successfully uploaded.")
                                    PriceCheckWorker.runOnce(context)
                                    Toast.makeText(context, "Saved to Database!", Toast.LENGTH_SHORT).show()
                                },
                                onError = { error ->
                                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        enabled = !viewModel.isSubmitting
                    ) {
                        Text(if (viewModel.isSubmitting) "Submitting..." else "Confirm & Submit")
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Button(
                        onClick = { viewModel.resumeScanning() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                        enabled = !viewModel.isSubmitting
                    ) {
                        Text("Scan New Receipt")
                    }
                }
            }
        }

        if (viewModel.isSubmitting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(enabled = false) {},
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
            Button(onClick = { onConfirm(ReceiptItem(code, name, price, item.isOnWatchList)) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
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
                    Text(text = "Code: ${item.code}", style = MaterialTheme.typography.bodySmall, color = Color.LightGray)
                }
                Text(text = "£${item.price}", style = MaterialTheme.typography.titleMedium, color = Color.Green)
            }
            
            Divider(modifier = Modifier.padding(vertical = 8.dp), color = Color.White.copy(alpha = 0.1f))
            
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
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        recognizer.process(image)
            .addOnSuccessListener { visionText ->
                val segments = mutableListOf<OcrSegment>()
                for (block in visionText.textBlocks) {
                    for (line in block.lines) {
                        val rect = line.boundingBox
                        if (rect != null) {
                            segments.add(OcrSegment(text = line.text.replace(",", "."), yCenter = rect.centerY().toFloat(), xLeft = rect.left))
                        }
                    }
                }
                if (segments.isNotEmpty()) onResult(segments)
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
