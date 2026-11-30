package com.fredsystems.komarochess

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fredsystems.komarochess.ui.KomaroApp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val header = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            val report = "$header  ${thread.name}\n${error.stackTraceToString()}\n"
            runCatching { File(filesDir, "crash-report.txt").writeText(report) }
            runCatching {
                startActivity(Intent(this, CrashActivity::class.java).apply {
                    putExtra("report", report.take(8000))
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
            previous?.uncaughtException(thread, error)
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { KomaroApp() }
    }
}
