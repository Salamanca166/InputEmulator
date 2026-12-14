package com.example.emu

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private val requestCodeShizuku = 1001
    private lateinit var status: TextView

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { code, result ->
        if (code == requestCodeShizuku && result == PackageManager.PERMISSION_GRANTED) {
            InputEmulatorService.instance?.bindInjector()
        }
        refreshStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        status = TextView(this)
        layout.addView(status)

        layout.addView(Button(this).apply {
            text = "1. Выдать доступ Shizuku"
            setOnClickListener {
                if (!Shizuku.pingBinder()) {
                    refreshStatus()
                    return@setOnClickListener
                }
                if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    InputEmulatorService.instance?.bindInjector()
                } else {
                    Shizuku.requestPermission(requestCodeShizuku)
                }
                refreshStatus()
            }
        })

        layout.addView(Button(this).apply {
            text = "2. Открыть спец. возможности"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        setContentView(layout)
    }

    override fun onStart() {
        super.onStart()
        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    override fun onStop() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val text = when {
            !Shizuku.pingBinder() -> "Shizuku не запущен. Запустите его в приложении Shizuku."
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> "Shizuku запущен, но доступ не выдан."
            InputEmulatorService.instance == null -> "Shizuku готов. Включите службу в спец. возможностях."
            else -> "Готово. Клавиши работают."
        }
        status.text = text
    }
}
