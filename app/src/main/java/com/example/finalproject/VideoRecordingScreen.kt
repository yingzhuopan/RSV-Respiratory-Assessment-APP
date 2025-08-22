package com.example.finalproject

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.finalproject.ui.theme.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.net.Uri
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.common.MediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.finalproject.utils.FaceMosaicVideoProcessor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoRecordingScreen(
    onRetake: () -> Unit = {},
    onContinueToResults: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var isVideoRecorded by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var showFullScreenRecorder by remember { mutableStateOf(false) }
    var lastRecordedUri by remember { mutableStateOf<Uri?>(null) }
    var isGpuProcessing by remember { mutableStateOf(false) }
    var gpuProgress by remember { mutableStateOf(0) }
    var gpuStatus by remember { mutableStateOf("") }
    var isFaceMosaicProcessing by remember { mutableStateOf(false) }
    var faceMosaicProgress by remember { mutableStateOf(0) }
    var showPreviewDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = { VideoRecordingAppBar() }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 进度指示器
            VideoProgressIndicator()
            
            Spacer(modifier = Modifier.height(0.dp))
            
            // 录制患者视频区域
            RecordVideoSection(
                isVideoRecorded = isVideoRecorded,
                isRecording = isRecording,
                onRecordClick = { showFullScreenRecorder = true }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 视频指南
            VideoGuidelinesCard()
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 刚刚拍摄的视频回看卡片（在 Continue/Retake 上方显示）- 初始也显示但无画面
            RecordedVideoCard(videoUri = lastRecordedUri, onPreviewClick = { showPreviewDialog = true })
            Spacer(modifier = Modifier.height(16.dp))
            
            // 底部按钮
            BottomActionButtons(
                onRetake = {
                    isVideoRecorded = false
                    isRecording = false
                    onRetake()
                },
                onContinue = {
                    val src = com.example.finalproject.utils.RecordingRepository.lastRecordedVideoUri
                    if (src == null) {
                        android.widget.Toast.makeText(context, "No recorded video", android.widget.Toast.LENGTH_SHORT).show()
                        return@BottomActionButtons
                    }
                    val activity = (context as? android.app.Activity)
                    if (activity == null || activity.isFinishing) {
                        android.widget.Toast.makeText(context, "Activity unavailable", android.widget.Toast.LENGTH_SHORT).show()
                        return@BottomActionButtons
                    }

                    // 串联：先 CPU/TFLite，再 GPU/lluvia
                    isGpuProcessing = true
                    gpuProgress = 0
                    gpuStatus = "CPU processing..."

                    scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                        // Step 1: CPU/TFLite 处理
                        val cpuOut = com.example.finalproject.utils.VideoProcessor(context)
                            .process(src, smoothEdges = false) { p ->
                                scope.launch(kotlinx.coroutines.Dispatchers.Main) { gpuProgress = p.coerceIn(0, 100) }
                            }

                        if (cpuOut == null) {
                            scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                isGpuProcessing = false
                                android.widget.Toast.makeText(context, "CPU processing failed", android.widget.Toast.LENGTH_LONG).show()
                            }
                            return@launch
                        }

                        // 记录 CPU 处理结果供结果页展示
                        scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            com.example.finalproject.utils.RecordingRepository.lastCpuProcessedVideoUri = cpuOut
                        }

                        // Step 2: GPU/lluvia 处理
                        scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                            gpuProgress = 0
                            gpuStatus = "Initializing GPU pipeline..."
                        }
                        val proc = com.example.finalproject.lluvia.LluviaVideoProcessor()
                        proc.processAsync(activity, cpuOut, com.example.finalproject.lluvia.LluviaVideoProcessor.Options(),
                            object : com.example.finalproject.lluvia.LluviaVideoProcessor.Callback {
                                override fun onStatus(s: String?) {
                                    s ?: return
                                    scope.launch(kotlinx.coroutines.Dispatchers.Main) { gpuStatus = s }
                                }
                                override fun onProgress(percent: Int) {
                                    scope.launch(kotlinx.coroutines.Dispatchers.Main) { gpuProgress = percent.coerceIn(0, 100) }
                                }
                                override fun onCompleted(outFile: java.io.File?) {
                                    scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                        isGpuProcessing = false
                                        val processedUri = if (outFile != null) android.net.Uri.fromFile(outFile) else null
                                        com.example.finalproject.utils.RecordingRepository.lastProcessedVideoUri = processedUri
                                        com.example.finalproject.utils.RecordingRepository.lastGpuProcessedVideoUri = processedUri
                                        // 处理完成后清空原始录制视频引用，避免后续误用
                                        com.example.finalproject.utils.RecordingRepository.lastRecordedVideoUri = null
                                        onContinueToResults()
                                    }
                                }
                                override fun onError(msg: String?, t: Throwable?) {
                                    scope.launch(kotlinx.coroutines.Dispatchers.Main) {
                                        isGpuProcessing = false
                                        com.example.finalproject.utils.RecordingRepository.lastProcessedVideoUri = null
                                        com.example.finalproject.utils.RecordingRepository.lastGpuProcessedVideoUri = null
                                        gpuStatus = msg ?: "GPU processing failed"
                                        android.widget.Toast.makeText(context, gpuStatus, android.widget.Toast.LENGTH_LONG).show()
                                        onContinueToResults()
                                    }
                                }
                            }
                        )
                    }
                }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showFullScreenRecorder) {
        Dialog(
            onDismissRequest = { showFullScreenRecorder = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            FullscreenVideoRecorder(
                onSaved = { savedUri ->
                    // 关闭录制对话框，仅保存原始视频，不立即处理
                    showFullScreenRecorder = false
                    isRecording = false
                    lastRecordedUri = savedUri
                    com.example.finalproject.utils.RecordingRepository.lastRecordedVideoUri = savedUri
                    com.example.finalproject.utils.RecordingRepository.lastProcessedVideoUri = null
                    isVideoRecorded = true

                    // 录制完成后，后台执行人脸打码处理，完成后更新预览为打码视频
                    isFaceMosaicProcessing = true
                    faceMosaicProgress = 0
                    scope.launch(kotlinx.coroutines.Dispatchers.Default) {
                        try {
                            val out = FaceMosaicVideoProcessor(context)
                                .process(savedUri, fps = 15, blockSize = 32) { p ->
                                    scope.launch(kotlinx.coroutines.Dispatchers.Main) { faceMosaicProgress = p.coerceIn(0, 100) }
                                }
                            if (out != null) {
                                launch(kotlinx.coroutines.Dispatchers.Main) {
                                    lastRecordedUri = out
                                    isFaceMosaicProcessing = false
                                    android.widget.Toast.makeText(
                                        context,
                                        "Face-mosaic video ready",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            } else {
                                launch(kotlinx.coroutines.Dispatchers.Main) { isFaceMosaicProcessing = false }
                            }
                        } catch (_: Throwable) {
                            launch(kotlinx.coroutines.Dispatchers.Main) { isFaceMosaicProcessing = false }
                        }
                    }
                },
                onClose = {
                    showFullScreenRecorder = false
                }
            )
        }
    }

    // GPU 处理中的进度对话框
    if (isGpuProcessing) {
        Dialog(onDismissRequest = { }) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(progress = (gpuProgress.coerceIn(0, 100)) / 100f)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = if (gpuStatus.isNotBlank()) "$gpuStatus  ${gpuProgress}%" else "Processing (GPU)...  ${gpuProgress}%", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    // 人脸马赛克离线处理进度对话框
    if (isFaceMosaicProcessing) {
        Dialog(onDismissRequest = { }) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "Face Mosaic", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    CircularProgressIndicator(progress = (faceMosaicProgress.coerceIn(0, 100)) / 100f)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "Processing...  ${faceMosaicProgress}%", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }

    // 录制视频预览放大弹窗
    if (showPreviewDialog) {
        Dialog(onDismissRequest = { showPreviewDialog = false }) {
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Recorded Video Preview", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { showPreviewDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewUri = lastRecordedUri
                        if (previewUri == null) {
                            Text(text = "No video", color = Color.White)
                        } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val player = ExoPlayer.Builder(ctx).build().apply {
                                        setMediaItem(MediaItem.fromUri(previewUri))
                                        prepare()
                                        playWhenReady = false
                                    }
                                    PlayerView(ctx).apply {
                                        this.player = player
                                        useController = true
                                    }
                                },
                                onRelease = { pv -> (pv as? PlayerView)?.player?.release() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoRecordingAppBar() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp),
        color = PrimaryBlue
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { /* 返回操作 */ }) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                    modifier = Modifier.padding(top = 15.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "Video Recording",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 15.dp)
            )
        }
    }
}

