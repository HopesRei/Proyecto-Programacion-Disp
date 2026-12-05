package com.example.proyectofinal.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

interface UserRepository {
    fun getCurrentUser(): String? = null
    fun isUsernameTaken(username: String): Boolean
    fun isEmailRegistered(email: String): Boolean
    fun login(
        identifier: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )
    fun register(
        username: String,
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    )
    fun logout()
}

class FirebaseUserRepository(
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
) : UserRepository {

    override fun getCurrentUser(): String? {
        return try {
            val user = Firebase.auth.currentUser ?: return null
            user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.e(TAG, "Error consultando sesión actual", e)
            null
        }
    }

    override fun isUsernameTaken(username: String): Boolean {
        return LocalUserDataSource.isUsernameTaken(username)
    }

    override fun isEmailRegistered(email: String): Boolean {
        return LocalUserDataSource.isEmailRegistered(email)
    }

    override fun login(
        identifier: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanId = identifier.trim()
        val cleanIdLower = cleanId.lowercase()

        // Local check fallback (for offline cached/demo accounts)
        if (LocalUserDataSource.validateLogin(cleanIdLower, password)) {
            onSuccess(cleanId)
            return
        }

        scope.launch {
            try {
                val resolvedEmail = resolveEmailForLogin(cleanIdLower)
                if (resolvedEmail.isNullOrBlank()) {
                    onError("Usuario/Correo o contraseña incorrectos")
                    return@launch
                }

                val authResult = Firebase.auth
                    .signInWithEmailAndPassword(resolvedEmail, password)
                    .await()

                val firebaseUser = authResult.user
                val username = fetchAuthenticatedUsername(
                    uid = firebaseUser?.uid,
                    fallback = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: cleanId
                )

                LocalUserDataSource.cacheAuthenticatedUser(username, resolvedEmail, password)
                onSuccess(username)
            } catch (e: Exception) {
                Log.e(TAG, "Error en login", e)
                val message = when (e) {
                    is FirebaseNetworkException -> "Sin conexión a internet. Intenta de nuevo."
                    is FirebaseAuthInvalidCredentialsException,
                    is FirebaseAuthInvalidUserException -> "Usuario/Correo o contraseña incorrectos"
                    else -> "Usuario/Correo o contraseña incorrectos"
                }
                onError(message)
            }
        }
    }

    /**
     * Resolves an identifier to an email without querying the private `users` collection.
     * - If the identifier is already an email, returns it directly.
     * - Otherwise, looks up the minimal public `usernames/{usernameLower}` document.
     */
    private suspend fun resolveEmailForLogin(cleanIdLower: String): String? {
        if (cleanIdLower.contains("@")) {
            return cleanIdLower
        }
        val usernameDoc = Firebase.firestore
            .collection(COLLECTION_USERNAMES)
            .document(cleanIdLower)
            .get()
            .await()

        return if (usernameDoc.exists()) {
            usernameDoc.getString("email")?.trim()?.lowercase()
        } else {
            null
        }
    }

    /**
     * Reads the user's own profile document after Firebase Auth has succeeded.
     */
    private suspend fun fetchAuthenticatedUsername(uid: String?, fallback: String): String {
        if (uid.isNullOrBlank()) return fallback
        return try {
            val profileDoc = Firebase.firestore
                .collection(COLLECTION_USERS)
                .document(uid)
                .get()
                .await()
            profileDoc.getString("username")?.takeIf { it.isNotBlank() } ?: fallback
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo leer perfil del usuario autenticado, usando fallback", e)
            fallback
        }
    }

    override fun register(
        username: String,
        email: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanUsername = username.trim()
        val cleanUsernameLower = cleanUsername.lowercase()
        val cleanEmail = email.trim().lowercase()

        if (LocalUserDataSource.isUsernameTaken(cleanUsernameLower)) {
            onError("Nombre no disponible / Nombre ya en uso")
            return
        }
        if (LocalUserDataSource.isEmailRegistered(cleanEmail)) {
            onError("El correo ya está registrado")
            return
        }

        scope.launch {
            val db = Firebase.firestore
            try {
                // 1. Validate username uniqueness against minimal public `usernames` collection
                val usernameDoc = db.collection(COLLECTION_USERNAMES)
                    .document(cleanUsernameLower)
                    .get()
                    .await()

                if (usernameDoc.exists()) {
                    onError("Nombre no disponible / Nombre ya en uso")
                    return@launch
                }

                // 2. Create account in Firebase Auth (validates email uniqueness atomically)
                val authResult = Firebase.auth
                    .createUserWithEmailAndPassword(cleanEmail, password)
                    .await()

                val firebaseUser = authResult.user
                val uid = firebaseUser?.uid
                if (uid == null) {
                    onError("No se pudo crear el usuario en autenticación")
                    return@launch
                }

                // 3. Persist displayName in Firebase Auth profile for fast session restoration
                try {
                    val profileUpdates = userProfileChangeRequest {
                        displayName = cleanUsername
                    }
                    firebaseUser.updateProfile(profileUpdates).await()
                } catch (e: Exception) {
                    Log.w(TAG, "No se pudo actualizar displayName en FirebaseAuth", e)
                }

                // 4. Persist private profile (without password) and minimal username lookup in a batch
                val userData = hashMapOf<String, Any>(
                    "uid" to uid,
                    "username" to cleanUsername,
                    "usernameLower" to cleanUsernameLower,
                    "email" to cleanEmail,
                    "createdAt" to System.currentTimeMillis()
                )
                val usernameLookup = hashMapOf<String, Any>(
                    "uid" to uid,
                    "username" to cleanUsername,
                    "email" to cleanEmail
                )

                try {
                    val batch = db.batch()
                    batch.set(db.collection(COLLECTION_USERS).document(uid), userData)
                    batch.set(db.collection(COLLECTION_USERNAMES).document(cleanUsernameLower), usernameLookup)
                    batch.commit().await()
                } catch (e: Exception) {
                    Log.e(TAG, "Error guardando perfil en Firestore, revirtiendo cuenta Auth", e)
                    runCatching { firebaseUser.delete().await() }
                    onError("Error al guardar el perfil en la base de datos")
                    return@launch
                }

                LocalUserDataSource.registerUser(cleanUsername, cleanEmail, password)
                onSuccess(cleanUsername)
            } catch (e: Exception) {
                Log.e(TAG, "Error al registrar usuario", e)
                val message = when (e) {
                    is FirebaseAuthUserCollisionException -> "El correo ya está registrado"
                    is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
                    is FirebaseAuthInvalidCredentialsException -> "Formato de correo inválido"
                    is FirebaseNetworkException -> "Sin conexión a internet. Intenta de nuevo."
                    else -> "Error al registrar cuenta: ${e.localizedMessage ?: "intenta de nuevo"}"
                }
                onError(message)
            }
        }
    }

    override fun logout() {
        try {
            Firebase.auth.signOut()
        } catch (e: Exception) {
            Log.e(TAG, "Error al cerrar sesión en Firebase Auth", e)
        }
    }

    companion object {
        private const val TAG = "FirebaseUserRepository"
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_USERNAMES = "usernames"
    }
}
