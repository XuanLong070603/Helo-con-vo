package com.example.maps.ad

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.view.View
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import java.io.File
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class VideoEncoder(
    private val outputFile: File,
    private val width: Int,
    private val height: Int
) {
    private var codec: MediaCodec? = null
    private var muxer: MediaMuxer? = null
    private var trackIndex = -1
    private var started = false

    fun start() {
        val format = MediaFormat.createVideoFormat("video/avc", width, height)
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
        format.setInteger(MediaFormat.KEY_BIT_RATE, 5_000_000)
        format.setInteger(MediaFormat.KEY_FRAME_RATE, 30)
        format.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)

        codec = MediaCodec.createEncoderByType("video/avc")
        codec?.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)

        val inputSurface = codec!!.createInputSurface()
        codec!!.start()

        muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        // Thread để đọc dữ liệu encode
        Thread {
            val bufferInfo = MediaCodec.BufferInfo()
            while (true) {
                val outIndex = codec!!.dequeueOutputBuffer(bufferInfo, 10000)
                if (outIndex >= 0) {
                    val encodedData = codec!!.getOutputBuffer(outIndex) ?: continue
                    if (bufferInfo.size != 0) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        if (!started) {
                            trackIndex = muxer!!.addTrack(codec!!.outputFormat)
                            muxer!!.start()
                            started = true
                        }
                        muxer!!.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    codec!!.releaseOutputBuffer(outIndex, false)
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (started) throw RuntimeException("format changed twice")
                    trackIndex = muxer!!.addTrack(codec!!.outputFormat)
                    muxer!!.start()
                    started = true
                }
            }
        }.start()
    }

    fun encodeFrame(cam: Bitmap, overlay: Bitmap) {
        val merged = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(merged)
        canvas.drawBitmap(cam, 0f, 0f, null)
        canvas.drawBitmap(overlay, 0f, 0f, null)

        // vẽ merged vào inputSurface
        val surface = codec!!.createInputSurface()
        val surfCanvas = surface.lockCanvas(null)
        surfCanvas.drawBitmap(merged, 0f, 0f, null)
        surface.unlockCanvasAndPost(surfCanvas)
    }

    fun stop() {
        codec?.stop()
        codec?.release()
        muxer?.stop()
        muxer?.release()
    }
}
