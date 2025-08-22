package com.example.finalproject

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import com.example.finalproject.ui.theme.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.res.painterResource
import com.example.finalproject.R
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.common.MediaItem
import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssessmentResultsScreen() {
    Scaffold(
        topBar = { ResultsAppBar() }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PageBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            // 进度条
            ProgressIndicator(currentStep = 3)

            Spacer(modifier = Modifier.height(0.dp))
            
            // 内容区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PatientInfoCard("Emily Johnson", 4, "2024-05-01")
                AssessmentOverviewCard(score = 7, total = 10, severity = "Moderate")
                ProcessedVideoAnalysisCard()
                RecommendationCard(score = 7)
                BottomActionButtons()
                
                // 底部安全间距（缩小与底部导航栏的距离）
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

// ------------- AppBar -------------
@Composable
fun ResultsAppBar() {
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
                    modifier = Modifier.padding(top = 15.dp) // 往下移 4dp
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = "Result",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 15.dp) // 往下挪 4dp
            )
        }
    }
}

// ------------- Progress -------------
@Composable
fun ProgressIndicator(currentStep: Int) {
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
            repeat(3) { index ->
                val step = index + 1
                ResultStepCircle(step, labels[index], currentStep == step, step < currentStep)
                if (step != 3) ResultStepConnector(isActive = step < currentStep)
            }
        }
    }
}

@Composable
private fun ResultStepCircle(step: Int, label: String, isActive: Boolean, isCompleted: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    color = if (isActive) PrimaryBlue else if (isCompleted) PrimaryBlue else Color(0xFFE0E0E0),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = step.toString(), color = Color.White, fontWeight = FontWeight.Bold)
        }
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (isActive) PrimaryBlue else TextGray,
            fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
private fun ResultStepConnector(isActive: Boolean) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(2.dp)
            .background(
                color = if (isActive) PrimaryBlue else Color(0xFFE0E0E0),
                shape = RoundedCornerShape(1.dp)
            )
    )
}

// ------------- Patient Info -------------
@Composable
fun PatientInfoCard(name: String, age: Int, date: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("$name, ${age} yrs", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            Text(date, color = TextGray, fontSize = 14.sp)
        }
    }
}

// ------------- Score Ring -------------
@Composable
fun ScoreRing(score: Int, total: Int, severity: String) {
    val progress = score.toFloat() / total.toFloat()
    val ringColor = when {
        score <= 3 -> Color(0xFF4CAF50) // 绿色
        score <= 6 -> Color(0xFFFF9800) // 橙色
        else -> Color(0xFFF44336) // 红色
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                // 背景圆环
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0xFFE0E0E0),
                        radius = size.minDimension / 2 - 2.dp.toPx(),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 12.dp.toPx())
                    )
                }
                
                // 进度圆环
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = progress * 360f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 14.dp.toPx(),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    )
                }
                
                // 中间文字
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "$score/$total",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = severity,
                        fontSize = 14.sp,
                        color = TextGray
                    )
                }
            }
        }
    }
}

// ------------- Overview: Ring + Summary in one card -------------
@Composable
fun AssessmentOverviewCard(score: Int, total: Int, severity: String) {
    val progress = score.toFloat() / total.toFloat()
    val ringColor = when {
        score <= 3 -> Color(0xFF4CAF50)
        score <= 6 -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ring section (no extra card)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Background ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFFE0E0E0),
                            radius = size.minDimension / 2 - 2.dp.toPx(),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 12.dp.toPx())
                        )
                    }
                    // Progress ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = progress * 360f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 14.dp.toPx(),
                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                            )
                        )
                    }
                    // Center text
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$score/$total",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = severity,
                            fontSize = 14.sp,
                            color = TextGray
                        )
                    }
                }
            }

            // 轻微间距，让圆环与总结区域分离
            Spacer(modifier = Modifier.height(6.dp))

            // Summary section grouped with tighter spacing (2dp)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                color = Color(0xFFFFF9C4),
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = TextDark,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Mod. Resp. Distress",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = PrimaryBlue
                    )
                }
                Text(
                    "Signs of increased work of breathing",
                    fontSize = 12.sp,
                    color = TextGray,
                    modifier = Modifier.padding(start = 32.dp)
                )
            }

            HorizontalDivider(
                color = Color(0xFFE0E0E0),
                thickness = 1.dp
            )

            Text("Key Findings:", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)

            val findings = listOf(
                Pair(Icons.Default.CheckCircle, "Breathing rate: 24 breaths/min(N)"),
                Pair(Icons.Default.Warning, "Mild chest retractions observed"),
                Pair(Icons.Default.Cancel, "Wheezing detected in lung sounds")
            )
            findings.forEach { (icon, text) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = when (icon) {
                            Icons.Default.CheckCircle -> Color(0xFF4CAF50)
                            Icons.Default.Warning -> Color(0xFFFF9800)
                            Icons.Default.Cancel -> Color(0xFFF44336)
                            else -> TextGray
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text, fontSize = 14.sp, color = TextDark)
                }
            }
        }
    }
}

