package com.example.proyectofinal.ui.login

import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.FirebaseUserRepository
import com.example.proyectofinal.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LoginViewModel @JvmOverloads constructor(
    private val userRepository: UserRepository = FirebaseUserRepository()
) : ViewModel() {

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
        val currentPassword = _password.value

        if (currentEmail.isEmpty() || currentPassword.isEmpty()) {
            _errorMessage.value = "Campo obligatorio vacío"
            return
        }

        _isLoading.value = true
        _errorMessage.value = null

        userRepository.login(
            identifier = currentEmail,
            password = currentPassword,
            onSuccess = { user ->
                clearFields()
                onSuccess(user)
            },
            onError = { error ->
                _isLoading.value = false
                _errorMessage.value = error
            }
        )
    }

    fun loginAsGuest(onGuestSuccess: () -> Unit) {
        clearFields()
        onGuestSuccess()
    }

    fun clearFields() {
        _email.value = ""
        _password.value = ""
        _errorMessage.value = null
        _isLoading.value = false
    }
}
