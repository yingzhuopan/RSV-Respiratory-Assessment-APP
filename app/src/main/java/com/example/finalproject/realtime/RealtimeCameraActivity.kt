package com.example.finalproject.realtime

import android.os.Bundle
import android.widget.FrameLayout
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.commit

class RealtimeCameraActivity : FragmentActivity() {
    companion object {
        init {
            try { System.loadLibrary("mediapipe_jni") } catch (_: Throwable) {}
            try { System.loadLibrary("opencv_java3") } catch (_: Throwable) {}
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = FrameLayout(this).apply { id = android.R.id.content }
        setContentView(container)
        // 已不再使用实时 Fragment，直接关闭或保留空 Activity（防止老入口崩溃）
        finish()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        try {
            com.google.mediapipe.components.PermissionHelper.onRequestPermissionsResult(
                requestCode, permissions, grantResults
            )
        } catch (_: Throwable) {}
    }
}


