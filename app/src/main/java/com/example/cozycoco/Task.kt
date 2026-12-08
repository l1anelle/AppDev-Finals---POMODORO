package com.example.cozycoco

// One task
class Task(
    val id: String,
    var name: String,
    var minutes: Int,
    var isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
