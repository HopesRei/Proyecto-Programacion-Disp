package com.example.proyectofinal.ui.login

import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.LocalUserDataSource
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LoginViewModel : ViewModel() {

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun onEmailChanged(newEmail: String) {
        _email.value = newEmail
        _errorMessage.value = null
    }

    fun onPasswordChanged(newPassword: String) {
        _password.value = newPassword
        _errorMessage.value = null
    }

    fun validateAndLogin(onSuccess: (String) -> Unit) {
        val currentEmail = _email.value.trim()
        val currentPassword = _password.value.trim()

        if (currentEmail.isEmpty() || currentPassword.isEmpty()) {
            _errorMessage.value = "Campo obligatorio vacío"
            return
        }

        _isLoading.value = true
        _errorMessage.value = null

        val cleanId = currentEmail.lowercase()

        // Local check first (admin/quick fallback)
        if (LocalUserDataSource.validateLogin(cleanId, currentPassword)) {
            _isLoading.value = false
            onSuccess(currentEmail)
            return
        }

        val db = Firebase.firestore
        db.collection("users")
            .whereEqualTo("email", cleanId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val userDoc = querySnapshot.documents[0]
                    val storedPass = userDoc.getString("password")
                    val username = userDoc.getString("username") ?: currentEmail
                    if (storedPass == currentPassword) {
                        LocalUserDataSource.registerUser(username, cleanId, currentPassword)
                        _isLoading.value = false
                        onSuccess(username)
                        return@addOnSuccessListener
                    }
                }

                // Search by username
                db.collection("users")
                    .whereEqualTo("username", currentEmail)
                    .get()
                    .addOnSuccessListener { usernameSnapshot ->
                        if (!usernameSnapshot.isEmpty) {
                            val userDoc = usernameSnapshot.documents[0]
                            val storedPass = userDoc.getString("password")
                            val username = userDoc.getString("username") ?: currentEmail
                            if (storedPass == currentPassword) {
                                LocalUserDataSource.registerUser(username, cleanId, currentPassword)
                                _isLoading.value = false
                                onSuccess(username)
                                return@addOnSuccessListener
                            }
                        }

                        // Try Firebase auth if email format
                        try {
                            Firebase.auth.signInWithEmailAndPassword(currentEmail, currentPassword)
                                .addOnSuccessListener { authResult ->
                                    _isLoading.value = false
                                    onSuccess(authResult.user?.displayName ?: currentEmail)
                                }
                                .addOnFailureListener {
                                    _isLoading.value = false
                                    _errorMessage.value = "Usuario/Correo o contraseña incorrectos"
                                }
                        } catch (e: Exception) {
                            _isLoading.value = false
                            _errorMessage.value = "Usuario/Correo o contraseña incorrectos"
                        }
                    }
                    .addOnFailureListener {
                        _isLoading.value = false
                        _errorMessage.value = "Usuario/Correo o contraseña incorrectos"
                    }
            }
            .addOnFailureListener { e ->
                Log.e("LoginViewModel", "Error Firestore query", e)
                _isLoading.value = false
                _errorMessage.value = "Error al conectar con la base de datos"
            }
    }

    fun loginAsGuest(onGuestSuccess: () -> Unit) {
        onGuestSuccess()
    }
}
