package com.example.maps.ad

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.view.Surface
import androidx.camera.view.PreviewView
import java.io.File
import java.io.FileOutputStream

class GLCameraEncoder(
    private val previewView: PreviewView,
    private val overlayView: android.view.View,
    private val outputStream: FileOutputStream
) {
    private var running = false
    private lateinit var codec: MediaCodec
    private lateinit var inputSurface: Surface
    private lateinit var renderThread: RenderThread

    fun start() {
        val format = MediaFormat.createVideoFormat("video/avc", 1080, 1920)
        format.setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
        format.setInteger(MediaFormat.KEY_FRAME_RATE, 30)
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        format.setInteger(
            MediaFormat.KEY_COLOR_FORMAT,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
        )

        codec = MediaCodec.createEncoderByType("video/avc")
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = codec.createInputSurface()
        codec.start()

        renderThread = RenderThread(codec, inputSurface, previewView, overlayView, outputStream)
        renderThread.start()

        running = true
    }

    fun stop() {
        running = false
        renderThread.stopRendering()
        codec.stop()
        codec.release()
    }
}


