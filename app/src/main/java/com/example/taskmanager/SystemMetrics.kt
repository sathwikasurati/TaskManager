package com.example.taskmanager

data class SystemMetrics(
    val cpuUsage: Float,
    val ramUsage: Float,
    val batteryLevel: Float,
    val batteryHealth: String,
    val batteryCapacityMah: Int,
    val cpuModel: String,
    val gpuModel: String,
    val totalRamGb: Float,
    val availRamGb: Float,
    val coreUsages: List<Float>,
    val gpuUsage: Float,
    val networkDownloadSpeedMbps: Float,
    val networkUploadSpeedMbps: Float
)
