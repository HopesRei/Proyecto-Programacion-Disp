package com.example.proyectofinal.data

object LocalUserDataSource {
    private val usersMap = mutableMapOf(
        "admin" to "Admin123",
        "admin@gmail.com" to "Admin123"
    )
    private val registeredEmails = mutableSetOf("admin@gmail.com")

    fun isUsernameTaken(username: String): Boolean {
        return usersMap.containsKey(username.trim().lowercase())
    }

    fun isEmailRegistered(email: String): Boolean {
        return registeredEmails.contains(email.trim().lowercase())
    }

    fun registerUser(username: String, email: String, pass: String): Boolean {
        val cleanUser = username.trim().lowercase()
        val cleanEmail = email.trim().lowercase()
        if (isUsernameTaken(cleanUser) || isEmailRegistered(cleanEmail)) {
            return false
        }
        usersMap[cleanUser] = pass
        usersMap[cleanEmail] = pass
        registeredEmails.add(cleanEmail)
        return true
    }

    fun validateLogin(identifier: String, pass: String): Boolean {
        val cleanId = identifier.trim().lowercase()
        return usersMap[cleanId] == pass
    }
}