@Composable
fun ProcessedVideoAnalysisCard() {
    val videoUri = com.example.finalproject.utils.RecordingRepository.lastProcessedVideoUri
    // State lifted to function scope so dialog can access
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var showProgress by remember { mutableStateOf(false) }
    var chartBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var showVideoPreviewDialog by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text("Processed Video Analysis", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                Text("AI Enhanced", color = PrimaryBlue, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f/9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                if (videoUri == null) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(48.dp))
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val player = ExoPlayer.Builder(ctx).build().apply {
                                setMediaItem(MediaItem.fromUri(videoUri))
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
                // 点击放大预览（有视频时可点）
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(enabled = videoUri != null) { showVideoPreviewDialog = true }
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Favorite, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Breathing Rate: 24/min", color = TextDark, fontSize = 12.sp)
                }
                // Full Report: 点击后计算运动强度并弹窗展示折线图
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !showProgress) {
                        val uri = com.example.finalproject.utils.RecordingRepository.lastProcessedVideoUri
                        if (uri == null) return@clickable
                        showProgress = true
                        kotlinx.coroutines.GlobalScope.launch(kotlinx.coroutines.Dispatchers.Default) {
                            try {
                                val res = com.example.finalproject.utils.MotionAnalysis.computeMotionSeries(ctx, uri)
                                val peak = com.example.finalproject.utils.MotionAnalysis.analyzeBreathing(res.values, res.fps)
                                val width = (ctx.resources.displayMetrics.widthPixels * 0.9f).toInt()
                                val height = (ctx.resources.displayMetrics.density * 240f).toInt()
                                val bmp = com.example.finalproject.utils.MotionAnalysis.renderMotionChart(
                                    ctx,
                                    res.values,
                                    width,
                                    height,
                                    res.fps,
                                    peaks = peak.peakIndices,
                                    bpm = peak.breathsPerMin
                                )
                                withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    chartBitmap = bmp
                                    showDialog = true
                                }
                            } catch (_: Throwable) {
                                withContext(kotlinx.coroutines.Dispatchers.Main) {
                                    android.widget.Toast.makeText(ctx, "Analysis failed", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            } finally {
                                withContext(kotlinx.coroutines.Dispatchers.Main) { showProgress = false }
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showProgress) "Analyzing..." else "Full Report", color = PrimaryBlue, fontSize = 12.sp)
                }
            }
        }
    }
    if (showDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showDialog = false }) {
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Motion Intensity (Full Frame)", fontWeight = FontWeight.Bold, color = TextDark)
                        IconButton(onClick = { showDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val bmp = chartBitmap
                    if (bmp != null) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 360.dp),
                            factory = { android.widget.ImageView(it).apply {
                                setImageBitmap(bmp)
                                adjustViewBounds = true
                            } }
                        )
                    } else {
                        Text("No data", color = TextGray)
                    }
                }
            }
        }
    }

    // 视频放大预览弹窗
    if (showVideoPreviewDialog) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { showVideoPreviewDialog = false }) {
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Processed Video Preview", fontWeight = FontWeight.Bold, color = TextDark)
                        IconButton(onClick = { showVideoPreviewDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        val uri = videoUri
                        if (uri == null) {
                            Text("No video", color = Color.White)
                        } else {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val player = ExoPlayer.Builder(ctx).build().apply {
                                        setMediaItem(MediaItem.fromUri(uri))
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
fun CpuAndGpuComparisonCard() {
    val cpuUri = com.example.finalproject.utils.RecordingRepository.lastCpuProcessedVideoUri
    val gpuUri = com.example.finalproject.utils.RecordingRepository.lastGpuProcessedVideoUri
    if (cpuUri == null && gpuUri == null) return

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("CPU vs GPU Outputs", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)

            if (cpuUri != null) {
                Text("CPU (TFLite) Output", color = TextGray, fontSize = 12.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val player = ExoPlayer.Builder(ctx).build().apply {
                                setMediaItem(MediaItem.fromUri(cpuUri))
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

            if (gpuUri != null) {
                Text("GPU (Lluvia) Output", color = TextGray, fontSize = 12.sp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black)
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val player = ExoPlayer.Builder(ctx).build().apply {
                                setMediaItem(MediaItem.fromUri(gpuUri))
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

// ------------- Assessment Summary -------------
@Composable
fun AssessmentSummaryCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Assessment Summary", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TextDark)
            
            // 小标题区域
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 浅黄色背景的圆角图标
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = Color(0xFFFFF9C4),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                
                // 小标题文字
                Text(
                    "Moderate Respiratory Distress",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = PrimaryBlue
                )
            }
            
            // 次级说明文字
            Text(
                "Signs of increased work of breathing",
                fontSize = 14.sp,
                color = TextGray,
                modifier = Modifier.padding(start = 32.dp) // 与图标对齐
            )
            
            // 分隔线
            HorizontalDivider(
                color = Color(0xFFE0E0E0),
                thickness = 1.dp,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            // Key Findings 标题
            Text("Key Findings:", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextDark)
            
            // Key findings 列表
            val findings = listOf(
                Pair(Icons.Default.CheckCircle, "Breathing rate: 24 breaths/min (Normal)"),
                Pair(Icons.Default.Warning, "Mild chest retractions observed"),
                Pair(Icons.Default.Cancel, "Wheezing detected in lung sounds")
            )
            findings.forEach { (icon, text) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = when (icon) {
                            Icons.Default.CheckCircle -> Color(0xFF4CAF50) // 绿色
                            Icons.Default.Warning -> Color(0xFFFF9800) // 橙色
                            Icons.Default.Cancel -> Color(0xFFF44336) // 红色
                            else -> TextGray
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(text, fontSize = 14.sp, color = TextDark)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

// ------------- Recommendation -------------
@Composable
fun RecommendationCard(score: Int = 7) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // 头部标题 + 描述（统一与下方卡片的图标尺寸与间距，保证左右对齐）
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(color = Color(0xFFFFF3C4), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color(0xFFB58900))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Medical Recommendation",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextDark,
                        style = androidx.compose.ui.text.TextStyle(lineHeight = 18.sp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Based on the assessment results, we recommend:",
                        fontSize = 13.sp,
                        color = TextGray,
                        style = androidx.compose.ui.text.TextStyle(lineHeight = 18.sp)
                    )
                }
            }

            // 卡片一：Urgent Care Required
            Surface(
                color = Color(0xFFFFF8E1),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(color = Color(0xFFFFF3C4), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = Color(0xFFB45309))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Urgent Care Required",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFB45309),
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 16.sp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Seek medical attention within 24 hours",
                            fontSize = 13.sp,
                            color = Color(0xFFB45309),
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 18.sp)
                        )
                    }
                }
            }

            // 卡片二：Monitor Symptoms
            Surface(
                color = Color(0xFFEAF2FF),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(color = Color(0xFFDDE9FF), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, tint = PrimaryBlue)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Monitor Symptoms",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = PrimaryBlue,
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 16.sp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Watch for increased breathing difficulty or worsening cough",
                            fontSize = 13.sp,
                            color = PrimaryBlue,
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 18.sp)
                        )
                    }
                }
            }

            // 卡片三：Home Care
            Surface(
                color = Color(0xFFE8F5E9),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(color = Color(0xFFDFF3E3), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = Color(0xFF2E7D32))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Home Care",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF2E7D32),
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 16.sp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Keep child upright, ensure rest and adequate hydration",
                            fontSize = 13.sp,
                            color = Color(0xFF2E7D32),
                            style = androidx.compose.ui.text.TextStyle(lineHeight = 18.sp)
                        )
                    }
                }
            }
        }
    }
}

// ------------- Bottom Buttons -------------
@Composable
fun BottomActionButtons() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        OutlinedButton(
            onClick = { /* Reassess */ },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDark)
        ) {
            Text("Reassess", fontSize = 16.sp)
        }
        Button(
            onClick = { /* Save */ },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
        ) {
            Text("Save", fontSize = 16.sp, color = Color.White)
        }
    }
}

// ------------- Preview -------------
@Preview(showBackground = true)
@Composable
fun AssessmentResultsScreenPreview() {
    FinalProjectTheme { AssessmentResultsScreen() }
}