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
import kotlin.math.max
import kotlin.math.min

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
 * Advanced Preprocessing Pipeline:
 * 1. Perspective Correction
 * 2. Deskewing
 * 3. Adaptive Thresholding
 * 4. Morphological Closing
 */
private fun preprocessImage(src: Bitmap): Bitmap {
    val width = 1600
    val ratio = width.toFloat() / src.width
    val height = (src.height * ratio).toInt()
    val scaledBmp = Bitmap.createScaledBitmap(src, width, height, true)

    val corrected = perspectiveCorrection(scaledBmp)
    val deskewed = deskew(corrected)
    
    val w = deskewed.width
    val h = deskewed.height
    val pixels = IntArray(w * h)
    deskewed.getPixels(pixels, 0, w, 0, 0, w, h)

    val grays = IntArray(pixels.size)
    var minVal = 255
    var maxVal = 0
    for (i in pixels.indices) {
        val p = pixels[i]
        val gray = (0.299 * ((p shr 16) and 0xff) + 0.587 * ((p shr 8) and 0xff) + 0.114 * (p and 0xff)).toInt()
        grays[i] = gray
        if (gray < minVal) minVal = gray
        if (gray > maxVal) maxVal = gray
    }

    val range = max(1, maxVal - minVal)
    val normalized = IntArray(grays.size)
    for (i in grays.indices) {
        normalized[i] = ((grays[i] - minVal) * 255 / range)
    }

    val binary = IntArray(pixels.size)
    val window = 31
    val constant = 12
    for (y in 0 until h) {
        val sy = max(0, y - window / 2)
        val ey = min(h - 1, y + window / 2)
        for (x in 0 until w) {
            val sx = max(0, x - window / 2)
            val ex = min(w - 1, x + window / 2)
            var sum = 0
            var count = 0
            for (wy in sy..ey) {
                for (wx in sx..ex) {
                    sum += normalized[wy * w + wx]
                    count++
                }
            }
            val mean = sum / count
            binary[y * w + x] = if (normalized[y * w + x] < mean - constant) 0 else 255
        }
    }

    val output = IntArray(pixels.size)
    for (y in 1 until h - 1) {
        for (x in 1 until w - 1) {
            val i = y * w + x
            val isBlack = binary[i] == 0 || binary[i-1] == 0 || binary[i+1] == 0 || binary[i-w] == 0 || binary[i+w] == 0
            output[i] = if (isBlack) -0x1000000 else -0x1
        }
    }

    val finalBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    finalBmp.setPixels(output, 0, w, 0, 0, w, h)
    return finalBmp
}

private fun perspectiveCorrection(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val scale = 0.2f
    val sw = (w * scale).toInt()
    val sh = (h * scale).toInt()
    val small = Bitmap.createScaledBitmap(src, sw, sh, true)
    val pixels = IntArray(sw * sh)
    small.getPixels(pixels, 0, sw, 0, 0, sw, sh)

    var tl = sw + sh; var tr = -sw; var bl = sw + sh; var br = -sw
    var pTL = Point(0, 0); var pTR = Point(sw, 0); var pBL = Point(0, sh); var pBR = Point(sw, sh)
    var found = false
    for (y in 0 until sh) {
        for (x in 0 until sw) {
            val p = pixels[y * sw + x]
            val gray = (0.299 * ((p shr 16) and 0xff) + 0.587 * ((p shr 8) and 0xff) + 0.114 * (p and 0xff)).toInt()
            if (gray < 110) {
                found = true
                if (x + y < tl) { tl = x + y; pTL = Point(x, y) }
                if (x - y > tr) { tr = x - y; pTR = Point(x, y) }
                if (x - y < bl) { bl = x - y; pBL = Point(x, y) }
                if (x + y > br) { br = x + y; pBR = Point(x, y) }
            }
        }
    }
    if (!found) return src
    val srcPts = floatArrayOf(pTL.x/scale, pTL.y/scale, pTR.x/scale, pTR.y/scale, pBR.x/scale, pBR.y/scale, pBL.x/scale, pBL.y/scale)
    val dstPts = floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat())
    val matrix = Matrix()
    if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
        return try { Bitmap.createBitmap(src, 0, 0, w, h, matrix, true) } catch (e: Exception) { src }
    }
    return src
}

private fun deskew(src: Bitmap): Bitmap {
    val scale = 0.5f
    val w = (src.width * scale).toInt()
    val h = (src.height * scale).toInt()
    val small = Bitmap.createScaledBitmap(src, w, h, true)
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    val grays = IntArray(w * h)
    for (i in pixels.indices) {
        val p = pixels[i]
        grays[i] = (0.299 * ((p shr 16) and 0xff) + 0.587 * ((p shr 8) and 0xff) + 0.114 * (p and 0xff)).toInt()
    }
    var bestAngle = 0f
    var maxVariance = 0f
    for (angle in -10..10) {
        val rad = Math.toRadians(angle.toDouble())
        val projection = FloatArray(h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val rotY = ((-x + w / 2) * Math.sin(rad) + (y - h / 2) * Math.cos(rad) + h / 2).toInt()
                if (rotY in 0 until h) projection[rotY] += (255 - grays[y * w + x]).toFloat()
            }
        }
        var sum = 0f
        for (v in projection) sum += v
        val mean = sum / h
        var variance = 0f
        for (v in projection) variance += (v - mean) * (v - mean)
        if (variance > maxVariance) {
            maxVariance = variance
            bestAngle = angle.toFloat()
        }
    }
    if (bestAngle == 0f) return src
    val matrix = Matrix().apply { postRotate(-bestAngle) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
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
fun CameraPreview(imageCapture: ImageCapture, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    AndroidView(modifier = modifier, factory = { ctx ->
        val previewView = PreviewView(ctx)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = CameraPreviewUseCase.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
        }, ContextCompat.getMainExecutor(ctx))
        previewView
    })
}

@Preview(showBackground = true)
@Composable
fun MainMenuPreview() {
    ApplicationProjectTheme {
        MainMenuScreen(onScreenOneClick = {})
    }
}
