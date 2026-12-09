package com.example.holdtap14cps

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 80, 48, 48)
            setBackgroundColor(Color.parseColor("#121212"))
        }

        val titleText = TextView(this).apply {
            text = "HoldTap 14 CPS"
            textSize = 24f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, 24)
        }

        statusText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, 48)
        }

        val overlayBtn = Button(this).apply {
            text = "1. オーバーレイ権限を開く"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                }
            }
        }

        val accessibilityBtn = Button(this).apply {
            text = "2. ユーザー補助設定を開く"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val toggleOverlayBtn = Button(this).apply {
            text = "3. トリガー枠を表示 / 非表示"
            setOnClickListener {
                val service = TapClickerService.instance
                if (service != null) {
                    service.toggleTriggerOverlay()
                } else {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                refreshStatus()
            }
        }

        root.addView(titleText)
        root.addView(statusText)
        root.addView(overlayBtn)
        root.addView(accessibilityBtn)
        root.addView(toggleOverlayBtn)

        setContentView(root)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val hasOverlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(this)
        } else {
            true
        }
        val serviceConnected = TapClickerService.instance != null

        statusText.text = buildString {
            appendLine("オーバーレイ権限: ${if (hasOverlay) "ON" else "OFF"}")
            append("ユーザー補助サービス: ${if (serviceConnected) "接続済み" else "未接続"}")
        }
    }
}
