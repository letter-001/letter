package com.letter001.duliseo

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.letter001.duliseo.ui.DuliseoApp
import com.letter001.duliseo.ui.DuliseoTheme

class MainActivity : ComponentActivity() {
    /** 위젯에서 열었을 때 보여 줄 탭. 화면이 받아서 쓰고 나면 비운다. */
    private val requestedTab = mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val light = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(light, light)
        if (savedInstanceState == null) readTab(intent)
        setContent {
            DuliseoTheme { DuliseoApp(store, requestedTab.value) { requestedTab.value = null } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readTab(intent)
    }

    private fun readTab(intent: Intent) {
        requestedTab.value = intent.getIntExtra(EXTRA_TAB, -1).takeIf { it >= 0 }
    }

    companion object { const val EXTRA_TAB = "tab" }
}
