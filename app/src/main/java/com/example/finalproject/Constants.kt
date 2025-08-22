package com.example.finalproject

object Constants {
    const val MODEL_PATH = "best_float32_4.tflite"
    val LABELS_PATH: String? = "labels.txt"
    // 抽帧时间间隔（毫秒）
    const val VIDEO_FRAME_INTERVAL_MS: Long = 33L
    // 视频处理最大长边
    const val VIDEO_MAX_LONG_SIDE: Int = 480
    // 是否绘制遮罩（false=只画框，true=遮罩+框）
    const val VIDEO_DRAW_MASK: Boolean = false
    // 使用原视频时间戳
    const val VIDEO_USE_ORIGINAL_TIMESTAMPS: Boolean = true
    // 跟踪重检间隔（帧）
    const val REDETECT_INTERVAL_FRAMES: Int = 120
    // 锁定边框大小
    const val VIDEO_LOCK_BOX_SIZE: Boolean = true

    // TFLite 推理默认使用 GPU（设备支持时）；关闭可强制使用 CPU
    const val TFLITE_USE_GPU: Boolean = true
    const val TFLITE_CPU_THREADS: Int = 4
}
