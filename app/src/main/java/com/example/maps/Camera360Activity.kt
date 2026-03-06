package com.example.maps

import android.os.Bundle
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.panoramagl.PLImage
import com.panoramagl.PLManager
import com.panoramagl.PLSphericalPanorama
import com.panoramagl.utils.PLUtils

class Camera360Activity : AppCompatActivity() {

    private lateinit var plManager: PLManager


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val rootView = layoutInflater.inflate(R.layout.activity_camera360, null) as ViewGroup
        setContentView(rootView)

        plManager = PLManager(this)
        plManager.setContentView(findViewById<ViewGroup>(R.id.frameLayout))
        plManager.onCreate()

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val panorama = PLSphericalPanorama()
        panorama.camera.lookAt(30.0f, 90.0f) // Góc nhìn ban đầu

        // Load ảnh 360 (đặt file trong res/raw)
        val bitmap = PLUtils.getBitmap(this, R.drawable.img)
        panorama.setImage(PLImage(bitmap, false))

        // Gán vào PLManager
        plManager.panorama = panorama
    }

    override fun onResume() {
        super.onResume()
        plManager.onResume()
    }

    override fun onPause() {
        plManager.onPause()
        super.onPause()
    }

    override fun onDestroy() {
        plManager.onDestroy()
        super.onDestroy()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        return plManager.onTouchEvent(event)
    }
}
