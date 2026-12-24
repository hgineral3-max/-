package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.TasbihApp
import com.example.ui.TasbihViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: TasbihViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TasbihApp(viewModel = viewModel)
        }
    }

    /**
     * Intercepts hardware Volume Up presses inside the app so the first press pauses
     * and the second press resumes the Tasbih counter cleanly without changing media volume.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                val handled = viewModel.handleVolumeUpToggle()
                if (handled) return true
            } else if (event.action == KeyEvent.ACTION_UP && viewModel.uiState.value.settings.volumeKeyControlEnabled) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
