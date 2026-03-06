package com.example.maps

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.opengl.GLES20
import android.opengl.GLUtils

class OverlayDrawer {

    private var textureId = -1
    private var bitmap: Bitmap? = null

    fun draw(text: String) {
        if (bitmap == null) {
            bitmap = Bitmap.createBitmap(512, 128, Bitmap.Config.ARGB_8888)
        }
        val canvas = Canvas(bitmap!!)
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val paint = Paint().apply {
            color = Color.RED
            textSize = 50f
            isAntiAlias = true
        }
        canvas.drawText(text, 20f, 70f, paint)

        if (textureId == -1) {
            val textures = IntArray(1)
            GLES20.glGenTextures(1, textures, 0)
            textureId = textures[0]
        }

        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
    }
}

