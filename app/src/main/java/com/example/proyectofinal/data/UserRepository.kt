package com.example.proyectofinal.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.firestore

interface UserRepository {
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

class FirebaseUserRepository : UserRepository {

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

        // Local check first (admin/quick fallback)
        if (LocalUserDataSource.validateLogin(cleanIdLower, password)) {
            onSuccess(cleanId)
            return
        }

        val db = Firebase.firestore
        db.collection("users")
            .whereEqualTo("email", cleanIdLower)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val userDoc = querySnapshot.documents[0]
                    if (authenticateFromDoc(userDoc, password, onSuccess, onError)) {
                        return@addOnSuccessListener
                    }
                }

                // Search by normalized username first
                db.collection("users")
                    .whereEqualTo("usernameLower", cleanIdLower)
                    .get()
                    .addOnSuccessListener { lowerSnapshot ->
                        if (!lowerSnapshot.isEmpty) {
                            val userDoc = lowerSnapshot.documents[0]
                            if (authenticateFromDoc(userDoc, password, onSuccess, onError)) {
                                return@addOnSuccessListener
                            }
                        }

                        // Fallback for legacy documents without usernameLower
                        db.collection("users")
                            .whereEqualTo("username", cleanId)
                            .get()
                            .addOnSuccessListener { usernameSnapshot ->
                                if (!usernameSnapshot.isEmpty) {
                                    val userDoc = usernameSnapshot.documents[0]
                                    if (authenticateFromDoc(userDoc, password, onSuccess, onError)) {
                                        return@addOnSuccessListener
                                    }
                                }

                                // Try Firebase Auth directly if identifier is an email
                                signInWithFirebaseAuth(cleanIdLower, password, cleanId, onSuccess, onError)
                            }
                            .addOnFailureListener {
                                onError("Usuario/Correo o contraseña incorrectos")
                            }
                    }
                    .addOnFailureListener {
                        onError("Usuario/Correo o contraseña incorrectos")
                    }
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseUserRepository", "Error Firestore query", e)
                onError("Error al conectar con la base de datos")
            }
    }

    private fun authenticateFromDoc(
        userDoc: DocumentSnapshot,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ): Boolean {
        val storedPass = userDoc.getString("password")
        val storedEmail = userDoc.getString("email")?.trim()?.lowercase().orEmpty()
        val username = userDoc.getString("username") ?: storedEmail

        if (storedPass == password) {
            LocalUserDataSource.cacheAuthenticatedUser(username, storedEmail, password)
            if (storedEmail.isNotEmpty()) {
                // Keep Firebase Auth session in sync when possible
                Firebase.auth.signInWithEmailAndPassword(storedEmail, password)
                    .addOnCompleteListener {
                        onSuccess(username)
                    }
            } else {
                onSuccess(username)
            }
            return true
        }

        if (storedEmail.isNotEmpty()) {
            signInWithFirebaseAuth(storedEmail, password, username, onSuccess, onError)
            return true
        }

        return false
    }

    private fun signInWithFirebaseAuth(
        email: String,
        password: String,
        fallbackUsername: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        try {
            Firebase.auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { authResult ->
                    val displayName = authResult.user?.displayName?.takeIf { it.isNotBlank() } ?: fallbackUsername
                    LocalUserDataSource.cacheAuthenticatedUser(displayName, email, password)
                    onSuccess(displayName)
                }
                .addOnFailureListener {
                    onError("Usuario/Correo o contraseña incorrectos")
                }
        } catch (e: Exception) {
            onError("Usuario/Correo o contraseña incorrectos")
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

        val db = Firebase.firestore

        // 1. Validate duplicates against Firestore before creating the account
        db.collection("users")
            .whereEqualTo("email", cleanEmail)
            .get()
            .addOnSuccessListener { emailSnapshot ->
                if (!emailSnapshot.isEmpty) {
                    onError("El correo ya está registrado")
                    return@addOnSuccessListener
                }

                db.collection("users")
                    .whereEqualTo("usernameLower", cleanUsernameLower)
                    .get()
                    .addOnSuccessListener { usernameLowerSnapshot ->
                        if (!usernameLowerSnapshot.isEmpty) {
                            onError("Nombre no disponible / Nombre ya en uso")
                            return@addOnSuccessListener
                        }

                        // Legacy check for documents without usernameLower
                        db.collection("users")
                            .whereEqualTo("username", cleanUsername)
                            .get()
                            .addOnSuccessListener { legacyUsernameSnapshot ->
                                if (!legacyUsernameSnapshot.isEmpty) {
                                    onError("Nombre no disponible / Nombre ya en uso")
                                    return@addOnSuccessListener
                                }

                                // 2. Create user in Firebase Auth and persist profile in Firestore
                                createFirebaseAuthAndProfile(
                                    cleanUsername = cleanUsername,
                                    cleanUsernameLower = cleanUsernameLower,
                                    cleanEmail = cleanEmail,
                                    password = password,
                                    onSuccess = onSuccess,
                                    onError = onError
                                )
                            }
                            .addOnFailureListener { e ->
                                Log.e("FirebaseUserRepository", "Error validando usuario en Firestore", e)
                                onError("Error al conectar con la base de datos. Verifica tu conexión.")
                            }
                    }
                    .addOnFailureListener { e ->
                        Log.e("FirebaseUserRepository", "Error validando usuario en Firestore", e)
                        onError("Error al conectar con la base de datos. Verifica tu conexión.")
                    }
            }
            .addOnFailureListener { e ->
                Log.e("FirebaseUserRepository", "Error validando correo en Firestore", e)
                onError("Error al conectar con la base de datos. Verifica tu conexión.")
            }
    }

    private fun createFirebaseAuthAndProfile(
        cleanUsername: String,
        cleanUsernameLower: String,
        cleanEmail: String,
        password: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val db = Firebase.firestore
        try {
            Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password)
                .addOnSuccessListener { authResult ->
                    val firebaseUser = authResult.user
                    val uid = firebaseUser?.uid
                    if (uid == null) {
                        onError("No se pudo crear el usuario en autenticación")
                        return@addOnSuccessListener
                    }

                    val userData = hashMapOf<String, Any>(
                        "uid" to uid,
                        "username" to cleanUsername,
                        "usernameLower" to cleanUsernameLower,
                        "email" to cleanEmail,
                        "password" to password,
                        "createdAt" to System.currentTimeMillis()
                    )

                    db.collection("users").document(uid).set(userData)
                        .addOnSuccessListener {
                            LocalUserDataSource.registerUser(cleanUsername, cleanEmail, password)
                            onSuccess(cleanUsername)
                        }
                        .addOnFailureListener { e ->
                            Log.e("FirebaseUserRepository", "Error guardando perfil en Firestore", e)
                            // Roll back Auth account to avoid orphaned credentials
                            firebaseUser.delete()
                            onError("Error al guardar el perfil en la base de datos")
                        }
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseUserRepository", "Error en Firebase Auth al registrar", e)
                    val message = when (e) {
                        is FirebaseAuthUserCollisionException -> "El correo ya está registrado"
                        is FirebaseAuthWeakPasswordException -> "La contraseña es demasiado débil"
                        is FirebaseAuthInvalidCredentialsException -> "Formato de correo inválido"
                        is FirebaseNetworkException -> "Sin conexión a internet. Intenta de nuevo."
                        else -> "Error al registrar cuenta: ${e.localizedMessage ?: "intenta de nuevo"}"
                    }
                    onError(message)
                }
        } catch (e: Exception) {
            Log.e("FirebaseUserRepository", "Excepción al registrar usuario", e)
            onError("Error al registrar cuenta: ${e.localizedMessage ?: "intenta de nuevo"}")
        }
    }

    override fun logout() {
        try {
            Firebase.auth.signOut()
        } catch (e: Exception) {
            Log.e("FirebaseUserRepository", "Error al cerrar sesión en Firebase Auth", e)
        }
    }
}
