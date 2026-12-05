package com.example.proyectofinal.data

import android.util.Log
import com.google.firebase.FirebaseApp

interface FirebaseConnectionRepository {
    fun isFirebaseInitialized(): Boolean
}

class DefaultFirebaseConnectionRepository : FirebaseConnectionRepository {

    override fun isFirebaseInitialized(): Boolean {
        return try {
            val app = FirebaseApp.getInstance()
            Log.d("FirebaseConnection", "FirebaseApp inicializado: ${app.name}")
            true
        } catch (e: Exception) {
            Log.e("FirebaseConnection", "FirebaseApp no inicializado", e)
            false
        }
    }
}
