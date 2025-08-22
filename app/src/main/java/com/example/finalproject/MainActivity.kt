package com.example.finalproject

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Face
import com.example.finalproject.ui.theme.FinalProjectTheme
import com.example.finalproject.ui.theme.*
import com.example.finalproject.RSVHomeScreen
import com.example.finalproject.AssessmentScreen
import com.example.finalproject.VideoRecordingScreen
import com.example.finalproject.RecordsScreen
import com.example.finalproject.AssessmentResultsScreen

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.finalproject.utils.VideoProcessor
import com.example.finalproject.utils.FaceMosaicVideoProcessor
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth

// 页面枚举
enum class Screen {
    HOME, ASSESSMENT, VIDEO_RECORDING, RESULTS, RECORDS, RECORD_DETAIL
}

class MainActivity : ComponentActivity() {
    private lateinit var videoPickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var lluviaPickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>
    private lateinit var faceMosaicPickerLauncher: ActivityResultLauncher<PickVisualMediaRequest>

    private fun pickVideoAndProcess() {
        videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    private fun pickVideoAndProcessLluvia() {
        lluviaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    private fun pickVideoAndFaceMosaic() {
        faceMosaicPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        videoPickerLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { sel ->
                lifecycleScope.launch(Dispatchers.Default) {
                    val out = VideoProcessor(this@MainActivity).process(sel, smoothEdges = false) { /* progress */ }
                    launch(Dispatchers.Main) {
                        android.widget.Toast.makeText(this@MainActivity, if (out!=null) "Saved video" else "Failed", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        lluviaPickerLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { sel ->
                val proc = com.example.finalproject.lluvia.LluviaVideoProcessor()
                proc.processAsync(this, sel, com.example.finalproject.lluvia.LluviaVideoProcessor.Options(),
                    object : com.example.finalproject.lluvia.LluviaVideoProcessor.Callback {
                        override fun onStatus(s: String?) {
                            if (s != null) runOnUiThread {
                                android.widget.Toast.makeText(this@MainActivity, s, android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onProgress(percent: Int) { /* 可选：进度UI */ }
                        override fun onCompleted(outFile: java.io.File?) {
                            runOnUiThread {
                                android.widget.Toast.makeText(this@MainActivity, "Saved video", android.widget.Toast.LENGTH_SHORT).show()
                                // 可选：直接调用系统播放器
                                try {
                                    val uri = androidx.core.content.FileProvider.getUriForFile(
                                        this@MainActivity,
                                        this@MainActivity.packageName + ".provider",
                                        outFile!!
                                    )
                                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
                                    intent.setDataAndType(uri, "video/*")
                                    intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    startActivity(intent)
                                } catch (e: Exception) {
                                    try {
                                        val uri = androidx.core.content.FileProvider.getUriForFile(
                                            this@MainActivity,
                                            this@MainActivity.packageName + ".provider",
                                            outFile!!
                                        )
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW)
                                        intent.setDataAndType(uri, "video/*")
                                        intent.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                        startActivity(intent)
                                    } catch (_: Exception) { /* ignore */ }
                                }
                            }
                        }
                        override fun onError(msg: String?, t: Throwable?) {
                            runOnUiThread {
                                android.widget.Toast.makeText(this@MainActivity, msg ?: "Failed", android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                )
            }
        }
        faceMosaicPickerLauncher = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            uri?.let { sel ->
                lifecycleScope.launch(Dispatchers.Default) {
                    val out = FaceMosaicVideoProcessor(this@MainActivity).process(sel, fps = 15, blockSize = 32) { /* progress */ }
                    launch(Dispatchers.Main) {
                        android.widget.Toast.makeText(this@MainActivity, if (out!=null) "Saved face-mosaic video" else "Failed", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        setContent {
            FinalProjectTheme {
                MainScreen(onViewPastRecords = { pickVideoAndProcessLluvia() }, onFaceDetect = { pickVideoAndFaceMosaic() })
            }
        }
    }
    

}

@Composable
fun MainScreen(onViewPastRecords: () -> Unit, onFaceDetect: () -> Unit) {
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var selectedRecord by remember { mutableStateOf<com.example.finalproject.Record?>(null) }
    
    Scaffold(
        bottomBar = {
            MainBottomNavigationBar(
                currentScreen = currentScreen,
                onScreenSelected = { currentScreen = it }
            )
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentScreen) {
                Screen.HOME -> RSVHomeScreen(onViewPastRecords = onViewPastRecords)
                Screen.ASSESSMENT -> AssessmentScreen(
                    onContinueToVideo = { currentScreen = Screen.VIDEO_RECORDING }
                )
                Screen.VIDEO_RECORDING -> VideoRecordingScreen(
                    onRetake = { currentScreen = Screen.ASSESSMENT },
                    onContinueToResults = { currentScreen = Screen.RESULTS }
                )
                Screen.RESULTS -> AssessmentResultsScreen()
                Screen.RECORDS -> RecordsScreen(onViewDetails = { r ->
                    selectedRecord = r
                    currentScreen = Screen.RECORD_DETAIL
                })
                Screen.RECORD_DETAIL -> RecordDetailScreen(record = selectedRecord, onBack = { currentScreen = Screen.RECORDS })
            }
        }
    }
}

@Composable
fun MainBottomNavigationBar(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit
) {
    NavigationBar(
        containerColor = BackgroundWhite,
        tonalElevation = 8.dp
    ) {
        NavigationBarItem(
            icon = {
                Icon(Icons.Default.Home, contentDescription = "Home")
            },
            label = { Text("Home") },
            selected = currentScreen == Screen.HOME,
            onClick = { onScreenSelected(Screen.HOME) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                unselectedIconColor = NavigationUnselected,
                unselectedTextColor = NavigationUnselected
            )
        )

        NavigationBarItem(
            icon = {
                Icon(Icons.Default.MedicalServices, contentDescription = "Assessment")
            },
            label = { Text("Assessment") },
            selected = currentScreen == Screen.ASSESSMENT,
            onClick = { onScreenSelected(Screen.ASSESSMENT) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                unselectedIconColor = NavigationUnselected,
                unselectedTextColor = NavigationUnselected
            )
        )

        

        NavigationBarItem(
            icon = {
                Icon(Icons.Default.Assessment, contentDescription = "Records")
            },
            label = { Text("Records") },
            selected = currentScreen == Screen.RECORDS,
            onClick = { onScreenSelected(Screen.RECORDS) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = PrimaryBlue,
                selectedTextColor = PrimaryBlue,
                unselectedIconColor = NavigationUnselected,
                unselectedTextColor = NavigationUnselected
            )
        )
    }
}

@Composable
fun FaceDetectionScreen(onPickVideo: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text(text = "Face Detection (Video)", style = androidx.compose.material3.MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Button(onClick = onPickVideo, modifier = Modifier.fillMaxWidth()) {
                Text("Pick Video and Apply Mosaic")
            }
            Spacer(Modifier.height(8.dp))
            Text(text = "使用 ML Kit 人脸检测，对选定视频中的人脸进行马赛克并保存到相册。")
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    FinalProjectTheme {
        Greeting("Android")
    }
}
 
