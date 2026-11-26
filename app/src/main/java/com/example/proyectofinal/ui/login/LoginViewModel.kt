package com.example.proyectofinal.ui.login

import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.LocalUserDataSource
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

    fun onEmailChanged(newEmail: String) {
        _email.value = newEmail
        _errorMessage.value = null
    }

    fun onPasswordChanged(newPassword: String) {
        _password.value = newPassword
        _errorMessage.value = null
    }

    fun validateAndLogin(onSuccess: () -> Unit) {
        val currentEmail = _email.value.trim()
        val currentPassword = _password.value.trim()

        if (currentEmail.isEmpty() || currentPassword.isEmpty()) {
            _errorMessage.value = "Campo obligatorio vacío"
            return
        }

        if (!LocalUserDataSource.validateLogin(currentEmail, currentPassword)) {
            _errorMessage.value = "Usuario/Correo o contraseña incorrectos"
            return
        }

        onSuccess()
    }

    fun loginAsGuest(onGuestSuccess: () -> Unit) {
        onGuestSuccess()
    }
}
