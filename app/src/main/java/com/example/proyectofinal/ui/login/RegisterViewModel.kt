package com.example.proyectofinal.ui.login

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.FirebaseUserRepository
import com.example.proyectofinal.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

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

    fun onUsernameChanged(value: String) {
        _username.value = value
        _usernameError.value = null
        _generalError.value = null
        if (value.isNotBlank() && userRepository.isUsernameTaken(value)) {
            _usernameError.value = "Nombre no disponible / Nombre ya en uso"
        }
    }

    fun onEmailChanged(value: String) {
        _email.value = value
        _emailError.value = null
        _generalError.value = null
        val emailRegex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        if (value.isNotBlank() && !value.matches(emailRegex)) {
            _emailError.value = "Formato de correo inválido (ej. usuario@gmail.com)"
        } else if (value.isNotBlank() && userRepository.isEmailRegistered(value)) {
            _emailError.value = "El correo ya está registrado"
        }
    }

    fun onPasswordChanged(value: String) {
        _password.value = value
        _passwordError.value = null
        _generalError.value = null

        val missing = mutableListOf<String>()
        if (value.length < 6) missing.add("mínimo 6 caracteres")
        if (value.length > 25) missing.add("máximo 25 caracteres")
        if (!value.any { it.isUpperCase() }) missing.add("1 mayúscula")
        if (!value.any { it.isDigit() }) missing.add("1 número")

        if (value.isNotBlank() && missing.isNotEmpty()) {
            _passwordError.value = "Debe contener: ${missing.joinToString(", ")}"
        }

        if (_confirmPassword.value.isNotBlank() && value != _confirmPassword.value) {
            _confirmPasswordError.value = "Contraseña no coincide"
        } else {
            _confirmPasswordError.value = null
        }
    }

    fun onConfirmPasswordChanged(value: String) {
        _confirmPassword.value = value
        _confirmPasswordError.value = null
        _generalError.value = null

        if (value.isNotBlank() && value != _password.value) {
            _confirmPasswordError.value = "Contraseña no coincide"
        }
    }

    private fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val net = cm?.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (e: Exception) {
            false
        }
    }

    fun register(context: Context? = null, onSuccess: (String) -> Unit) {
        val user = _username.value.trim()
        val mail = _email.value.trim().lowercase()
        val pass = _password.value
        val confirmPass = _confirmPassword.value

        if (user.isEmpty() || mail.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
            _generalError.value = "Todos los campos son obligatorios"
            return
        }

        if (userRepository.isUsernameTaken(user)) {
            _usernameError.value = "Nombre no disponible / Nombre ya en uso"
        }
        if (userRepository.isEmailRegistered(mail)) {
            _emailError.value = "El correo ya está registrado"
        }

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
}
