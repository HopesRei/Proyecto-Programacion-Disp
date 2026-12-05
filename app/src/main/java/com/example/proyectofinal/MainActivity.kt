package com.example.proyectofinal

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.example.proyectofinal.ui.theme.ProyectofinalTheme
import com.example.proyectofinal.ui.login.LoginScreen
import com.example.proyectofinal.ui.login.RegisterScreen
import com.example.proyectofinal.ui.main.MainDashboardScreen
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.firestore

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
    val context = LocalContext.current

    // Prueba rápida de conexión a Firebase Firestore al iniciar la app
    LaunchedEffect(Unit) {
        try {
            val app = FirebaseApp.getInstance()
            Log.d("FirebaseTest", "FirebaseApp listo: ${app.name}")
            Toast.makeText(context.applicationContext, "⚡ Verificando conexión a Firebase...", Toast.LENGTH_SHORT).show()

            val testDoc = mapOf(
                "status" to "Conectado",
                "timestamp" to System.currentTimeMillis().toString()
            )
            
            Firebase.firestore.collection("test_conexion").document("ping")
                .set(testDoc)
                .addOnSuccessListener {
                    Log.d("FirebaseTest", "¡Conexión exitosa a Firestore!")
                    Toast.makeText(context.applicationContext, "🔥 ¡Conexión exitosa a Firebase Firestore!", Toast.LENGTH_LONG).show()
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseTest", "Error al conectar a Firestore", e)
                    Toast.makeText(context.applicationContext, "❌ Error Firestore: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                }
        } catch (e: Exception) {
            Log.e("FirebaseTest", "Error al inicializar Firebase", e)
            Toast.makeText(context.applicationContext, "❌ Error Firebase: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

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
