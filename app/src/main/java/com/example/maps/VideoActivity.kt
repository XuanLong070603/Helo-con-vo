package com.example.maps

import android.Manifest
import android.annotation.SuppressLint
import android.media.MediaRecorder
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.maps.ad.VideoEncoder
import com.example.maps.ad.toBitmap
import java.io.File
import java.util.concurrent.Executors

class VideoActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var overlayLayout: FrameLayout
    private var encoder: VideoEncoder? = null
    private var isRecording = false

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video)

        previewView = findViewById(R.id.glSurfaceView)
        overlayLayout = findViewById(R.id.overlayLayout)

        startCamera()

        Handler(Looper.getMainLooper()).postDelayed({
            startRecording()
        }, 2000)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
            preview.setSurfaceProvider(previewView.surfaceProvider)

            // ImageAnalysis để lấy frame
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(Executors.newSingleThreadExecutor()) { image ->
                if (isRecording) {
                    val bitmap = image.toBitmap()
                    val overlay = overlayLayout.toBitmap()
                    encoder?.encodeFrame(bitmap, overlay)
                }
                image.close()
            }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startRecording() {
        if (isRecording) return
        isRecording = true

        val file = File(getExternalFilesDir(null), "demo_overlay.mp4")
        encoder = VideoEncoder(file, previewView.width, previewView.height)
        encoder?.start()
    }

    override fun onDestroy() {
        super.onDestroy()
        encoder?.stop()
    }
}

