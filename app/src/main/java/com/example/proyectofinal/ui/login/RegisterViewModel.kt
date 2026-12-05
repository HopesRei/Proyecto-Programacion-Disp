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

class RegisterViewModel : ViewModel() {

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
        if (value.isNotBlank() && LocalUserDataSource.isUsernameTaken(value)) {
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
        } else if (value.isNotBlank() && LocalUserDataSource.isEmailRegistered(value)) {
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

    fun register(onSuccess: (String) -> Unit) {
        val user = _username.value.trim()
        val mail = _email.value.trim()
        val pass = _password.value
        val confirmPass = _confirmPassword.value

        if (user.isEmpty() || mail.isEmpty() || pass.isEmpty() || confirmPass.isEmpty()) {
            _generalError.value = "Todos los campos son obligatorios"
            return
        }

        if (_usernameError.value != null || _emailError.value != null || _passwordError.value != null || _confirmPasswordError.value != null) {
            _generalError.value = "Por favor, corrija los errores en el formulario"
            return
        }

        _isLoading.value = true

        saveUserToDatabase(user, mail, pass, onSuccess)
    }

    private fun saveUserToDatabase(
        user: String,
        mail: String,
        pass: String,
        onSuccess: (String) -> Unit
    ) {
        val db = Firebase.firestore
        val userData = hashMapOf(
            "username" to user,
            "email" to mail,
            "password" to pass,
            "createdAt" to System.currentTimeMillis()
        )
        val docId = mail.lowercase()

        try {
            Firebase.auth.createUserWithEmailAndPassword(mail, pass)
                .addOnCompleteListener { authTask ->
                    val uid = if (authTask.isSuccessful) authTask.result?.user?.uid ?: docId else docId
                    userData["uid"] = uid

                    db.collection("users").document(uid).set(userData)
                        .addOnCompleteListener {
                            LocalUserDataSource.registerUser(user, mail, pass)
                            _isLoading.value = false
                            onSuccess(user)
                        }
                }
        } catch (e: Exception) {
            Log.e("RegisterViewModel", "Firebase Auth error, guardando en Firestore directamente", e)
            db.collection("users").document(docId).set(userData)
                .addOnCompleteListener {
                    LocalUserDataSource.registerUser(user, mail, pass)
                    _isLoading.value = false
                    onSuccess(user)
                }
        }
    }
}
