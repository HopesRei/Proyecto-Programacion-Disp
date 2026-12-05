package com.example.proyectofinal.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.firestore

interface FirebaseConnectionRepository {
    fun testConnection(onStatusMessage: (String) -> Unit)
}

class DefaultFirebaseConnectionRepository : FirebaseConnectionRepository {

    override fun testConnection(onStatusMessage: (String) -> Unit) {
        try {
            val app = FirebaseApp.getInstance()
            Log.d("FirebaseTest", "FirebaseApp listo: ${app.name}")
            onStatusMessage("⚡ Verificando conexión a Firebase...")

            val testDoc = mapOf(
                "status" to "Conectado",
                "timestamp" to System.currentTimeMillis().toString()
            )

            Firebase.firestore.collection("test_conexion").document("ping")
                .set(testDoc)
                .addOnSuccessListener {
                    Log.d("FirebaseTest", "¡Conexión exitosa a Firestore!")
                    onStatusMessage("🔥 ¡Conexión exitosa a Firebase Firestore!")
                }
                .addOnFailureListener { e ->
                    Log.e("FirebaseTest", "Error al conectar a Firestore", e)
                    onStatusMessage("❌ Error Firestore: ${e.localizedMessage}")
                }
        } catch (e: Exception) {
            Log.e("FirebaseTest", "Error al inicializar Firebase", e)
            onStatusMessage("❌ Error Firebase: ${e.localizedMessage}")
        }
    }
}
