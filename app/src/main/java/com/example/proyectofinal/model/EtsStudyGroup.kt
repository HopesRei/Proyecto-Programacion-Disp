package com.example.proyectofinal.model

data class EtsStudyGroup(
    val id: Long,
    val name: String,
    val subject: String,
    val createdBy: String,
    val schedule: String,
    val modality: String = "Presencial",
    val description: String,
    val maxMembers: Int = 10,
    val members: List<String> = emptyList(),
    val isJoined: Boolean = false,
    val confirmedAttendees: List<String> = emptyList(),
    val coordinationMessages: List<String> = emptyList()
)
