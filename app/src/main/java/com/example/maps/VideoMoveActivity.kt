package com.example.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.maps.databinding.ActivityVideoMoveBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VideoMoveActivity : AppCompatActivity() {

    // Sử dụng View Binding
    private lateinit var binding: ActivityVideoMoveBinding

    // Biến để quản lý Coroutine Job cho việc cập nhật overlay
    private var overlayUpdateJob: Job? = null

    // Danh sách quyền cần thiết
    private val REQUIRED_PERMISSIONS = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.ACCESS_FINE_LOCATION
    )
    private val REQUEST_CODE_PERMISSIONS = 10

    private var videoCapture: androidx.camera.video.VideoCapture<androidx.camera.video.Recorder>? = null
    private var recording: androidx.camera.video.Recording? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Khởi tạo View Binding
        binding = ActivityVideoMoveBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.container)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Kiểm tra và yêu cầu quyền
        if (allPermissionsGranted()) {
            startCamera() // Bắt đầu camera nếu đã có quyền
        } else {
            ActivityCompat.requestPermissions(
                this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS
            )
        }

        // Thiết lập sự kiện cho nút (bạn có thể triển khai logic quay/dừng video tại đây)
        binding.btnStart.setOnClickListener {
            Toast.makeText(this, "Bắt đầu quay video...", Toast.LENGTH_SHORT).show()
        }
        binding.btnStop.setOnClickListener {
            Toast.makeText(this, "Dừng quay video...", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Bắt đầu cấu hình CameraX và liên kết Preview
     */
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            // 1. Khởi tạo Preview

            val preview = Preview.Builder()
                .build()
                .also { it.setSurfaceProvider(binding.previewView.surfaceProvider) }

            // 2. Khởi tạo VideoCapture Use Case
            val recorder = androidx.camera.video.Recorder.Builder()
                .setQualitySelector(androidx.camera.video.QualitySelector.from(androidx.camera.video.Quality.HD))
                .build()
            videoCapture = androidx.camera.video.VideoCapture.withOutput(recorder)


            val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

            try {
                cameraProvider.unbindAll()

                // 3. Liên kết tất cả các Use Case
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    videoCapture // Thêm VideoCapture vào đây
                )
                startOverlayUpdate()

            } catch(exc: Exception) {
                Toast.makeText(this, "Lỗi khi bắt đầu Camera: ${exc.message}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @SuppressLint("MissingPermission")
    private fun startRecording() {
        val localVideoCapture = videoCapture ?: return

        // Tạo file output
        val name = SimpleDateFormat("yyyy-MM-dd-HH-mm-ss-SSS", Locale.US)
            .format(System.currentTimeMillis())
        val contentValues = android.content.ContentValues().apply {
            put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(android.provider.MediaStore.Video.Media.RELATIVE_PATH, "Movies/CameraX-Videos")
        }

        val mediaStoreOutput = androidx.camera.video.MediaStoreOutputOptions.Builder(
            contentResolver,
            android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
            .setContentValues(contentValues)
            .build()

        // Bắt đầu ghi
        recording = localVideoCapture.output
            .prepareRecording(this, mediaStoreOutput)
            .withAudioEnabled()
            .start(ContextCompat.getMainExecutor(this)) { recordEvent ->
                when(recordEvent) {
                    is androidx.camera.video.VideoRecordEvent.Start -> {
                        Toast.makeText(this, "Đang quay...", Toast.LENGTH_SHORT).show()
                    }
                    is androidx.camera.video.VideoRecordEvent.Finalize -> {
                        Toast.makeText(this, "Video đã lưu: ${recordEvent.outputResults.outputUri}", Toast.LENGTH_LONG).show()
                        binding.btnStart.isEnabled = true
                    }
                    // Thêm các event khác (Progress, Status, Pause, Resume)
                }
            }
        binding.btnStart.isEnabled = false // Vô hiệu hóa nút Start
    }

    private fun stopRecording() {
        val localRecording = recording ?: return
        localRecording.stop()
        recording = null
    }

    /**
     * Coroutine Job để cập nhật TextView overlay định kỳ
     */
    private fun startOverlayUpdate() {
        // Hủy job cũ nếu có
        overlayUpdateJob?.cancel()

        // Khởi tạo Job mới trong scope của Activity
        overlayUpdateJob = lifecycleScope.launch {
            while (true) {
                // 1. Lấy dữ liệu thời gian hiện tại
                val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                val timeString = sdf.format(Date())

                // 2. Mô phỏng trạng thái GPS
                // Trong thực tế, bạn sẽ nhận dữ liệu từ LocationListener
                val gpsStatus = getMockGpsStatus()

                // 3. Cập nhật TextView trong overlayContainer
                binding.tvOverlay.text = "$timeString | $gpsStatus"

                // 4. Chờ 1 giây trước khi cập nhật lại
                delay(1000)
            }
        }
    }

    /**
     * Hàm mô phỏng trạng thái GPS (ví dụ)
     */
    private fun getMockGpsStatus(): String {
        // Logic thực tế sẽ gọi dịch vụ GPS
        return if (System.currentTimeMillis() % 10000 > 5000) {
            "GPS Lock (Accuracy: 5m)"
        } else {
            "Waiting GPS..."
        }
    }

    //region Xử lý Quyền (Permissions)

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults:
        IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "Cần cấp đầy đủ quyền để sử dụng ứng dụng.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }

    fun createBitmapFromView(view: View): Bitmap {
        view.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.layout(0, 0, view.width, view.height)
        view.draw(canvas)
        return bitmap
    }

    //endregion

    override fun onDestroy() {
        super.onDestroy()
        // Đảm bảo Job cập nhật overlay được hủy khi Activity bị hủy
        overlayUpdateJob?.cancel()
    }
}
