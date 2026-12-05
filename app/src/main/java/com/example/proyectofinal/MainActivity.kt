package com.example.proyectofinal

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinal.ui.login.LoginScreen
import com.example.proyectofinal.ui.login.RegisterScreen
import com.example.proyectofinal.ui.main.MainDashboardScreen
import com.example.proyectofinal.ui.theme.ProyectofinalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ProyectofinalTheme {
                ProyectofinalApp()
            }
        }
    }
}

@Composable
fun ProyectofinalApp(
    viewModel: MainViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.toastMessages.collect { message ->
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_LONG).show()
        }
    }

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
