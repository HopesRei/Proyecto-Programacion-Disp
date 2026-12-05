package com.example.proyectofinal

import com.example.proyectofinal.data.FirebaseConnectionRepository
import com.example.proyectofinal.data.LocalUserDataSource
import com.example.proyectofinal.data.UserRepository
import com.example.proyectofinal.ui.login.LoginViewModel
import com.example.proyectofinal.ui.login.RegisterViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeUserRepository(
    private val localTakenUsernames: MutableSet<String> = mutableSetOf(),
    private val localTakenEmails: MutableSet<String> = mutableSetOf(),
    private val remoteTakenUsernames: MutableSet<String> = mutableSetOf(),
    private val remoteTakenEmails: MutableSet<String> = mutableSetOf(),
    var registerError: String? = null,
    var loginError: String? = null,
    var persistedUser: String? = null
) : UserRepository {

    override fun getCurrentUser(): String? = persistedUser

    var lastRegisteredUsername: String? = null
    var lastRegisteredEmail: String? = null
    var lastRegisteredPassword: String? = null
    var lastLoginIdentifier: String? = null
    var lastLoginPassword: String? = null
    var registerCallCount: Int = 0
    var logoutCallCount: Int = 0

    override fun isUsernameTaken(username: String): Boolean {
        return localTakenUsernames.contains(username.trim().lowercase())
    }

    override fun isEmailRegistered(email: String): Boolean {
        return localTakenEmails.contains(email.trim().lowercase())
    }

    override fun login(
        identifier: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        lastLoginIdentifier = identifier
        lastLoginPassword = password
        val error = loginError
        if (error != null) {
            onError(error)
        } else {
            onSuccess(identifier)
        }
    }

    override fun register(
        username: String,
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        registerCallCount++
        lastRegisteredUsername = username
        lastRegisteredEmail = email
        lastRegisteredPassword = password

        val cleanUser = username.trim().lowercase()
        val cleanEmail = email.trim().lowercase()

        if (remoteTakenEmails.contains(cleanEmail)) {
            onError("El correo ya está registrado")
            return
        }
        if (remoteTakenUsernames.contains(cleanUser)) {
            onError("Nombre no disponible / Nombre ya en uso")
            return
        }
        val forcedError = registerError
        if (forcedError != null) {
            onError(forcedError)
            return
        }

        remoteTakenUsernames.add(cleanUser)
        remoteTakenEmails.add(cleanEmail)
        onSuccess(username)
    }

    override fun logout() {
        logoutCallCount++
    }
}

private class NoOpFirebaseConnectionRepository : FirebaseConnectionRepository {
    override fun isFirebaseInitialized(): Boolean = true
}

class AuthAuditFixesTest {

    // --- Item 2: Register propagates Firebase Auth / Firestore errors ---

    @Test
    fun register_whenBackendFails_setsGeneralErrorAndDoesNotCallOnSuccess() {
        val fakeRepo = FakeUserRepository(registerError = "Error al guardar el perfil en la base de datos")
        val viewModel = RegisterViewModel(fakeRepo)
        var successCalled = false

        viewModel.onUsernameChanged("carlos99")
        viewModel.onEmailChanged("carlos@gmail.com")
        viewModel.onPasswordChanged("Clave123")
        viewModel.onConfirmPasswordChanged("Clave123")

        viewModel.register { successCalled = true }

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
        assertEquals("Error al guardar el perfil en la base de datos", viewModel.generalError.value)
    }

    // --- Item 3: Duplicate validation against remote store (not just RAM) ---

    @Test
    fun register_whenEmailExistsRemotely_failsWithEmailErrorAndDoesNotCallOnSuccess() {
        val fakeRepo = FakeUserRepository(remoteTakenEmails = mutableSetOf("existente@gmail.com"))
        val viewModel = RegisterViewModel(fakeRepo)
        var successCalled = false

        viewModel.onUsernameChanged("nuevoUsuario")
        viewModel.onEmailChanged("EXISTENTE@GMAIL.COM")
        viewModel.onPasswordChanged("Clave123")
        viewModel.onConfirmPasswordChanged("Clave123")

        viewModel.register { successCalled = true }

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
        assertEquals("El correo ya está registrado", viewModel.emailError.value)
    }

    @Test
    fun register_whenUsernameExistsRemotely_failsWithUsernameErrorAndDoesNotCallOnSuccess() {
        val fakeRepo = FakeUserRepository(remoteTakenUsernames = mutableSetOf("maria"))
        val viewModel = RegisterViewModel(fakeRepo)
        var successCalled = false

        viewModel.onUsernameChanged("Maria")
        viewModel.onEmailChanged("maria_nueva@gmail.com")
        viewModel.onPasswordChanged("Clave123")
        viewModel.onConfirmPasswordChanged("Clave123")

        viewModel.register { successCalled = true }

        assertFalse(successCalled)
        assertFalse(viewModel.isLoading.value)
        assertEquals("Nombre no disponible / Nombre ya en uso", viewModel.usernameError.value)
    }

