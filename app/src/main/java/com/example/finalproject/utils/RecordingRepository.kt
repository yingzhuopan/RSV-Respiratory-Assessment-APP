package com.example.finalproject.utils

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object RecordingRepository {
    var lastRecordedVideoUri: Uri? by mutableStateOf(null)
    // 兼容字段：历史上仅存储单一“处理后视频”（当前保持为 GPU 输出）
    var lastProcessedVideoUri: Uri? by mutableStateOf(null)

    // 新增：分别记录 CPU 与 GPU 处理后的视频，用于结果页分别展示
    var lastCpuProcessedVideoUri: Uri? by mutableStateOf(null)
    var lastGpuProcessedVideoUri: Uri? by mutableStateOf(null)
}



