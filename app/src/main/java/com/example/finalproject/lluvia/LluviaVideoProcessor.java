package com.example.finalproject.lluvia;

import android.app.Activity;
import android.content.Context;
import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaMuxer;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.graphics.SurfaceTexture;

import com.google.mediapipe.components.ExternalTextureConverter;
import com.google.mediapipe.components.FrameProcessor;
import com.google.mediapipe.framework.AndroidAssetUtil;
import com.google.mediapipe.glutil.EglManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 基于 lluvia 实时图的离线视频处理（GPU 首选）。
 * 流程：MediaPlayer -> OES SurfaceTexture -> ExternalTextureConverter -> FrameProcessor(flowfilter) -> Encoder Surface(MediaCodec H264) -> MediaMuxer
 * 仅处理视频轨（无音频）。
 */
public class LluviaVideoProcessor {
  public interface Callback {
    void onStatus(String s);
    void onProgress(int percent);
    void onCompleted(File outFile);
    void onError(String msg, Throwable t);
  }

  public static class Options {
    public int targetBitrate = 4_000_000;
    public int targetFps = 30;
  }

  static {
    try { System.loadLibrary("mediapipe_jni"); } catch (Throwable ignore) {}
    try { System.loadLibrary("opencv_java3"); } catch (Throwable ignore) {}
  }

  private Thread worker;
  private final AtomicBoolean cancelled = new AtomicBoolean(false);

  public void processAsync(Activity activity, Uri input, Options opts, Callback cb) {
    if (activity == null || activity.isFinishing()) {
      if (cb != null) cb.onError("Activity unavailable", null);
      return;
    }
    cancelled.set(false);
    worker = new Thread(() -> {
      try {
        if (cb != null) cb.onStatus("Copying input...");
        File src = copyToFiles(activity, input, "lluvia_input.mp4");
        if (src == null) { if (cb != null) cb.onError("Copy input failed", null); return; }
        File out = new File(activity.getFilesDir(), "lluvia_output.mp4");
        File res = processGpu(activity, src, out, opts, cb);
        if (cancelled.get()) { if (cb != null) cb.onError("Cancelled", null); return; }
        if (res != null && res.exists()) { if (cb != null) cb.onCompleted(res); }
        else { if (cb != null) cb.onError("Processing failed", null); }
      } catch (Throwable t) {
        if (cb != null) cb.onError("Crash: " + t.getMessage(), t);
      }
    }, "lluvia-video-processor");
    worker.start();
  }

  public void cancel() { cancelled.set(true); try { if (worker != null) worker.join(1000); } catch (InterruptedException ignore) {} }

