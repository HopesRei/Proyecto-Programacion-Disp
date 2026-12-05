package com.example.proyectofinal.model

data class NoticeItem(
    val id: Long,
    val title: String,
    val category: String,
    val dateRange: String,
    val description: String,
    val priority: String
)
