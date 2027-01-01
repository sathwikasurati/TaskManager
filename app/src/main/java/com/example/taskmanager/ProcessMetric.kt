package com.example.taskmanager
data class ProcessMetric(
    val appName: String,
    val packageName: String,
    val cpuUsage: Int, // Measured as a percentage (0-100%)
    var isSelected: Boolean = false
)