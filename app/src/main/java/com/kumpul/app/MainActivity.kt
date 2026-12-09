package com.kumpul.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kumpul.app.ui.AuthScreen
import com.kumpul.app.ui.Grey
import com.kumpul.app.ui.HomeScreen
import com.kumpul.app.ui.Ink
import com.kumpul.app.ui.KumpulTheme
import com.kumpul.app.ui.ServerScreen
import io.github.jan.supabase.auth.status.SessionStatus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            KumpulTheme { KumpulRoot() }
        }
    }

    override fun onStart() {
        super.onStart()
        AppState.foreground = true
    }

    override fun onStop() {
        AppState.foreground = false
        super.onStop()
    }
}

@Composable
fun KumpulRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    LaunchedEffect(vm) {
        vm.events.collect { Toast.makeText(context, it.resolve(context), Toast.LENGTH_LONG).show() }
    }

    val status by vm.sessionStatus.collectAsStateWithLifecycle()
    val open by vm.openServer.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize().background(Grey)) {
        when (status) {
            is SessionStatus.Authenticated -> {
                val server = open
                if (server == null) HomeScreen(vm) else ServerScreen(vm, server)
            }

            is SessionStatus.Initializing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Ink)
            }

            else -> AuthScreen(vm)
        }
    }
}
