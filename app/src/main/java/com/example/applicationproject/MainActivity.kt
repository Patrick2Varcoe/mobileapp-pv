package com.example.applicationproject

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.*
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraPreviewUseCase
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.applicationproject.ui.theme.ApplicationProjectTheme
import com.example.applicationproject.ui.theme.TesseractOCR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ApplicationProjectTheme {
                val navController = rememberNavController()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "main_menu"
                    ) {
                        composable("main_menu") {
                            MainMenuScreen(
                                onScreenOneClick = {
                                    navController.navigate("screen_one")
                                }
                            )
                        }

                        composable("screen_one") {
                            ScreenOne(navController = navController)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainMenuScreen(onScreenOneClick: () -> Unit) {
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

            MenuButton(text = "Screen One", onClick = onScreenOneClick)
            MenuButton(text = "Screen Two")
            MenuButton(text = "Screen Three")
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
fun ScreenOne(navController: NavController) {
    val context = LocalContext.current
    var capturedImage by remember { mutableStateOf<Bitmap?>(null) }
    var ocrResult by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val scope = rememberCoroutineScope()

    val tesseractOCR = remember { TesseractOCR() }
    
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            tesseractOCR.init(context)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            tesseractOCR.release()
        }
    }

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
                text = if (capturedImage == null) "Camera Screen" else "OCR Preview",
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
            if (capturedImage == null) {
                CameraPreview(
                    imageCapture = imageCapture,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    capturedImage?.let { bitmap ->
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured Image",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                    
                    if (ocrResult != null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .heightIn(max = 200.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = "Detected Text:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.Cyan
                                )
                                Text(
                                    text = ocrResult ?: "",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
            
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (capturedImage == null) {
            Button(
                onClick = {
                    takePicture(context, imageCapture) { bitmap ->
                        capturedImage = bitmap
                        ocrResult = null
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !isLoading
            ) {
                Text("Take Picture")
            }
        } else {
            Column {
                Button(
                    onClick = {
                        capturedImage?.let { bitmap ->
                            isLoading = true
                            scope.launch(Dispatchers.Default) {
                                val preprocessed = preprocessImage(bitmap)
                                val result = tesseractOCR.recognizeText(preprocessed)
                                withContext(Dispatchers.Main) {
                                    ocrResult = result.ifEmpty { "No text found" }
                                    isLoading = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    enabled = !isLoading
                ) {
                    Text("Scan Text")
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Button(
                    onClick = { 
                        capturedImage = null
                        ocrResult = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Gray),
                    enabled = !isLoading
                ) {
                    Text("Retake Photo")
                }
            }
        }
    }
}

/**
 * Advanced preprocessing using Contrast Enhancement and Otsu's Binarization.
 */
private fun preprocessImage(src: Bitmap): Bitmap {
    // 1. Scale image to optimal size
    val width = 1600
    val ratio = width.toFloat() / src.width
    val height = (src.height * ratio).toInt()
    val scaledBmp = Bitmap.createScaledBitmap(src, width, height, true)

    // 2. Enhance Contrast using ColorMatrix
    val contrastBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(contrastBmp)
    val paint = Paint()
    val cm = ColorMatrix(floatArrayOf(
        1.2f, 0f, 0f, 0f, -10f,
        0f, 1.2f, 0f, 0f, -10f,
        0f, 0f, 1.2f, 0f, -10f,
        0f, 0f, 0f, 1f, 0f
    ))
    paint.colorFilter = ColorMatrixColorFilter(cm)
    canvas.drawBitmap(scaledBmp, 0f, 0f, paint)

    val pixels = IntArray(width * height)
    contrastBmp.getPixels(pixels, 0, width, 0, 0, width, height)

    // 3. Grayscale and Histogram calculation
    val grays = IntArray(pixels.size)
    val histogram = IntArray(256)
    for (i in pixels.indices) {
        val pixel = pixels[i]
        val r = (pixel shr 16) and 0xff
        val g = (pixel shr 8) and 0xff
        val b = pixel and 0xff
        val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
        grays[i] = gray
        histogram[gray]++
    }

    // 4. Calculate Otsu's Threshold
    var total = pixels.size
    var sum = 0f
    for (t in 0..255) sum += (t * histogram[t]).toFloat()
    
    var sumB = 0f
    var wB = 0
    var varMax = 0f
    var threshold = 0
    
    for (t in 0..255) {
        wB += histogram[t]
        if (wB == 0) continue
        val wF = total - wB
        if (wF == 0) break
        
        sumB += (t * histogram[t]).toFloat()
        val mB = sumB / wB
        val mF = (sum - sumB) / wF
        
        val varBetween = wB.toFloat() * wF.toFloat() * (mB - mF) * (mB - mF)
        if (varBetween > varMax) {
            varMax = varBetween
            threshold = t
        }
    }

    // 5. Apply Binarization
    for (i in pixels.indices) {
        val binary = if (grays[i] < threshold) 0 else 255
        pixels[i] = -0x1000000 or (binary shl 16) or (binary shl 8) or binary
    }

    val finalBmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    finalBmp.setPixels(pixels, 0, width, 0, 0, width, height)
    return finalBmp
}

private fun takePicture(
    context: Context,
    imageCapture: ImageCapture,
    onImageCaptured: (Bitmap) -> Unit
) {
    imageCapture.takePicture(
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val rotationDegrees = image.imageInfo.rotationDegrees
                val bitmap = image.toBitmap()
                image.close()
                
                val matrix = Matrix().apply {
                    postRotate(rotationDegrees.toFloat())
                }
                val rotatedBitmap = Bitmap.createBitmap(
                    bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
                )
                
                onImageCaptured(rotatedBitmap)
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("CameraX", "Capture failed", exception)
            }
        }
    )
}

@SuppressLint("UnsafeOptInUsageError")
@Composable
fun CameraPreview(
    imageCapture: ImageCapture,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = CameraPreviewUseCase.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Preview(showBackground = true)
@Composable
fun MainMenuPreview() {
    ApplicationProjectTheme {
        MainMenuScreen(onScreenOneClick = {})
    }
}
