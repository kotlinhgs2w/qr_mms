package com.qrmaster.pro.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val ScannerMint = Color(0xFFB8E8D5)

@Composable
fun CameraScanner(onResult: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            runCatching { InputImage.fromFilePath(context, uri) }
                .onSuccess { image ->
                    BarcodeScanning.getClient().process(image)
                        .addOnSuccessListener { codes ->
                            val value = codes.firstOrNull()?.rawValue
                            if (!value.isNullOrBlank()) onResult(value)
                            else Toast.makeText(context, "QR-код на изображении не найден", Toast.LENGTH_SHORT).show()
                        }
                        .addOnFailureListener {
                            Toast.makeText(context, "Не удалось прочитать изображение", Toast.LENGTH_SHORT).show()
                        }
                }
                .onFailure {
                    Toast.makeText(context, "Не удалось открыть изображение", Toast.LENGTH_SHORT).show()
                }
        }
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }

    Column(Modifier.fillMaxSize().background(Color(0xFF10151A))) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("← Назад", color = ScannerMint) }
            Spacer(Modifier.weight(1f))
            Text("СКАНЕР QR", color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { galleryLauncher.launch("image/*") }) { Text("Галерея", color = ScannerMint) }
        }
        if (!granted) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("Разрешите доступ к камере, чтобы сканировать QR-коды.", color = Color.White)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("Разрешить камеру") }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val view = PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
                        val future = ProcessCameraProvider.getInstance(ctx)
                        val executor = Executors.newSingleThreadExecutor()
                        val sent = AtomicBoolean(false)
                        future.addListener({
                            val provider = future.get()
                            val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                            val scanner = BarcodeScanning.getClient()
                            analysis.setAnalyzer(executor) { proxy ->
                                val media = proxy.image
                                if (media == null || sent.get()) {
                                    proxy.close()
                                } else {
                                    scanner.process(InputImage.fromMediaImage(media, proxy.imageInfo.rotationDegrees))
                                        .addOnSuccessListener { codes ->
                                            val halfFrame = minOf(media.width, media.height) * 0.35f
                                            val centerX = media.width / 2f
                                            val centerY = media.height / 2f
                                            val centered = codes.firstOrNull { code ->
                                                val bounds = code.boundingBox
                                                bounds != null &&
                                                    kotlin.math.abs(bounds.exactCenterX() - centerX) <= halfFrame &&
                                                    kotlin.math.abs(bounds.exactCenterY() - centerY) <= halfFrame
                                            }
                                            val result = centered?.rawValue
                                            if (!result.isNullOrBlank() && sent.compareAndSet(false, true)) onResult(result)
                                        }
                                        .addOnCompleteListener { proxy.close() }
                                }
                            }
                            try {
                                provider.unbindAll()
                                provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
                            } catch (_: Exception) { }
                        }, ContextCompat.getMainExecutor(ctx))
                        view
                    }
                )
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(270.dp)
                            .border(2.dp, ScannerMint, RoundedCornerShape(28.dp))
                            .padding(12.dp)
                            .border(1.dp, ScannerMint.copy(alpha = .45f), RoundedCornerShape(20.dp))
                    )
                    Spacer(Modifier.height(26.dp))
                    Text("Поместите QR-код внутрь рамки", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("Код распознаётся в центральной области", color = Color.White.copy(alpha = .75f))
                }
            }
        }
    }
}
