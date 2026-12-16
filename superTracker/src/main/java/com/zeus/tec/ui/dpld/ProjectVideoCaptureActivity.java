package com.zeus.tec.ui.dpld;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.FileOutputOptions;
import androidx.camera.video.Quality;
import androidx.camera.video.QualitySelector;
import androidx.camera.video.Recorder;
import androidx.camera.video.Recording;
import androidx.camera.video.VideoCapture;
import androidx.camera.video.VideoRecordEvent;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.blankj.utilcode.util.FileUtils;
import com.blankj.utilcode.util.PathUtils;
import com.blankj.utilcode.util.ToastUtils;
import com.google.common.util.concurrent.ListenableFuture;
import com.zeus.tec.R;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public final class ProjectVideoCaptureActivity extends AppCompatActivity {
    public static final String EXTRA_VIDEO_PATH = "project_video_path";
    public static final String EXTRA_DURATION_MS = "project_video_duration_ms";

    private static final String TAG = "ProjectVideoCapture";
    private static final long MIN_DURATION_MS = 5000;
    // 留少量尾帧余量，最终仍以保存后的 MP4 时长为准。
    private static final long AUTO_STOP_MS = 5200;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable recordingTimeout = () -> stopRecording(true);
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    openPermissionSettings = !granted
                            && !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA);
                }
                if (granted) {
                    bindCamera();
                } else {
                    showPermissionState();
                }
            });

    private PreviewView previewView;
    private TextView status;
    private ProgressBar progress;
    private Button recordButton;
    private VideoCapture<Recorder> videoCapture;
    private Recording recording;
    private boolean binding;
    private boolean openPermissionSettings;
    private boolean busy;
    private boolean stopRequested;
    private boolean discardRecording;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_project_video_capture);

        previewView = findViewById(R.id.projectVideoPreview);
        status = findViewById(R.id.projectVideoStatus);
        progress = findViewById(R.id.projectVideoProgress);
        recordButton = findViewById(R.id.projectVideoRecord);
        recordButton.setOnClickListener(view -> onRecordButton());
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.projectVideoRoot),
                (view, insets) -> {
                    Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return insets;
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!busy && videoCapture == null) {
            if (hasCameraPermission()) {
                bindCamera();
            } else {
                showPermissionState();
            }
        }
    }

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void showPermissionState() {
        status.setText(R.string.project_video_permission_message);
        recordButton.setText(openPermissionSettings
                ? R.string.project_video_settings : R.string.project_video_permission);
        recordButton.setEnabled(true);
    }

    private void onRecordButton() {
        if (busy || binding) {
            return;
        }
        if (!hasCameraPermission()) {
            if (openPermissionSettings) {
                Intent settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null));
                startActivity(settings);
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA);
            }
            return;
        }
        if (videoCapture == null) {
            bindCamera();
            return;
        }
        startRecording();
    }

    private void bindCamera() {
        if (binding || videoCapture != null) {
            return;
        }
        binding = true;
        recordButton.setEnabled(false);
        status.setText(R.string.project_video_camera_opening);
        ListenableFuture<ProcessCameraProvider> providerFuture =
                ProcessCameraProvider.getInstance(this);
        providerFuture.addListener(() -> {
            binding = false;
            if (isDestroyed() || isFinishing()) {
                return;
            }
            try {
                ProcessCameraProvider provider = providerFuture.get();
                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                Recorder recorder = new Recorder.Builder()
                        .setQualitySelector(QualitySelector.fromOrderedList(
                                Arrays.asList(Quality.HD, Quality.SD, Quality.LOWEST)))
                        .build();
                VideoCapture<Recorder> capture = VideoCapture.withOutput(recorder);

                provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture);
                videoCapture = capture;
                setReady(R.string.project_video_aim);
            } catch (Exception error) {
                Log.w(TAG, "Camera initialization failed", error);
                status.setText(R.string.project_video_camera_failed);
                recordButton.setText(R.string.project_video_retry_camera);
                recordButton.setEnabled(true);
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void startRecording() {
        File output;
        try {
            File folder = new File(PathUtils.getExternalAppFilesPath()+ File.separator+ "picData" );
            if (!folder.isDirectory() && !folder.mkdirs() && !folder.isDirectory()) {
                throw new IOException("Cannot create video draft directory");
            }
            if (FileUtils.isFileExists(folder.getPath()+File.separator+ "tmpVideo.mp4")){
                FileUtils.delete(folder.getPath()+File.separator+ "tmpVideo.mp4");
            }
            output =new  File(folder.getPath()+File.separator+ "tmpVideo.mp4");
        } catch (IOException error) {
            Log.w(TAG, "Cannot create output file", error);
            setReady(R.string.project_video_failed);
            return;
        }

        busy = true;
        stopRequested = false;
        discardRecording = false;
        recordButton.setEnabled(false);
        progress.setProgress(0);
        status.setText(R.string.project_video_starting);
        try {
            FileOutputOptions options = new FileOutputOptions.Builder(output).build();
            recording = videoCapture.getOutput().prepareRecording(this, options)
                    .start(ContextCompat.getMainExecutor(this), event -> onVideoEvent(event, output));
            handler.postDelayed(recordingTimeout, 15_000);
        } catch (RuntimeException error) {
            Log.w(TAG, "Cannot start recording", error);
            deleteDraft(output);
            setReady(R.string.project_video_failed);
        }
    }

    private void onVideoEvent(VideoRecordEvent event, File output) {
        if (event instanceof VideoRecordEvent.Finalize) {
            handler.removeCallbacks(recordingTimeout);
            recording = null;
            VideoRecordEvent.Finalize result = (VideoRecordEvent.Finalize) event;
            if (discardRecording || result.hasError() || isFinishing() || isDestroyed()) {
                if (result.hasError() && !discardRecording) {
                    Log.w(TAG, "Video finalize error " + result.getError(), result.getCause());
                }
                deleteDraft(output);
                if (!isFinishing() && !isDestroyed()) {
                    setReady(R.string.project_video_failed);
                }
                return;
            }

            // 文件解析放到后台，退出本页时仍会丢弃未交付的文件。
            status.setText(R.string.project_video_saving);
            new Thread(() -> {
                long durationMs = readVideoDurationMs(output);
                handler.post(() -> finishIfValid(output, durationMs));
            }, "project-video-metadata").start();
            return;
        }

        if (!stopRequested && !discardRecording
                && (event instanceof VideoRecordEvent.Start
                    || event instanceof VideoRecordEvent.Status)) {
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(
                    event.getRecordingStats().getRecordedDurationNanos());
            int progressMs = (int) Math.min(elapsedMs, MIN_DURATION_MS);
            progress.setProgress(progressMs);
            status.setText(getString(R.string.project_video_elapsed, progressMs / 1000.0));
            if (elapsedMs >= AUTO_STOP_MS) {
                status.setText(R.string.project_video_saving);
                stopRecording(false);
            }
        }
    }

    private void stopRecording(boolean discard) {
        discardRecording |= discard;
        if (recording != null && !stopRequested) {
            stopRequested = true;
            recording.stop();
        }
    }

    private void finishIfValid(File output, long durationMs) {
        if (discardRecording || isFinishing() || isDestroyed() || durationMs < MIN_DURATION_MS) {
            deleteDraft(output);
            if (!isFinishing() && !isDestroyed()) {
                setReady(discardRecording ? R.string.project_video_failed : R.string.project_video_invalid);
            }
            return;
        }

       // ToastUtils.s("现场视频录制完成！");
        busy = false;
        setResult(RESULT_OK, new Intent()
                .putExtra(EXTRA_VIDEO_PATH, output.getAbsolutePath())
                .putExtra(EXTRA_DURATION_MS, durationMs));
        finish();
    }

    private void setReady(int statusResId) {
        busy = false;
        progress.setProgress(0);
        status.setText(statusResId);
        recordButton.setText(R.string.project_video_record);
        recordButton.setEnabled(true);
    }

    private static long readVideoDurationMs(File video) {
        try {
            if (video.length() == 0) {
                return -1;
            }
            MediaMetadataRetriever retriever = new MediaMetadataRetriever();
            try {
                retriever.setDataSource(video.getAbsolutePath());
                String hasVideo = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO);
                String duration = retriever.extractMetadata(
                        MediaMetadataRetriever.METADATA_KEY_DURATION);
                return "yes".equalsIgnoreCase(hasVideo) && duration != null
                        ? Long.parseLong(duration) : -1;
            } finally {
                retriever.release();
            }
        } catch (Exception error) {
            Log.w(TAG, "Cannot read output video", error);
            return -1;
        }
    }

    private static void deleteDraft(File output) {
        if (output.exists() && !output.delete()) {
            Log.w(TAG, "Cannot delete the incomplete video draft");
        }
    }

    @Override
    protected void onStop() {
        if (busy) {
            stopRecording(true);
        }
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(recordingTimeout);
        super.onDestroy();
    }
}
