package com.example.proyectofinal.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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
        onSuccess: (String) -> Unit
    )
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
        val cleanId = identifier.lowercase()

        // Local check first (admin/quick fallback)
        if (LocalUserDataSource.validateLogin(cleanId, password)) {
            onSuccess(identifier)
            return
        }

        val db = Firebase.firestore
        db.collection("users")
            .whereEqualTo("email", cleanId)
            .get()
            .addOnSuccessListener { querySnapshot ->
                if (!querySnapshot.isEmpty) {
                    val userDoc = querySnapshot.documents[0]
                    val storedPass = userDoc.getString("password")
                    val username = userDoc.getString("username") ?: identifier
                    if (storedPass == password) {
                        LocalUserDataSource.registerUser(username, cleanId, password)
                        onSuccess(username)
                        return@addOnSuccessListener
                    }
                }

                // Search by username
                db.collection("users")
                    .whereEqualTo("username", identifier)
                    .get()
                    .addOnSuccessListener { usernameSnapshot ->
                        if (!usernameSnapshot.isEmpty) {
                            val userDoc = usernameSnapshot.documents[0]
                            val storedPass = userDoc.getString("password")
                            val username = userDoc.getString("username") ?: identifier
                            if (storedPass == password) {
                                LocalUserDataSource.registerUser(username, cleanId, password)
                                onSuccess(username)
                                return@addOnSuccessListener
                            }
                        }

                        // Try Firebase auth if email format
                        try {
                            Firebase.auth.signInWithEmailAndPassword(identifier, password)
                                .addOnSuccessListener { authResult ->
                                    onSuccess(authResult.user?.displayName ?: identifier)
                                }
                                .addOnFailureListener {
                                    onError("Usuario/Correo o contraseña incorrectos")
                                }
                        } catch (e: Exception) {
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

    override fun register(
        username: String,
        email: String,
        password: String,
        onSuccess: (String) -> Unit
    ) {
        val db = Firebase.firestore
        val userData = hashMapOf<String, Any>(
            "username" to username,
            "email" to email,
            "password" to password,
            "createdAt" to System.currentTimeMillis()
        )
        val docId = email.lowercase()

        try {
            Firebase.auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener { authTask ->
                    val uid = if (authTask.isSuccessful) authTask.result?.user?.uid ?: docId else docId
                    userData["uid"] = uid

                    db.collection("users").document(uid).set(userData)
                        .addOnCompleteListener {
                            LocalUserDataSource.registerUser(username, email, password)
                            onSuccess(username)
                        }
                }
        } catch (e: Exception) {
            Log.e("FirebaseUserRepository", "Firebase Auth error, guardando en Firestore directamente", e)
            db.collection("users").document(docId).set(userData)
                .addOnCompleteListener {
                    LocalUserDataSource.registerUser(username, email, password)
                    onSuccess(username)
                }
        }
    }
}
