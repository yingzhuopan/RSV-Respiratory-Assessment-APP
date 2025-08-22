# RSV Assessment (Mobile Respiratory Evaluation)

A mobile respiratory evaluation app for clinical scenarios. It supports on‑device video processing, instance segmentation, motion‑based respiratory analysis (curve + BR), and a privacy‑friendly preview workflow.

## Key Features (What)
- Capture & processing: full‑screen recording of abdomen/chest → CPU/TFLite preprocessing → GPU/Lluvia post‑processing
- Analysis & visualization: Full Report generates motion‑intensity line chart with peak markers and BR (breaths/min)
- History & details: Past Records with search/filter; detail page includes Vital Signs, Symptoms & Findings, Diagnosis, Treatment, Follow‑up, and Recorded Media
- Privacy: face mosaic runs in background for preview only; analysis pipeline always uses the original video

## Interaction Flow (How)
1) Home → Assessment: enter patient info, Continue
2) Assessment → Video Recording: record full‑screen; save original URI (lastRecordedVideoUri) when finished
   - Background face mosaic updates preview only; does not affect processing
3) Tap Process: CPU/TFLite → GPU/Lluvia; on success write lastProcessedVideoUri (for Results playback/analysis)
4) Results:
   - Play processed video; tap to enlarge
   - Tap Full Report: compute curve + peaks + BR in background; show in a dialog (white background, peak markers, BR label)
5) Past Records: view history; open Record Detail for a complete card set of a single assessment

## Tech Stack & Rationale
- UI/Interaction: Jetpack Compose + Material3; Media3 ExoPlayer (preview/enlarge); Mermaid for diagrams
- Video decoding: MediaExtractor/MediaCodec per‑frame decode; YuvToRgbConverter for color space
- Inference & acceleration:
  - TensorFlow Lite (YOLOv8‑seg TFLite) instance segmentation (mask reconstruction, NMS, single‑object keep)
  - TFLite GPU Delegate (conditionally enabled per device)
  - Lluvia (GPU image processing) chained after CPU stage
- Signal analysis (Full Report):
  - Frame‑wise luminance diff → EMA smoothing → sliding‑window normalization → gain/gamma → 0–1 curve
  - Simple peak detection (dynamic threshold + min peak distance); BR = peaks × 60 / total seconds
  - Custom Bitmap chart (axes/grid/peaks/BR label)
- Privacy: ML Kit Face Detection + custom mosaic for preview URI only; processing uses the original URI
- State & concurrency: lightweight `RecordingRepository` for URIs; Kotlin coroutines for Default/Main switching

## Important Files (Where)
```
app/src/main/java/com/example/finalproject/
├── MainActivity.kt                  # Top‑level navigation & routing
├── RSVHomeScreen.kt                 # Home & entry points
├── VideoRecordingScreen.kt          # Recording, preview, CPU/GPU processing, navigation
├── AssessmentResultsScreen.kt       # Results page, Full Report dialog
├── utils/
│   ├── MotionAnalysis.kt            # Curve computation, peak detection, chart rendering
│   ├── RecordingRepository.kt       # Global URI state (recorded/processed/cpu/gpu)
│   ├── FaceMosaicVideoProcessor.kt  # Face mosaic (ML Kit)
│   ├── VideoProcessor.kt            # CPU preprocessing
│   ├── VideoSaver.kt                # Bitmap sequence → mp4
│   └── YuvToRgbConverter.kt         # Color space conversion
└── ml/
    └── InstanceSegmentation.kt      # YOLOv8‑seg TFLite inference, masks, NMS
```

## Requirements
- Android Studio 2023.1+ (Hedgehog or newer)
- Android SDK 24+
- Kotlin 1.9+

## Build & Run
1. Clone and open in Android Studio
2. Sync Gradle
3. Run on device/emulator (physical device recommended)

## Configuration
- `Constants.kt`
  - `TFLITE_USE_GPU`: enable/disable TFLite GPU delegate
  - `TFLITE_CPU_THREADS`: CPU threads
  - `LABELS_PATH`: label file when model lacks metadata
- `utils/FaceMosaicVideoProcessor`:
  - `fps` (default 15): output fps for mosaic video
  - `blockSize` (default 32): mosaic block size

## Diagrams (Mermaid sources)
Located under `docs/diagrams/`:
- `app_flow.mmd`: app‑level navigation/data flow
- `video_sequence.mmd`: video processing sequence
- `full_report_flow.mmd`: Full Report internals
- `video_post_recording.mmd`: flow after video recording

Export example:
```
npx @mermaid-js/mermaid-cli -i docs/diagrams/app_flow.mmd -o app_flow.svg
```

## Notes & Next
- Current model: YOLOv8‑seg (TFLite). Sub‑variant (n/s/m/l/x) depends on the provided file
- Potential improvements: ROI‑based curves / band‑pass filtering / frequency‑domain peak picking / multi‑model comparison / PDF report export