  private File processGpu(Activity activity, File inputFile, File outputFile, Options options, Callback cb) {
    try {
      AndroidAssetUtil.initializeNativeAssetManager(activity);
    } catch (Throwable ignore) {}

    final AtomicReference<EglManager> eglRef = new AtomicReference<>();
    final AtomicReference<FrameProcessor> procRef = new AtomicReference<>();
    try {
      eglRef.set(new EglManager(null));
      procRef.set(new FrameProcessor(activity, eglRef.get().getNativeContext(),
              "flowfilter.binarypb", "input_stream", "output_stream"));
      procRef.get().getVideoSurfaceOutput().setFlipY(true);
    } catch (Throwable t) {
      if (cb != null) cb.onError("MediaPipe init failed: " + t.getMessage(), t);
      return null;
    }

    final AtomicReference<MediaPlayer> playerRef = new AtomicReference<>();
    final AtomicReference<ExternalTextureConverter> convRef = new AtomicReference<>();
    final AtomicReference<SurfaceTexture> decodeTexRef = new AtomicReference<>();
    final AtomicReference<Surface> decodeSurfaceRef = new AtomicReference<>();
    final AtomicReference<Surface> encoderInputSurfaceRef = new AtomicReference<>();
    final AtomicInteger vwRef = new AtomicInteger(0);
    final AtomicInteger vhRef = new AtomicInteger(0);
    final AtomicReference<Long> durationUsRef = new AtomicReference<>(-1L);
    final CountDownLatch uiLatch = new CountDownLatch(1);
    final AtomicBoolean playbackCompleted = new AtomicBoolean(false);

    activity.runOnUiThread(() -> {
      try {
        MediaPlayer mp = new MediaPlayer();
        mp.setDataSource(inputFile.getAbsolutePath());
        mp.setOnCompletionListener(m -> playbackCompleted.set(true));
        mp.prepare();
        int vw = mp.getVideoWidth(); int vh = mp.getVideoHeight();
        if ((vw & 1) == 1) vw -= 1; if ((vh & 1) == 1) vh -= 1;
        if (cb != null) cb.onStatus("Video size=" + vw + "x" + vh);
        vwRef.set(vw); vhRef.set(vh); playerRef.set(mp);
        try { durationUsRef.set((long) Math.max(0, mp.getDuration()) * 1000L); } catch (Throwable ignore) { durationUsRef.set(-1L); }

        ExternalTextureConverter converter = new ExternalTextureConverter(eglRef.get().getContext());
        converter.setFlipY(true);
        converter.setConsumer(procRef.get());
        SurfaceTexture decodeTex = new SurfaceTexture(false);
        decodeTex.setDefaultBufferSize(vw, vh);
        Surface decodeSurface = new Surface(decodeTex);
        converter.setSurfaceTextureAndAttachToGLContext(decodeTex, vw, vh);
        convRef.set(converter);
        decodeTexRef.set(decodeTex);
        decodeSurfaceRef.set(decodeSurface);
      } catch (Throwable t) { if (cb != null) cb.onStatus("UI init failed: " + t.getMessage()); }
      finally { uiLatch.countDown(); }
    });
    try { uiLatch.await(); } catch (InterruptedException ignore) {}
    if (playerRef.get() == null) return null;

    MediaCodec encoder = null; MediaMuxer muxer = null;
    int trackIndex = -1; boolean muxerStarted = false; boolean signaledEOS = false;
    try {
      if (cb != null) cb.onStatus("Encoder init...");
      MediaFormat encFmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, vwRef.get(), vhRef.get());
      encFmt.setInteger(MediaFormat.KEY_BIT_RATE, options != null ? options.targetBitrate : 4_000_000);
      encFmt.setInteger(MediaFormat.KEY_FRAME_RATE, options != null ? options.targetFps : 30);
      encFmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
      encFmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, android.media.MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
      encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
      encoder.configure(encFmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
      Surface encInput = encoder.createInputSurface();
      encoderInputSurfaceRef.set(encInput);
      encoder.start();

      CountDownLatch bindOut = new CountDownLatch(1);
      activity.runOnUiThread(() -> { try { procRef.get().getVideoSurfaceOutput().setSurface(encoderInputSurfaceRef.get()); } finally { bindOut.countDown(); } });
      bindOut.await();

      CountDownLatch startLatch = new CountDownLatch(1);
      activity.runOnUiThread(() -> { try { MediaPlayer mp = playerRef.get(); mp.setSurface(decodeSurfaceRef.get()); mp.start(); } finally { startLatch.countDown(); } });
      startLatch.await();

      if (cb != null) cb.onStatus("Encoding...");
      MediaCodec.BufferInfo bufferInfo = new MediaCodec.BufferInfo();
      long totalUs = durationUsRef.get() != null ? durationUsRef.get() : -1L;
      int lastProgress = -1;
      while (true) {
        if (cancelled.get()) { try { playerRef.get().stop(); } catch (Throwable ignore) {} try { encoder.signalEndOfInputStream(); } catch (Throwable ignore) {} break; }
        int outId = encoder.dequeueOutputBuffer(bufferInfo, 10_000);
        if (outId == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
          if (muxerStarted) return null;
          MediaFormat newFmt = encoder.getOutputFormat();
          muxer = new MediaMuxer(outputFile.getAbsolutePath(), MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
          trackIndex = muxer.addTrack(newFmt); muxer.start(); muxerStarted = true;
        } else if (outId >= 0) {
          java.nio.ByteBuffer outBuf = encoder.getOutputBuffer(outId);
          if (outBuf != null && bufferInfo.size > 0 && muxerStarted) {
            outBuf.position(bufferInfo.offset); outBuf.limit(bufferInfo.offset + bufferInfo.size);
            muxer.writeSampleData(trackIndex, outBuf, bufferInfo);
          }
          // Progress by presentation timestamp if duration known
          if (cb != null && totalUs > 0 && bufferInfo.presentationTimeUs >= 0) {
            int p = (int) Math.max(0, Math.min(99, (bufferInfo.presentationTimeUs * 100L) / totalUs));
            if (p != lastProgress) { lastProgress = p; try { cb.onProgress(p); } catch (Throwable ignore) {} }
          }
          encoder.releaseOutputBuffer(outId, false);
          if ((bufferInfo.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
        }
        if (playbackCompleted.get() && !signaledEOS) { try { encoder.signalEndOfInputStream(); } catch (Throwable ignore) {} signaledEOS = true; }
      }
      if (cb != null) { try { cb.onProgress(100); } catch (Throwable ignore) {} }
      return outputFile;
    } catch (Throwable t) {
      if (cb != null) cb.onError("GPU pipeline failed: " + t.getMessage(), t);
      return null;
    } finally {
      try { if (playerRef.get() != null) playerRef.get().release(); } catch (Exception ignore) {}
      try { if (decodeSurfaceRef.get() != null) decodeSurfaceRef.get().release(); } catch (Exception ignore) {}
      try { if (decodeTexRef.get() != null) decodeTexRef.get().release(); } catch (Exception ignore) {}
      try { if (convRef.get() != null) activity.runOnUiThread(convRef.get()::close); } catch (Exception ignore) {}
      try { if (encoderInputSurfaceRef.get() != null) encoderInputSurfaceRef.get().release(); } catch (Exception ignore) {}
      try { if (encoder != null) { try { encoder.stop(); } catch (Exception ignore) {} encoder.release(); } } catch (Exception ignore) {}
      try { if (muxer != null) { try { muxer.stop(); } catch (Exception ignore) {} muxer.release(); } } catch (Exception ignore) {}
      try { if (procRef.get() != null) activity.runOnUiThread(() -> { try { procRef.get().getVideoSurfaceOutput().setSurface(null); } catch (Exception ignore) {} }); } catch (Exception ignore) {}
    }
  }

  private static File copyToFiles(Context ctx, Uri src, String name) {
    try {
      File out = new File(ctx.getFilesDir(), name);
      InputStream is = ctx.getContentResolver().openInputStream(src);
      if (is == null) return null;
      OutputStream os = new FileOutputStream(out);
      byte[] buf = new byte[4096]; int r;
      while ((r = is.read(buf)) != -1) os.write(buf, 0, r);
      is.close(); os.close();
      return out;
    } catch (Throwable t) { return null; }
  }
}


