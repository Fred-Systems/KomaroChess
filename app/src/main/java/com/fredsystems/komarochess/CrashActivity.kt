package com.fredsystems.komarochess

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.fredsystems.komarochess.ui.theme.KomaroTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class CrashActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = intent.getStringExtra("report") ?: "Unknown error"
        setContent {
            val clipboard = LocalClipboardManager.current
            KomaroTheme(darkTheme = true) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    Text("KomaroChess hit a problem", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Please send this text to the developer:", fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(report, fontSize = 10.sp)
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = {
                        clipboard.setText(AnnotatedString(report))
                        Toast.makeText(this@CrashActivity, "Error copied", Toast.LENGTH_SHORT).show()
                    }) { Text("Copy error") }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { finish() }) { Text("Close") }
                }
            }
        }
    }
}