@Composable
fun VideoProgressIndicator() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val labels = listOf("Info", "Video", "Results")
            val currentStep = 2 // 当前在第2步
            
            repeat(3) { index ->
                val step = index + 1
                StepCircle(
                    step = step,
                    label = labels[index],
                    isActive = currentStep == step,
                    isCompleted = step < currentStep
                )
                if (step != 3) {
                    StepConnector(isActive = step < currentStep)
                }
            }
        }
    }
}



@Composable
fun RecordVideoSection(
    isVideoRecorded: Boolean,
    isRecording: Boolean,
    onRecordClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = "Record Patient Video",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // 录制区域
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .border(
                    width = 2.dp,
                    color = if (isRecording) UrgentRed else PrimaryBlue,
                    shape = RoundedCornerShape(12.dp)
                )
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = !isRecording) { onRecordClick() },
            contentAlignment = Alignment.Center
        ) {
            // 背景图片
            Image(
                painter = painterResource(id = R.drawable.background2),
                contentDescription = "Recording Background",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center
            )
            
            // 半透明遮罩层，确保文字和图标清晰可见
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.2f)
                            )
                        )
                    )
            )
            
            if (isRecording) {
                // 录制中状态
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.FiberManualRecord,
                        contentDescription = "Recording",
                        tint = UrgentRed,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Recording...",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = UrgentRed
                    )
                }
            } else {
                // 默认状态或录制完成
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Video Camera",
                        tint = if (isVideoRecorded) PrimaryBlue else TextGray,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isVideoRecorded) "Video Recorded" else "Tap to Record",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isVideoRecorded) PrimaryBlue else TextGray
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // 录制说明
        Text(
            text = "Recording Instructions",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = "Record the child's abdomen for 30 seconds while they are calm and breathing normally.",
            fontSize = 14.sp,
            color = TextGray,
            lineHeight = 20.sp
        )
    }
}



