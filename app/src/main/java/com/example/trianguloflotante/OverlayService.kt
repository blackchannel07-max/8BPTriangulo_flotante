package com.example.trianguloflotante

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var windowContainer: LinearLayout
    private lateinit var windowParams: WindowManager.LayoutParams
    private lateinit var canvasView: TriangleFrameOverlayView

    private var scaleIndex = 1
    private val scales = listOf(1.0, 10.0, 50.0, 100.0)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundNotification()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        windowParams = WindowManager.LayoutParams(
            760,
            680,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 120
            y = 260
        }

        windowContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#E6141414"))
            setPadding(8, 8, 8, 8)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#222222"))
            setPadding(12, 8, 12, 8)
        }

        val dragTitle = TextView(this).apply {
            text = "⠿ Cuadro"
            setTextColor(Color.parseColor("#FFB300"))
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val btnUnit = Button(this).apply {
            text = "cm"
            textSize = 11f
            setOnClickListener {
                canvasView.unitMode = when (canvasView.unitMode) {
                    TriangleFrameOverlayView.UnitMode.MM -> TriangleFrameOverlayView.UnitMode.CM
                    TriangleFrameOverlayView.UnitMode.CM -> TriangleFrameOverlayView.UnitMode.M
                    TriangleFrameOverlayView.UnitMode.M -> TriangleFrameOverlayView.UnitMode.MM
                }
                text = canvasView.unitMode.label
            }
        }

        val btnScale = Button(this).apply {
            text = "Esc:10x"
            textSize = 11f
            setOnClickListener {
                scaleIndex = (scaleIndex + 1) % scales.size
                canvasView.scaleFactor = scales[scaleIndex]
                text = "Esc:${scales[scaleIndex].toInt()}x"
            }
        }

        val btnClear = Button(this).apply {
            text = "Limpiar"
            textSize = 11f
            setOnClickListener { canvasView.clearPoints() }
        }

        val btnClose = Button(this).apply {
            text = "✕"
            textSize = 11f
            setOnClickListener { stopSelf() }
        }

        header.addView(dragTitle)
        header.addView(btnUnit)
        header.addView(btnScale)
        header.addView(btnClear)
        header.addView(btnClose)

        val bodyLayout = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        canvasView = TriangleFrameOverlayView(this).apply {
            unitMode = TriangleFrameOverlayView.UnitMode.CM
            scaleFactor = scales[scaleIndex]
        }
        bodyLayout.addView(
            canvasView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val resizeHandle = TextView(this).apply {
            text = "⤡"
            setTextColor(Color.parseColor("#FFB300"))
            setBackgroundColor(Color.parseColor("#CC000000"))
            textSize = 20f
            setPadding(18, 8, 18, 8)
        }
        val handleParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END
        )
        bodyLayout.addView(resizeHandle, handleParams)

        windowContainer.addView(header)
        windowContainer.addView(bodyLayout)

        setupDrag(header)
        setupResize(resizeHandle)

        windowManager.addView(windowContainer, windowParams)
    }

    private fun setupDrag(handle: View) {
        var initialX = 0
        var initialY = 0
        var startRawX = 0f
        var startRawY = 0f

        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = windowParams.x
                    initialY = windowParams.y
                    startRawX = event.rawX
                    startRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    windowParams.x = (initialX + (event.rawX - startRawX).toInt()).coerceAtLeast(0)
                    windowParams.y = (initialY + (event.rawY - startRawY).toInt()).coerceAtLeast(0)
                    windowManager.updateViewLayout(windowContainer, windowParams)
                    true
                }
                else -> false
            }
        }
    }

    private fun setupResize(handle: View) {
        var initialW = 0
        var initialH = 0
        var startRawX = 0f
        var startRawY = 0f

        handle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialW = windowParams.width
                    initialH = windowParams.height
                    startRawX = event.rawX
                    startRawY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    windowParams.width = (initialW + (event.rawX - startRawX).toInt()).coerceIn(360, 1400)
                    windowParams.height = (initialH + (event.rawY - startRawY).toInt()).coerceIn(320, 1600)
                    windowManager.updateViewLayout(windowContainer, windowParams)
                    canvasView.clampAllPointsToBounds()
                    true
                }
                else -> false
            }
        }
    }

    private fun startForegroundNotification() {
        val channelId = "triangle_frame_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Cuadro Flotante de Triángulos",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Cuadro flotante activo")
            .setContentText("Mueve, redimensiona y dibuja triángulos en 2 toques")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(1, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::windowContainer.isInitialized) {
            windowManager.removeView(windowContainer)
        }
    }
}
