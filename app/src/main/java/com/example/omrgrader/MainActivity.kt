package com.example.omrgrader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.omrgrader.ui.AppRoot
import com.example.omrgrader.ui.AppViewModel
import com.example.omrgrader.ui.OmrTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: AppViewModel = viewModel()
            OmrTheme(vm.themeMode) { AppRoot(vm) }
        }
    }
}
