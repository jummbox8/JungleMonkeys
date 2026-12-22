
package com.junglemonkeys.game

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var preview: PreviewView
    private lateinit var handOverlay: HandOverlay

    private var tracker: HandTracker? = null
    private val executor = Executors.newSingleThreadExecutor()

    private val permission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            if (it) {
                startCamera()
            } else {
                Toast.makeText(
                    this,
                    "Camera permission is required",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        preview = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
        }

        handOverlay = HandOverlay(this)

        val layout = FrameLayout(this)
        layout.addView(preview)
        layout.addView(handOverlay)

        setContentView(layout)

        if (checkSelfPermission(Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            permission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)

        future.addListener({

            val cameraPreview = Preview.Builder().build().also {
                it.setSurfaceProvider(preview.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(
                    ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                )
                .setOutputImageFormat(
                    ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
                )
                .build()

            analysis.setAnalyzer(executor) { proxy ->

                val currentTracker = tracker
                    ?: HandTracker(applicationContext) { result, w, h ->
                        handOverlay.show(result, w, h)
                    }.also {
                        tracker = it
                    }

                currentTracker.process(proxy)
            }

            future.get().apply {
                unbindAll()

                bindToLifecycle(
                    this@MainActivity,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    cameraPreview,
                    analysis
                )
            }

        }, mainExecutor)
    }

    override fun onDestroy() {
        super.onDestroy()

        executor.execute {
            tracker?.close()
        }

        executor.shutdown()
    }
}

class HandOverlay(context: Context) : View(context) {

    private var result: HandLandmarkerResult? = null
    private var imageW = 4
    private var imageH = 3

    private val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(115, 76, 48)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 42f
    }

    private val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(145, 98, 62)
        style = Paint.Style.FILL
    }

    private val landmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(80, 255, 130)
        style = Paint.Style.FILL
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 38f
        setShadowLayer(5f, 1f, 2f, Color.BLACK)
    }

    fun show(r: HandLandmarkerResult, w: Int, h: Int) {
        post {
            result = r
            imageW = w
            imageH = h
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val scale = minOf(
            width.toFloat() / imageW,
            height.toFloat() / imageH
        )

        val drawW = imageW * scale
        val drawH = imageH * scale

        val offsetX = (width - drawW) / 2f
        val offsetY = (height - drawH) / 2f

        val hands = result?.landmarks().orEmpty()

        val sortedHands = hands.sortedBy {
            it.firstOrNull()?.x() ?: 0.5f
        }

        val shoulderY = height * 0.94f
        val shoulderInset = width * 0.18f

        sortedHands.take(2).forEachIndexed { index, hand ->

            if (hand.isEmpty()) return@forEachIndexed

            val wrist = hand[0]

            val wristX = offsetX + wrist.x() * drawW
            val wristY = offsetY + wrist.y() * drawH

            val shoulderX = if (sortedHands.size == 1) {
                if (wristX < width / 2f) {
                    shoulderInset
                } else {
                    width - shoulderInset
                }
            } else {
                if (index == 0) {
                    shoulderInset
                } else {
                    width - shoulderInset
                }
            }

            armPaint.strokeWidth =
                (width * 0.065f).coerceIn(24f, 54f)

            canvas.drawLine(
                shoulderX,
                shoulderY,
                wristX,
                wristY,
                armPaint
            )

            canvas.drawCircle(
                wristX,
                wristY,
                armPaint.strokeWidth * 0.62f,
                handPaint
            )

            hand.forEach { point ->
                canvas.drawCircle(
                    offsetX + point.x() * drawW,
                    offsetY + point.y() * drawH,
                    5f,
                    landmarkPaint
                )
            }
        }

        canvas.drawText(
            "Hands: ${hands.size} / 2",
            30f,
            60f,
            labelPaint
        )

        if (hands.isEmpty()) {
            canvas.drawText(
                "Show both hands to the camera",
                30f,
                110f,
                labelPaint
            )
        }
    }
}
