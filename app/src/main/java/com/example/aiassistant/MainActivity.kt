package com.example.aiassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: ChatViewModel = viewModel()
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var tab by rememberSaveable { mutableStateOf(0) }
            AppTheme(vm.dark, vm.mode.color) {
                Crossfade(targetState = showSplash, animationSpec = tween(700), label = "splash") { splash ->
                    if (splash) {
                        SplashScreen { showSplash = false }
                    } else {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            Column(Modifier.fillMaxSize()) {
                                Box(Modifier.weight(1f)) { if (tab == 0) ChatScreen(vm) else FeaturesScreen() }
                                NavigationBar {
                                    NavigationBarItem(tab == 0, { tab = 0 }, { Text("💬") }, label = { Text("Chat") })
                                    NavigationBarItem(tab == 1, { tab = 1 }, { Text("🧩") }, label = { Text("Features") })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
