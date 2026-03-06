package com.example.maps

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import android.content.ContentValues
import android.graphics.Canvas
import android.graphics.Paint
import android.location.Geocoder
import android.view.MotionEvent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import coil.load
import com.example.maps.databinding.ActivityCameraBinding
import com.example.maps.extendtion.fixRotation
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale

class CameraActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCameraBinding
    private var imageCapture: ImageCapture? = null
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var lat = 0.0
    private var lng = 0.0

    private val requestPermissionCamera =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else Toast.makeText(
                this,
                "Cần cấp quyền camera",
                Toast.LENGTH_SHORT
            ).show()
        }

    private val requestPermissionLocation =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) getCurrentLocation() else Toast.makeText(
                this,
                "Bạn cần cấp quyền vị trí!",
                Toast.LENGTH_SHORT
            ).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCameraBinding.inflate(layoutInflater)
        setContentView(binding.root)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        checkCameraPermission()
        checkLocationPermission()

        startCamera()
        updateDateTime()
        enableDragOverlay()

        binding.captureButton.setOnClickListener { takePhoto() }
    }

    private fun checkCameraPermission() {
        if (hasPermission(Manifest.permission.CAMERA)) startCamera()
        else requestPermissionCamera.launch(Manifest.permission.CAMERA)
    }

    private fun checkLocationPermission() {
        if (hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)) getCurrentLocation()
        else requestPermissionLocation.launch(Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    private fun getCurrentLocation() {
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                lat = location.latitude
                lng = location.longitude
                binding.tvLat.text = "Vĩ độ: $lat"
                binding.tvLng.text = "Kinh độ: $lng"

                val geocoder = Geocoder(this, Locale.getDefault())
                val address = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull()?.getAddressLine(0)

                binding.tvLocation.text = address ?: "Không tìm được địa chỉ"

                updateMapMimi()
            } else {
                Toast.makeText(this, "Không lấy được vị trí", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateMapMimi() {
//        val zoom = 15
//        val size = "600x400"
//        val apiKey = "YOUR_API_KEY"
//
//        val url = "https://maps.googleapis.com/maps/api/staticmap?" +
//                "center=$lat,$lng&zoom=$zoom&size=$size&maptype=roadmap" +
//                "&markers=color:red%7Clabel:A%7C$lat,$lng" +
//                "&key=$apiKey"
//
//        val encodedUrl = Uri.encode(url, "@#&=*+-_.,:!?()/~'%")

        binding.ivMapMini.load("https://cdn.creazilla.com/cliparts/79330/map-location-clipart-xl.png") {
            crossfade(true)
            allowHardware(false)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun enableDragOverlay() {
        val overlay = binding.overlayLayout
        val preview = binding.previewView
        var dY = 0f

        overlay.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dY = v.y - event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val newY = (event.rawY + dY)
                        .coerceIn(preview.top.toFloat(), preview.bottom - v.height.toFloat())
                    v.y = newY
                    true
                }
                else -> false
            }
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().apply {
                surfaceProvider = binding.previewView.surfaceProvider
            }

            imageCapture = ImageCapture.Builder().build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (exc: Exception) {
                exc.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun updateDateTime() {
        val currentDate = Date()
        binding.tvDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(currentDate)
        binding.tvTime.text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(currentDate)
    }

    private fun takePhoto() {
        val imageCapture = imageCapture ?: return
        val file = createImageFile()
        val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    val savedUri = output.savedUri ?: return
                    var bitmap = MediaStore.Images.Media.getBitmap(contentResolver, savedUri)

                    bitmap = bitmap.fixRotation(savedUri, this@CameraActivity)

                    val merged = mergeOverlay(bitmap, binding.overlayLayout, binding.previewView)

                    saveBitmap(
                        this@CameraActivity,
                        merged,
                        "photo_${System.currentTimeMillis()}.jpg"
                    )
                    Toast.makeText(this@CameraActivity, "Đã lưu ảnh!", Toast.LENGTH_SHORT).show()
                }

                override fun onError(exc: ImageCaptureException) {
                    exc.printStackTrace()
                }
            }
        )
    }

    private fun createImageFile(): File {
        val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MyCameraApp").apply {
            if (!exists()) mkdirs()
        }
        return File(dir, "temp_${System.currentTimeMillis()}.jpg")
    }

    private fun mergeOverlay(photo: Bitmap, overlayView: View, previewView: PreviewView): Bitmap {
        val result = createBitmap(photo.width, photo.height)
        val canvas = Canvas(result).apply { drawBitmap(photo, 0f, 0f, null) }

        val scaleX = photo.width.toFloat() / previewView.width
        val scaleY = photo.height.toFloat() / previewView.height

        val loc = IntArray(2).also { overlayView.getLocationInWindow(it) }
        val previewLoc = IntArray(2).also { previewView.getLocationInWindow(it) }

        val overlayX = (loc[0] - previewLoc[0]) * scaleX
        val overlayY = (loc[1] - previewLoc[1]) * scaleY
        val overlayW = overlayView.width * scaleX
        val overlayH = overlayView.height * scaleY

        val overlayBitmap = createBitmap(overlayView.width, overlayView.height).apply {
            Canvas(this).also { overlayView.draw(it) }
        }

        val matrix = android.graphics.Matrix().apply {
            postScale(overlayW / overlayBitmap.width, overlayH / overlayBitmap.height)
            postTranslate(overlayX, overlayY)
        }

        canvas.drawBitmap(overlayBitmap, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        return result
    }

    private fun saveBitmap(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/MyCameraApp")
        }
        return context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            }
        }
    }
}
