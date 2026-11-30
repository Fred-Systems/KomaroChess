package com.fredsystems.komarochess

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
            runCatching {
                val report = File(filesDir, "crash-report.txt")
                val header = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
                report.writeText("$header  ${thread.name}\n${error.stackTraceToString()}\n")
            }
            previous?.uncaughtException(thread, error)
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { KomaroApp() }
    }
}
