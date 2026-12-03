package com.forgex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.forgex.app.ui.ForgeApp
import com.forgex.app.ui.ForgeTheme
import com.forgex.app.ui.ForgeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ForgeViewModel by viewModels {
        val app = application as ForgeXApplication
        ForgeViewModel.Factory(app.conversations, app.preferences, app.openRouter)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val theme by viewModel.theme.collectAsState()
            ForgeTheme(theme = theme) {
                ForgeApp(viewModel)
            }
        }
    }
}
