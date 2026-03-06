package com.example.maps.c

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import com.example.maps.R

class OverlayView(context: Context) : View(context) {
    private val paint = Paint().apply {
        color = Color.RED
        textSize = 80f
        isAntiAlias = true
    }

    private val sticker = BitmapFactory.decodeResource(resources, R.drawable.ic_launcher_foreground)

    var dynamicText = "Hello Overlay"
    var offsetX = 100f
    var offsetY = 200f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // Vẽ text động
        canvas.drawText(dynamicText, offsetX, offsetY, paint)

        // Vẽ sticker
        sticker?.let {
            if (!it.isRecycled) {
                canvas.drawBitmap(it, 300f, 400f, null)
            }
        }

        // Nếu muốn animation, invalidate để redraw liên tục
        invalidate()
    }
}