    // --- Item 4: Case normalization & consistent password handling ---

    @Test
    fun register_normalizesEmailToLowercase_andDoesNotTrimPassword() {
        val fakeRepo = FakeUserRepository()
        val viewModel = RegisterViewModel(fakeRepo)
        var registeredUser: String? = null

        viewModel.onUsernameChanged("  JuanDev  ")
        viewModel.onEmailChanged("Juan.Dev@Gmail.COM")
        viewModel.onPasswordChanged(" Clave123 ")
        viewModel.onConfirmPasswordChanged(" Clave123 ")

        viewModel.register { registeredUser = it }

        assertEquals("JuanDev", registeredUser)
        assertEquals("juan.dev@gmail.com", fakeRepo.lastRegisteredEmail)
        assertEquals(" Clave123 ", fakeRepo.lastRegisteredPassword)
    }

    @Test
    fun login_doesNotTrimPasswordSpaces_matchingRegisterBehavior() {
        val fakeRepo = FakeUserRepository()
        val viewModel = LoginViewModel(fakeRepo)
        var loggedInUser: String? = null

        viewModel.onEmailChanged("  juan.dev@gmail.com  ")
        viewModel.onPasswordChanged(" Clave123 ")

        viewModel.validateAndLogin { loggedInUser = it }

        assertEquals("juan.dev@gmail.com", loggedInUser)
        assertEquals("juan.dev@gmail.com", fakeRepo.lastLoginIdentifier)
        assertEquals(" Clave123 ", fakeRepo.lastLoginPassword)
    }

    @Test
    fun localUserDataSource_cacheAuthenticatedUser_ignoresEmptyEmail() {
        LocalUserDataSource.cacheAuthenticatedUser("test_user_audit", "", "Secret1")
        assertTrue(LocalUserDataSource.isUsernameTaken("test_user_audit"))
        assertFalse(LocalUserDataSource.isEmailRegistered(""))
    }

    // --- Item 5: Complete logout & clearing residual form fields ---

    @Test
    fun mainViewModel_onLogout_callsRepositoryLogoutAndReturnsToLogin() {
        val fakeRepo = FakeUserRepository()
        val mainViewModel = MainViewModel(
            connectionRepository = NoOpFirebaseConnectionRepository(),
            userRepository = fakeRepo
        )

        mainViewModel.onLoginSuccess("JuanDev")
        assertEquals(AuthState.MAIN, mainViewModel.uiState.value.authState)
        assertEquals("JuanDev", mainViewModel.uiState.value.currentUser)

        mainViewModel.onLogout()

        assertEquals(1, fakeRepo.logoutCallCount)
        assertEquals(AuthState.LOGIN, mainViewModel.uiState.value.authState)
        assertNull(mainViewModel.uiState.value.currentUser)
    }

    @Test
    fun loginViewModel_clearsResidualFieldsAfterSuccessfulLogin() {
        val fakeRepo = FakeUserRepository()
        val viewModel = LoginViewModel(fakeRepo)

        viewModel.onEmailChanged("juan@gmail.com")
        viewModel.onPasswordChanged("Clave123")
        viewModel.validateAndLogin {}

        assertEquals("", viewModel.email.value)
        assertEquals("", viewModel.password.value)
        assertNull(viewModel.errorMessage.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun registerViewModel_clearsResidualFieldsAfterSuccessfulRegistration() {
        val fakeRepo = FakeUserRepository()
        val viewModel = RegisterViewModel(fakeRepo)

        viewModel.onUsernameChanged("ana_dev")
        viewModel.onEmailChanged("ana@gmail.com")
        viewModel.onPasswordChanged("Clave123")
        viewModel.onConfirmPasswordChanged("Clave123")
        viewModel.register {}

        assertEquals("", viewModel.username.value)
        assertEquals("", viewModel.email.value)
        assertEquals("", viewModel.password.value)
        assertEquals("", viewModel.confirmPassword.value)
        assertNull(viewModel.generalError.value)
        assertFalse(viewModel.isLoading.value)
    }

    @Test
    fun mainViewModel_restoresActiveSessionOnInit() {
        val fakeRepo = FakeUserRepository(persistedUser = "MariaDev")
        val mainViewModel = MainViewModel(
            connectionRepository = NoOpFirebaseConnectionRepository(),
            userRepository = fakeRepo
        )

        assertEquals(AuthState.MAIN, mainViewModel.uiState.value.authState)
        assertEquals("MariaDev", mainViewModel.uiState.value.currentUser)
    }

    @Test
    fun registerViewModel_trimsEmailBeforeRegexValidation() {
        val fakeRepo = FakeUserRepository()
        val viewModel = RegisterViewModel(fakeRepo)

        viewModel.onEmailChanged("  usuario@gmail.com  ")

        assertNull(viewModel.emailError.value)
    }
}
