package com.example.finalproject

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.finalproject.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RSVHomeScreen(onViewPastRecords: () -> Unit = {}) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    val pickVideo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            isProcessing = false
            return@rememberLauncherForActivityResult
        }
        scope.launch(Dispatchers.Default) {
            // 第一阶段：CPU/TFLite 处理
            val cpuOut = com.example.finalproject.utils.VideoProcessor(context)
                .process(uri, smoothEdges = false) { p ->
                    scope.launch(Dispatchers.Main) { progress = p }
                }

            if (cpuOut == null) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "CPU processing failed", Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            // 第二阶段：GPU/lluvia 处理（以 CPU 输出为输入）
            withContext(Dispatchers.Main) { progress = 0 }
            val activity = (context as? android.app.Activity)
            if (activity == null || activity.isFinishing) {
                withContext(Dispatchers.Main) {
                    isProcessing = false
                    Toast.makeText(context, "Activity unavailable (GPU step)", Toast.LENGTH_SHORT).show()
                }
                return@launch
            }

            val latch = java.util.concurrent.CountDownLatch(1)
            val gpuProcessor = com.example.finalproject.lluvia.LluviaVideoProcessor()
            var gpuSavedUri: android.net.Uri? = null
            gpuProcessor.processAsync(
                activity,
                cpuOut,
                com.example.finalproject.lluvia.LluviaVideoProcessor.Options(),
                object : com.example.finalproject.lluvia.LluviaVideoProcessor.Callback {
                    override fun onStatus(s: String?) { /* 可选：扩展 UI 状态文案 */ }
                    override fun onProgress(percent: Int) {
                        scope.launch(Dispatchers.Main) { progress = percent.coerceIn(0, 100) }
                    }
                    override fun onCompleted(outFile: java.io.File?) {
                        try {
                            if (outFile != null && outFile.exists()) {
                                val saved = com.example.finalproject.utils.MediaStoreUtils.saveVideoFileToGallery(
                                    context,
                                    outFile,
                                    displayName = "lluvia_processed.mp4",
                                    subDir = "FinalProject"
                                )
                                gpuSavedUri = saved
                            }
                        } catch (_: Throwable) {}
                        finally { latch.countDown() }
                    }
                    override fun onError(msg: String?, t: Throwable?) {
                        latch.countDown()
                    }
                }
            )

            // 等待 GPU 回调结束
            latch.await()
            withContext(Dispatchers.Main) {
                isProcessing = false
                Toast.makeText(
                    context,
                    if (gpuSavedUri != null) "Saved video (GPU)" else "GPU processing failed",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PageBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // 顶部区域
            TopSection()
            
            // 标题区域
            TitleSection()
            
            Spacer(modifier = Modifier.height(8.dp)) // 缩小间距到8dp
            
            // 操作按钮区域
            ActionButtonsSection(
                onStartNewAssessment = {
                    isProcessing = true
                    progress = 0
                    pickVideo.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                onViewPastRecords = onViewPastRecords
            )
            
            Spacer(modifier = Modifier.height(12.dp)) // 缩小间距到12dp
            
            // 最近评估区域
            RecentAssessmentsSection()
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // 帮助按钮
            HelpButtonSection()
            
            Spacer(modifier = Modifier.height(20.dp))
        }
        
        // 底部导航栏
        if (isProcessing) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { }) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(progress = (progress.coerceIn(0, 100)) / 100f)
                        Spacer(Modifier.height(12.dp))
                        Text(text = "Processing...  ${progress}%", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun TopSection() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Logo - 使用实际图片
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PrimaryBlue),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MedicalServices,
                contentDescription = "Logo",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
        
        // 右侧按钮
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 世界图标按钮
            IconButton(
                onClick = { /* 切换语言 */ }
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = "Language",
                    tint = TextGray,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            // 状态标签 - 优化样式
            Surface(
                color = OnlineGreenLight,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Online",
                    color = OnlineGreen,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun TitleSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "RSV Assessment",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Children's Respiratory Health Screening",
            fontSize = 16.sp,
            color = TextGray,
            textAlign = TextAlign.Center
        )
        
        Text(
            text = "For Healthcare Providers",
            fontSize = 16.sp,
            color = TextGray,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ActionButtonsSection(onStartNewAssessment: () -> Unit, onViewPastRecords: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Start New Assessment 按钮
        Button(
            onClick = onStartNewAssessment,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp), // 增加到72dp高度
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryBlue
            ),
            shape = RoundedCornerShape(28.dp) // 增加到28dp圆角
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalHospital, // 使用听诊器样式的图标
                contentDescription = null,
                modifier = Modifier.size(24.dp) // 增加图标大小
            )
            Spacer(modifier = Modifier.width(12.dp)) // 增加间距到12dp
            Text(
                text = "Start New Assessment",
                fontSize = 18.sp, // 增加字体大小
                fontWeight = FontWeight.Bold // 字体加粗
            )
        }
        
        // View Past Records 按钮
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = BackgroundWhite
            ),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp) // 添加轻微阴影
        ) {
            OutlinedButton(
                onClick = onViewPastRecords,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp), // 增加高度到72dp
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp) // 增加左右padding
            ) {
                Icon(
                    imageVector = Icons.Default.Assessment, // 使用图表图标
                    contentDescription = null,
                    modifier = Modifier.size(24.dp) // 增加图标大小
                )
                Spacer(modifier = Modifier.width(12.dp)) // 增加间距
                Text(
                    text = "View Past Records",
                    fontSize = 18.sp, // 增加字体大小
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun RecentAssessmentsSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        // 标题行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent Assessments",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            
            TextButton(
                onClick = { /* 查看全部 */ }
            ) {
                Text(
                    text = "View All",
                    color = PrimaryBlue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // 评估卡片列表
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AssessmentCard(
                name = "Emily Johnson",
                time = "Today, 10:15 AM",
                status = "Urgent",
                statusColor = UrgentRed,
                colorBarColor = Color(0xFFFF4D4D) // 红色 #FF4D4D
            )
            
            AssessmentCard(
                name = "Michael Thompson",
                time = "Yesterday, 9:45 PM",
                status = "Follow-up",
                statusColor = FollowUpYellow,
                colorBarColor = Color(0xFFFFD54F) // 黄色 #FFD54F
            )
        }
    }
}

@Composable
fun AssessmentCard(
    name: String,
    time: String,
    status: String,
    statusColor: Color,
    colorBarColor: Color
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp), // 设置固定高度
        colors = CardDefaults.cardColors(containerColor = BackgroundWhite),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(), // 现在可以填充整个卡片高度
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 彩色竖条 - 现在可以正确填充高度
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(
                        color = colorBarColor,
                        shape = RoundedCornerShape(
                            topStart = 12.dp,
                            bottomStart = 12.dp
                        )
                    )
            )
            
            // 内容区域
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = time,
                        fontSize = 14.sp,
                        color = TextGrayLight
                    )
                }

                Surface(
                    color = if (status == "Urgent") Color(0xFFFFF5F5) else Color(0xFFFFFBF0),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = status,
                        color = if (status == "Urgent") Color(0xFFDC2626) else Color(0xFFD97706),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun HelpButtonSection() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        OutlinedButton(
            onClick = { /* 需要帮助 */ },
            shape = RoundedCornerShape(12.dp),

        ) {
            Icon(
                imageVector = Icons.Default.Help,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Need Help?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

 

@Preview(showBackground = true)
@Composable
fun RSVHomeScreenPreview() {
    FinalProjectTheme {
        RSVHomeScreen(onViewPastRecords = {})
    }
}