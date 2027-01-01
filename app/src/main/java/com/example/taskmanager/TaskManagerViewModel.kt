package com.example.taskmanager

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TaskManagerViewModel(private val context: Context) : ViewModel() {

    private val repository = SystemRepository(context)
    private val _processState = MutableStateFlow<List<ProcessMetric>>(emptyList())
    val processState: StateFlow<List<ProcessMetric>> = _processState

    private val _systemMetricsHistory = MutableStateFlow<List<SystemMetrics>>(emptyList())
    val systemMetricsHistory: StateFlow<List<SystemMetrics>> = _systemMetricsHistory

    // Track permission state dynamically
    val hasPermission = mutableStateOf(false)

    init {
        checkAndStartTelemetry()
    }

    fun checkAndStartTelemetry() {
        hasPermission.value = checkUsageStatsPermission()
        if (hasPermission.value) {
            startLiveTelemetry()
        }
    }

    private fun startLiveTelemetry() {
        viewModelScope.launch {
            while (true) {
                // Only update if we still have permission
                if (checkUsageStatsPermission()) {
                    val currentSelection = _processState.value.filter { it.isSelected }.map { it.packageName }.toSet()
                    _processState.value = repository.fetchRunningProcesses().map {
                        if (currentSelection.contains(it.packageName)) it.copy(isSelected = true) else it
                    }

                    val newMetric = repository.fetchSystemMetrics()
                    _systemMetricsHistory.value = (_systemMetricsHistory.value + newMetric).takeLast(20) // Keep last 20 ticks
                } else {
                    hasPermission.value = false
                    break
                }
                delay(3000) // Medium refresh rate (3 seconds)
            }
        }
    }

    fun toggleSelection(packageName: String) {
        _processState.value = _processState.value.map {
            if (it.packageName == packageName) it.copy(isSelected = !it.isSelected) else it
        }
    }

    fun terminateSelectedProcesses() {
        viewModelScope.launch {
            val selectedApps = _processState.value.filter { it.isSelected }
            for (app in selectedApps) {
                terminateProcess(app.packageName)
            }
            // Clear selection after triggering kill
            _processState.value = _processState.value.map {
                if (it.isSelected) it.copy(isSelected = false) else it
            }
        }
    }

    fun terminateProcess(packageName: String) {
        viewModelScope.launch {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }

    private fun checkUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}