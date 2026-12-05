package com.example.proyectofinal.model

data class ForumPost(
    val id: Long,
    val title: String,
    val author: String,
    val subject: String,
    val content: String,
    val timeAgo: String,
    val comments: List<String> = emptyList()
)
