package com.example.proyectofinal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinal.data.AppSettings
import com.example.proyectofinal.data.SharedPrefsAppSettingsRepository
import com.example.proyectofinal.ui.login.LoginScreen
import com.example.proyectofinal.ui.login.RegisterScreen
import com.example.proyectofinal.ui.main.MainDashboardScreen
import com.example.proyectofinal.ui.theme.ProyectofinalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val settingsRepository = remember(context) {
                SharedPrefsAppSettingsRepository(context.applicationContext)
            }
            val appSettings by settingsRepository.settings.collectAsState()

            ProyectofinalTheme(darkTheme = appSettings.darkMode) {
                ProyectofinalApp(
                    appSettings = appSettings,
                    onUpdateSettings = { updated -> settingsRepository.updateSettings(updated) }
                )
            }
        }
    }
}

@Composable
fun ProyectofinalApp(
    appSettings: AppSettings = AppSettings(),
    onUpdateSettings: (AppSettings) -> Unit = {},
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    when (uiState.authState) {
        AuthState.LOGIN -> {
            LoginScreen(
                onLoginSuccess = { user -> viewModel.onLoginSuccess(user) },
                onGuestLogin = { viewModel.onGuestLogin() },
                onRegisterClick = { viewModel.onRegisterClick() }
            )
        }
        AuthState.REGISTER -> {
            RegisterScreen(
                onRegisterSuccess = { user -> viewModel.onRegisterSuccess(user) },
                onBackToLogin = { viewModel.onBackToLogin() }
            )
        }
        AuthState.MAIN -> {
            MainDashboardScreen(
                currentUser = uiState.currentUser,
                sessionVersion = uiState.sessionVersion,
                appSettings = appSettings,
                onUpdateSettings = onUpdateSettings,
                onLogout = { viewModel.onLogout() },
                onGoToLogin = { viewModel.onGoToLogin() },
                onGoToRegister = { viewModel.onGoToRegister() }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainAppPreview() {
    ProyectofinalTheme {
        LoginScreen(onLoginSuccess = {}, onGuestLogin = {}, onRegisterClick = {})
    }
}
