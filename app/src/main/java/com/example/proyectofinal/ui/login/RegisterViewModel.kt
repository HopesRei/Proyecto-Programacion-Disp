package com.example.proyectofinal.ui.login

import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.FirebaseUserRepository
import com.example.proyectofinal.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RegisterViewModel @JvmOverloads constructor(
    private val userRepository: UserRepository = FirebaseUserRepository()
) : ViewModel() {

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()

    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()

    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()

    private val _usernameError = MutableStateFlow<String?>(null)
    val usernameError: StateFlow<String?> = _usernameError.asStateFlow()

    private val _emailError = MutableStateFlow<String?>(null)
    val emailError: StateFlow<String?> = _emailError.asStateFlow()

    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()

    private val _confirmPasswordError = MutableStateFlow<String?>(null)
    val confirmPasswordError: StateFlow<String?> = _confirmPasswordError.asStateFlow()

    private val _generalError = MutableStateFlow<String?>(null)
    val generalError: StateFlow<String?> = _generalError.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private fun validateUsername(value: String): String? {
        val clean = value.trim()
        if (clean.isEmpty()) return null
        return if (userRepository.isUsernameTaken(clean)) {
            "Nombre no disponible / Nombre ya en uso"
        } else {
            null
        }
    }

    private fun validateEmail(value: String): String? {
        val clean = value.trim()
        if (clean.isEmpty()) return null
        return when {
            !clean.matches(EMAIL_REGEX) -> "Formato de correo inválido (ej. usuario@gmail.com)"
            userRepository.isEmailRegistered(clean) -> "El correo ya está registrado"
            else -> null
        }
    }

    private fun validatePassword(value: String): String? {
        if (value.isBlank()) return null
        val missing = mutableListOf<String>()
        if (value.length < 6) missing.add("mínimo 6 caracteres")
        if (value.length > 25) missing.add("máximo 25 caracteres")
        if (!value.any { it.isUpperCase() }) missing.add("1 mayúscula")
        if (!value.any { it.isDigit() }) missing.add("1 número")

        return if (missing.isNotEmpty()) {
            "Debe contener: ${missing.joinToString(", ")}"
        } else {
            null
        }
    }

    private fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        if (confirmPassword.isBlank()) return null
        return if (confirmPassword != password) {
            "Contraseña no coincide"
        } else {
            null
        }
    }

    fun onUsernameChanged(value: String) {
        _username.value = value
        _generalError.value = null
        _usernameError.value = validateUsername(value)
    }

    fun onEmailChanged(value: String) {
        _email.value = value
        _generalError.value = null
        _emailError.value = validateEmail(value)
    }

    fun onPasswordChanged(value: String) {
        _password.value = value
        _generalError.value = null
        _passwordError.value = validatePassword(value)
        _confirmPasswordError.value = validateConfirmPassword(value, _confirmPassword.value)
    }

    fun onConfirmPasswordChanged(value: String) {
        _confirmPassword.value = value
        _generalError.value = null
        _confirmPasswordError.value = validateConfirmPassword(_password.value, value)
    }

    fun register(onSuccess: (String) -> Unit) {
        val user = _username.value.trim()
        val mail = _email.value.trim().lowercase()
        val pass = _password.value
        val confirmPass = _confirmPassword.value

        if (user.isEmpty() || mail.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
            _generalError.value = "Todos los campos son obligatorios"
            return
        }

        // Re-validate all fields consistently on submit
        _usernameError.value = validateUsername(user)
        _emailError.value = validateEmail(mail)
        _passwordError.value = validatePassword(pass)
        _confirmPasswordError.value = validateConfirmPassword(pass, confirmPass)

        if (_usernameError.value != null || _emailError.value != null || _passwordError.value != null || _confirmPasswordError.value != null) {
            _generalError.value = "Por favor, corrija los errores en el formulario"
            return
        }

        _isLoading.value = true
        _generalError.value = null

        userRepository.register(
            username = user,
            email = mail,
            password = pass,
            onSuccess = { registeredUser ->
                clearFields()
                onSuccess(registeredUser)
            },
            onError = { error ->
                _isLoading.value = false
                when {
                    error.contains("correo", ignoreCase = true) -> _emailError.value = error
                    error.contains("nombre", ignoreCase = true) -> _usernameError.value = error
                    else -> _generalError.value = error
                }
            }
        )
    }

    fun clearFields() {
        _username.value = ""
        _email.value = ""
        _password.value = ""
        _confirmPassword.value = ""
        _usernameError.value = null
        _emailError.value = null
        _passwordError.value = null
        _confirmPasswordError.value = null
        _generalError.value = null
        _isLoading.value = false
    }

    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    }
}
