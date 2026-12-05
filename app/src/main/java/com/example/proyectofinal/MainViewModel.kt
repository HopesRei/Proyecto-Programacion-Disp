package com.example.proyectofinal

import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.DefaultFirebaseConnectionRepository
import com.example.proyectofinal.data.FirebaseConnectionRepository
import com.example.proyectofinal.data.FirebaseUserRepository
import com.example.proyectofinal.data.UserRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AuthState {
    LOGIN,
    REGISTER,
    MAIN
}

data class MainUiState(
    val authState: AuthState = AuthState.LOGIN,
    val currentUser: String? = null
)

class MainViewModel @JvmOverloads constructor(
    private val connectionRepository: FirebaseConnectionRepository = DefaultFirebaseConnectionRepository(),
    private val userRepository: UserRepository = FirebaseUserRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    init {
        testFirebaseConnection()
    }

    fun testFirebaseConnection() {
        connectionRepository.testConnection { message ->
            _toastMessages.tryEmit(message)
        }
    }

    fun onLoginSuccess(user: String) {
        _uiState.update {
            it.copy(
                currentUser = user,
                authState = AuthState.MAIN
            )
        }
    }

    fun onGuestLogin() {
        _uiState.update {
            it.copy(
                currentUser = "Invitado",
                authState = AuthState.MAIN
            )
        }
    }

    fun onRegisterClick() {
        _uiState.update { it.copy(authState = AuthState.REGISTER) }
    }

    fun onRegisterSuccess(user: String) {
        _uiState.update {
            it.copy(
                currentUser = user,
                authState = AuthState.MAIN
            )
        }
    }

    fun onBackToLogin() {
        _uiState.update { it.copy(authState = AuthState.LOGIN) }
    }

    fun onLogout() {
        userRepository.logout()
        _uiState.update {
            it.copy(
                currentUser = null,
                authState = AuthState.LOGIN
            )
        }
    }

    fun onGoToLogin() {
        _uiState.update { it.copy(authState = AuthState.LOGIN) }
    }

    fun onGoToRegister() {
        _uiState.update { it.copy(authState = AuthState.REGISTER) }
    }
}
