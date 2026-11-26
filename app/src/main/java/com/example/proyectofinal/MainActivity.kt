package com.example.proyectofinal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.tooling.preview.Preview
import com.example.proyectofinal.ui.theme.ProyectofinalTheme
import com.example.proyectofinal.ui.login.LoginScreen
import com.example.proyectofinal.ui.login.RegisterScreen
import com.example.proyectofinal.ui.main.MainDashboardScreen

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

enum class AuthState {
    LOGIN,
    REGISTER,
    MAIN
}

@Composable
fun ProyectofinalApp() {
    var authState by rememberSaveable { mutableStateOf(AuthState.LOGIN) }
    var currentUser by rememberSaveable { mutableStateOf<String?>(null) }

    when (authState) {
        AuthState.LOGIN -> {
            LoginScreen(
                onLoginSuccess = { user ->
                    currentUser = user
                    authState = AuthState.MAIN
                },
                onGuestLogin = {
                    currentUser = "Invitado"
                    authState = AuthState.MAIN
                },
                onRegisterClick = { authState = AuthState.REGISTER }
            )
        }
        AuthState.REGISTER -> {
            RegisterScreen(
                onRegisterSuccess = { user ->
                    currentUser = user
                    authState = AuthState.MAIN
                },
                onBackToLogin = { authState = AuthState.LOGIN }
            )
        }
        AuthState.MAIN -> {
            MainDashboardScreen(
                currentUser = currentUser,
                onLogout = {
                    currentUser = null
                    authState = AuthState.LOGIN
                },
                onGoToLogin = { authState = AuthState.LOGIN },
                onGoToRegister = { authState = AuthState.REGISTER }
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
