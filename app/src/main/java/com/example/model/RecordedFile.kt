package com.example.model

data class RecordedFile(
    val name: String,
    val path: String,
    val sizeString: String,
    val dateString: String,
    val sizeBytes: Long
)
