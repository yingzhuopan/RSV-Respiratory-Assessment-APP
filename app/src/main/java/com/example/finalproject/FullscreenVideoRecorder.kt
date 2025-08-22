package com.example.finalproject

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.video.*
import androidx.camera.video.FileOutputOptions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.app.Activity
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.finalproject.ui.theme.PrimaryBlue
import com.example.finalproject.ui.theme.UrgentRed
import android.net.Uri
import android.media.MediaMetadataRetriever
import java.io.File
import java.io.InputStream
import java.io.OutputStream

@Composable
fun FullscreenVideoRecorder(
    onSaved: (android.net.Uri) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Permissions
    var permissionsGranted by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val cameraOk = result[Manifest.permission.CAMERA] == true
        val audioOk = result[Manifest.permission.RECORD_AUDIO] == true
        permissionsGranted = cameraOk && audioOk
    }
    LaunchedEffect(Unit) {
        val cameraOk = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val audioOk = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (cameraOk && audioOk) permissionsGranted = true else permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    // CameraX
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    var recorder by remember { mutableStateOf<Recorder?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var recording by remember { mutableStateOf<Recording?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var useFront by remember { mutableStateOf(false) }
    var pendingPreviewUri by remember { mutableStateOf<Uri?>(null) }
    var pendingOutputFile by remember { mutableStateOf<File?>(null) }
    var previewVideoWidthPx by remember { mutableStateOf<Int?>(null) }
    var previewVideoHeightPx by remember { mutableStateOf<Int?>(null) }
    var recordingStartMs by remember { mutableStateOf<Long?>(null) }
    var elapsedMs by remember { mutableStateOf(0L) }

    fun bindCamera() {
        val provider = cameraProvider ?: return
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val qualitySelector = QualitySelector.from(Quality.HD)
        val rec = Recorder.Builder().setQualitySelector(qualitySelector).build()
        val vc = VideoCapture.withOutput(rec)
        recorder = rec
        videoCapture = vc
        val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        provider.unbindAll()
        provider.bindToLifecycle(lifecycleOwner, selector, preview, vc)
    }

    fun startRecording() {
        // Clear any previous preview
        pendingPreviewUri = null
        pendingOutputFile = null
        val vc = videoCapture ?: return
        val file = File(context.cacheDir, "record_${System.currentTimeMillis()}.mp4")
        pendingOutputFile = file
        val fileOutput = FileOutputOptions.Builder(file).build()
        val pending = vc.output.prepareRecording(context, fileOutput).apply {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                withAudioEnabled()
            }
        }
        val exec = ContextCompat.getMainExecutor(context)
        recording = pending.start(exec) { event ->
            if (event is VideoRecordEvent.Finalize) {
                isRecording = false
                recordingStartMs = null
                if (!event.hasError()) {
                    pendingPreviewUri = event.outputResults.outputUri
                    // 读取视频宽高和旋转，计算预览比例，确保横屏视频横屏显示
                    try {
                        val retriever = MediaMetadataRetriever()
                        pendingOutputFile?.let { retriever.setDataSource(it.absolutePath) }
                        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
                        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
                        val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                        if (w > 0 && h > 0) {
                            if (rot % 180 == 0) {
                                previewVideoWidthPx = w
                                previewVideoHeightPx = h
                            } else {
                                previewVideoWidthPx = h
                                previewVideoHeightPx = w
                            }
                        } else { previewVideoWidthPx = null; previewVideoHeightPx = null }
                        retriever.release()
                    } catch (_: Exception) {
                        previewVideoWidthPx = null
                        previewVideoHeightPx = null
                    }
                } else {
                    pendingPreviewUri = null
                    pendingOutputFile?.delete()
                    pendingOutputFile = null
                    previewVideoWidthPx = null
                    previewVideoHeightPx = null
                }
            }
        }
        isRecording = true
        recordingStartMs = System.currentTimeMillis()
    }

    fun stopRecording() {
        try { recording?.stop() } catch (_: Exception) {}
    }

    LaunchedEffect(permissionsGranted) {
        if (!permissionsGranted) return@LaunchedEffect
        cameraProvider = cameraProviderFuture.get()
        bindCamera()
    }

    LaunchedEffect(useFront) {
        if (permissionsGranted && cameraProvider != null) bindCamera()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

            // 顶部录制栏
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                color = PrimaryBlue
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 返回
                    Icon(
                        modifier = Modifier
                            .size(24.dp)
                            .clickable {
                                if (isRecording) stopRecording()
                                onClose()
                            },
                        imageVector = Icons.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White
                    )

                    // 中间标题 + 计时
                    Spacer(modifier = Modifier.width(12.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                    ) {
                        Text(
                            text = "Recording...",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = formatTime(elapsedMs),
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 右侧红点
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(if (isRecording) UrgentRed else Color.Transparent)
                    )
                }
            }

            // 底部操作栏（Cancel / Record Toggle / Done）
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                color = PrimaryBlue
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                ) {
                    // Cancel
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color.White.copy(alpha = 0.2f))
                                .clickable {
                                    if (isRecording) {
                                        stopRecording()
                                    }
                                    // 如果已有预览，删除临时并回到相机；否则直接关闭
                                    if (pendingPreviewUri != null) {
                                        pendingOutputFile?.delete(); pendingOutputFile = null; pendingPreviewUri = null
                                    } else {
                                        onClose()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White) }
                        Spacer(Modifier.height(4.dp))
                        Text("Cancel", color = Color.White, fontSize = 11.sp)
                    }

                    // Record / Stop
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(Color(0xFFFF5252))
                                .clickable {
                                    if (isRecording) stopRecording() else startRecording()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            // 外环
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(Color(0xFFE53935))
                            )
                            if (isRecording) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                        .background(Color.White)
                                )
                            } else {
                                Icon(Icons.Filled.FiberManualRecord, contentDescription = null, tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(if (isRecording) "Recording" else "Record", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Done（仅在有预览时可用）
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val enabled = pendingPreviewUri != null
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(if (enabled) Color.White.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f))
                                .clickable(enabled = enabled) {
                                    // 保存到相册
                                    val uri = pendingPreviewUri ?: return@clickable
                                    val input: InputStream? = try { context.contentResolver.openInputStream(uri) } catch (_: Exception) { null }
                                    if (input != null) {
                                        val name = "record_${System.currentTimeMillis()}"
                                        val values = ContentValues().apply {
                                            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                                            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/FinalProject")
                                            }
                                        }
                                        val dest = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                                        if (dest != null) {
                                            val output: OutputStream? = context.contentResolver.openOutputStream(dest)
                                            if (output != null) {
                                                input.use { ins -> output.use { outs -> ins.copyTo(outs) } }
                                                onSaved(dest)
                                            }
                                        }
                                    }
                                    pendingOutputFile?.delete(); pendingOutputFile = null; pendingPreviewUri = null
                                },
                            contentAlignment = Alignment.Center
                        ) { Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White) }
                        Spacer(Modifier.height(4.dp))
                        Text("Done", color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            // Preview overlay when recording finished
            pendingPreviewUri?.let { uri ->
                // 使用 ExoPlayer + PlayerView，自动处理视频旋转信息（预览卡片缩小显示）
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val maxW = maxWidth
                    val maxH = maxHeight
                    val vW = previewVideoWidthPx
                    val vH = previewVideoHeightPx
                    val aspect = if (vW != null && vH != null && vW > 0 && vH > 0) vW.toFloat() / vH.toFloat() else null
                    val ratio = aspect ?: (16f / 9f)
                    // 预览宽度改为屏幕宽度的 80%，并居中显示，圆角 12dp
                    val playerModifier = Modifier
                        .align(Alignment.Center)
                        .width(maxW * 0.8f)
                        .aspectRatio(ratio)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                    AndroidView(
                        modifier = playerModifier,
                        factory = { ctx ->
                            val player = androidx.media3.exoplayer.ExoPlayer.Builder(ctx).build().apply {
                                setMediaItem(androidx.media3.common.MediaItem.fromUri(uri))
                                repeatMode = androidx.media3.common.Player.REPEAT_MODE_ALL
                                prepare()
                                playWhenReady = true
                            }
                            androidx.media3.ui.PlayerView(ctx).apply {
                                this.player = player
                                useController = false
                                resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        onRelease = { pv ->
                            (pv as? androidx.media3.ui.PlayerView)?.player?.release()
                        }
                    )
                }
                // 移除旧版的 Save/Cancel 行，使用底部操作栏
            }
        }
    }

    // 计时器
    LaunchedEffect(isRecording, recordingStartMs) {
        while (isRecording && recordingStartMs != null) {
            elapsedMs = System.currentTimeMillis() - (recordingStartMs ?: 0L)
            kotlinx.coroutines.delay(250)
        }
    }

    // 隐藏系统底部导航栏，退出时恢复
    DisposableEffect(Unit) {
        val activity = (context as? Activity)
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, window.decorView) else null
        controller?.hide(WindowInsetsCompat.Type.navigationBars())
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        onDispose {
            controller?.show(WindowInsetsCompat.Type.navigationBars())
        }
    }
}

// 本地时间格式化，避免跨文件私有函数访问问题
private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSeconds = ms / 1000
    val minutes = (totalSeconds / 60).toInt()
    val seconds = (totalSeconds % 60).toInt()
    return String.format("%02d:%02d", minutes, seconds)
}



