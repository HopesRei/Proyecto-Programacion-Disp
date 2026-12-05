package com.example.proyectofinal

import androidx.lifecycle.ViewModel
import com.example.proyectofinal.data.DefaultFirebaseConnectionRepository
import com.example.proyectofinal.data.FirebaseConnectionRepository
import com.example.proyectofinal.data.FirebaseUserRepository
import com.example.proyectofinal.data.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AuthState {
    LOGIN,
    REGISTER,
    MAIN
}

data class MainUiState(
    val authState: AuthState = AuthState.LOGIN,
    val currentUser: String? = null,
    val sessionVersion: Int = 0
)

class MainViewModel @JvmOverloads constructor(
    private val connectionRepository: FirebaseConnectionRepository = DefaultFirebaseConnectionRepository(),
    private val userRepository: UserRepository = FirebaseUserRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        connectionRepository.isFirebaseInitialized()
    }

    private fun createInitialState(): MainUiState {
        val activeUser = userRepository.getCurrentUser()
        return if (!activeUser.isNullOrBlank()) {
            MainUiState(
                authState = AuthState.MAIN,
                currentUser = activeUser,
                sessionVersion = 1
            )
        } else {
            MainUiState(
                authState = AuthState.LOGIN,
                currentUser = null,
                sessionVersion = 0
            )
        }
    }

    fun onLoginSuccess(user: String) {
        _uiState.update {
            it.copy(
                currentUser = user,
                authState = AuthState.MAIN,
                sessionVersion = it.sessionVersion + 1
            )
        }
    }

    fun onGuestLogin() {
        _uiState.update {
            it.copy(
                currentUser = "Invitado",
                authState = AuthState.MAIN,
                sessionVersion = it.sessionVersion + 1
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
                authState = AuthState.MAIN,
                sessionVersion = it.sessionVersion + 1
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
                authState = AuthState.LOGIN,
                sessionVersion = it.sessionVersion + 1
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
