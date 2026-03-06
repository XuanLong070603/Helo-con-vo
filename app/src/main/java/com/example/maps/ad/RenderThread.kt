package com.example.maps.ad

import android.graphics.Bitmap
import android.graphics.Canvas
import android.media.MediaCodec
import android.media.MediaMuxer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import androidx.annotation.RequiresApi
import androidx.camera.view.PreviewView
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch

class RenderThread(
    private val codec: MediaCodec,
    private val inputSurface: Surface,
    private val previewView: PreviewView,
    private val overlayView: android.view.View,
    private val outputStream: FileOutputStream
) : Thread() {

    @Volatile
    private var running = true

    private val uiHandler = Handler(Looper.getMainLooper())

    fun stopRendering() {
        running = false
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun run() {
        val muxer = MediaMuxer(outputStream.fd, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val bufferInfo = MediaCodec.BufferInfo()
        var trackIndex = -1
        var muxerStarted = false

        while (running) {
            val cameraBitmap = getBitmapFromPreview() ?: continue
            val overlayBitmap = overlayView.toBitmap(cameraBitmap.width, cameraBitmap.height)
            val merged = mergeBitmap(cameraBitmap, overlayBitmap)

            val canvas = inputSurface.lockCanvas(null)
            canvas.drawBitmap(merged, 0f, 0f, null)
            inputSurface.unlockCanvasAndPost(canvas)

            merged.recycle()
            overlayBitmap.recycle()
            cameraBitmap.recycle()

            val outBufferId = codec.dequeueOutputBuffer(bufferInfo, 10000)
            if (outBufferId >= 0) {
                val encodedData = codec.getOutputBuffer(outBufferId) ?: continue
                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                    bufferInfo.size = 0
                }
                if (bufferInfo.size != 0) {
                    encodedData.position(bufferInfo.offset)
                    encodedData.limit(bufferInfo.offset + bufferInfo.size)

                    if (!muxerStarted) {
                        val format = codec.outputFormat
                        trackIndex = muxer.addTrack(format)
                        muxer.start()
                        muxerStarted = true
                    }
                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                }
                codec.releaseOutputBuffer(outBufferId, false)
            }
        }

        try {
            muxer.stop()
        } catch (_: Exception) {}
        muxer.release()
        outputStream.close()
    }

    /**
     * Lấy bitmap từ PreviewView đảm bảo chạy trên UI thread
     */
    private fun getBitmapFromPreview(): Bitmap? {
        val latch = CountDownLatch(1)
        var result: Bitmap? = null
        uiHandler.post {
            try {
                result = previewView.bitmap
            } catch (e: Exception) {
                e.printStackTrace()
            }
            latch.countDown()
        }
        latch.await()
        return result
    }

    /**
     * Vẽ view thành bitmap
     */
    private fun android.view.View.toBitmap(width: Int, height: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        this.layout(0, 0, width, height)
        this.draw(canvas)
        return bitmap
    }

    /**
     * Gộp camera + overlay thành 1 bitmap
     */
    private fun mergeBitmap(cam: Bitmap, overlay: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(cam.width, cam.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawBitmap(cam, 0f, 0f, null)
        canvas.drawBitmap(overlay, 0f, 0f, null)
        return result
    }
}
