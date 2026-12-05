package com.example.proyectofinal.model

data class TutoringSession(
    val id: Long,
    val tutorName: String,
    val subject: String,
    val schedule: String,
    val location: String,
    val capacity: Int = 15,
    val enrolled: Int = 5,
    val isEnrolled: Boolean = false,
    val enrolledUsers: List<String> = emptyList()
)
