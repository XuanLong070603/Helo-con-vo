package com.example.maps

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        findViewById<Button>(R.id.button).setOnClickListener { startActivity(Intent(this,
            VideoActivity::class.java)) }
        findViewById<Button>(R.id.button2).setOnClickListener { startActivity(Intent(this, GlobeActivity::class.java)) }
        findViewById<Button>(R.id.button4).setOnClickListener { startActivity(Intent(this, CameraActivity::class.java)) }
        findViewById<Button>(R.id.button5).setOnClickListener { startActivity(Intent(this,
            Camera360Activity::class.java)) }
        findViewById<Button>(R.id.button6).setOnClickListener { startActivity(Intent(this,
            VideoMoveActivity::class.java)) }
    }
}
