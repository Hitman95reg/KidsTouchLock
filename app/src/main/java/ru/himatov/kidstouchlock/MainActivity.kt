package ru.himatov.kidstouchlock

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val infoText = TextView(this).apply {
            text = "KidsTouchLock — защита от случайных нажатий (himatov.ru)\n\n" +
                   "1. Выдайте разрешение «Поверх других окон».\n" +
                   "2. Включите «KidsTouchLock» в Специальных возможностях.\n\n" +
                   "Управление:\n" +
                   "• 3 быстрых нажатия Громкость (-) — включить защиту касаний.\n" +
                   "• Повторные 3 нажатия Громкость (-) — выключить защиту."
            textSize = 16f
            setPadding(0, 0, 0, 48)
        }

        val btnOverlay = Button(this).apply {
            text = "1. Разрешить показ поверх окон"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        val btnAccessibility = Button(this).apply {
            text = "2. Открыть Спец. возможности"
            setOnClickListener {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
        }

        layout.addView(infoText)
        layout.addView(btnOverlay)
        layout.addView(btnAccessibility)
        setContentView(layout)
    }
}