@Composable
fun VideoGuidelinesCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = "Guidelines",
                    tint = Color(0xFFFFD700), // 金黄色，更像真实灯泡
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Video Guidelines",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            val guidelines = listOf(
                Triple("Ensure good lighting", Icons.Default.WbSunny, "Lighting"),
                Triple("Keep the patient still", Icons.Default.Person, "Patient"),
                Triple("Center the torso in frame", Icons.Default.CenterFocusStrong, "Frame"),
                Triple("Maintain normal breathing", Icons.Default.Air, "Breathing")
            )
            
            guidelines.forEach { (guideline, icon, description) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = description,
                        tint = PrimaryBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = guideline,
                        fontSize = 14.sp,
                        color = TextGray,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun VideoPreviewCard() {
    // legacy placeholder kept; not used when lastRecordedUri is present
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Video Preview",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { /* 播放视频 */ },
                contentAlignment = Alignment.Center
            ) {
                // 播放按钮
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.7f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                // 时间戳
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "00:00 / 00:30",
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun RecordedVideoCard(videoUri: Uri?, onPreviewClick: () -> Unit = {}) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            // 头部：图标与标题同一行，副标题在下一行，行距更紧凑
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SmartDisplay,
                    contentDescription = null,
                    tint = PrimaryBlue
                )
                Spacer(Modifier.width(8.dp))
                Text("Recorded Video", fontWeight = FontWeight.Bold, color = TextDark)
            }
            Text(
                "Review your recently recorded breathing assessment video",
                color = TextGray,
                fontSize = 12.sp,
                lineHeight = 14.sp
            )
            Spacer(Modifier.height(12.dp))

            // Video preview with play overlay
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                if (videoUri == null) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.video_processed_background),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color.Black.copy(alpha = 0.35f), shape = androidx.compose.foundation.shape.CircleShape)
                            .padding(8.dp)
                    )
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val player = ExoPlayer.Builder(ctx).build().apply {
                                if (videoUri != null) {
                                    setMediaItem(MediaItem.fromUri(videoUri))
                                    prepare()
                                }
                                playWhenReady = false
                            }
                            PlayerView(ctx).apply {
                                this.player = player
                                useController = true
                            }
                        },
                        update = { view ->
                            val pv = view as PlayerView
                            val player = pv.player
                            if (player != null && videoUri != null) {
                                player.setMediaItem(MediaItem.fromUri(videoUri))
                                player.prepare()
                                player.playWhenReady = false
                            }
                        },
                        onRelease = { pv -> (pv as? PlayerView)?.player?.release() }
                    )
                }

                // 点击预览放大
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { onPreviewClick() }
                ) {}
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSeconds = ms / 1000
    val minutes = (totalSeconds / 60).toInt()
    val seconds = (totalSeconds % 60).toInt()
    return "%02d:%02d".format(minutes, seconds)
}

@Composable
fun BottomActionButtons(
    onRetake: () -> Unit,
    onContinue: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onRetake,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = PrimaryBlue
            )
        ) {
            Text(
                text = "Retake",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
        
        Button(
            onClick = onContinue,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryBlue
            )
        ) {
            Text(
                text = "Process",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
        }
    }
} 