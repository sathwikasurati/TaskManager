package com.example.taskmanager

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.taskmanager.ui.theme.*
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskManagerScreen(viewModel: TaskManagerViewModel) {
    val context = LocalContext.current
    val processes by viewModel.processState.collectAsState()
    val metricsHistory by viewModel.systemMetricsHistory.collectAsState()
    val hasPermission by viewModel.hasPermission
    val selectedCount = processes.count { it.isSelected }

    // Re-check permission status whenever the user returns to the app screen
    LaunchedEffect(Unit) {
        viewModel.checkAndStartTelemetry()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TaskManager +", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = ModernBlack)
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = hasPermission && selectedCount > 0,
                enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(300)),
                exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(300))
            ) {
                Surface(
                    color = Color.Transparent,
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Button(
                        onClick = { viewModel.terminateSelectedProcesses() },
                        colors = ButtonDefaults.buttonColors(containerColor = ModernError),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text("Force Stop Selected ($selectedCount)", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        },
        containerColor = ModernBlack
    ) { padding ->
        var selectedProcessForDialog by remember { mutableStateOf<ProcessMetric?>(null) }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!hasPermission) {
                // Setup / Request Permission State
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Usage Access Required",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "To monitor running applications and their active workloads, this app requires system telemetry tracking access.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }) {
                        Text("Grant System Permission")
                    }
                }
            } else if (processes.isEmpty()) {
                // Loading / Empty State if permission is granted but data hasn't arrived yet
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                // Process List State
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (metricsHistory.isNotEmpty()) {
                        item {
                            SystemMetricsDashboard(metricsHistory)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "Running Processes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = ModernAccent,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    items(processes, key = { it.packageName }) { process ->
                        ProcessCard(
                            process = process,
                            modifier = Modifier.animateItem(
                                placementSpec = tween(durationMillis = 1000)
                            ),
                            onCheckedChange = { viewModel.toggleSelection(process.packageName) },
                            onClick = { selectedProcessForDialog = process }
                        )
                    }
                }
            }
        }
        
        selectedProcessForDialog?.let { process ->
            ProcessDetailsDialog(
                process = process,
                onDismiss = { selectedProcessForDialog = null },
                onKill = { 
                    viewModel.terminateProcess(process.packageName)
                    selectedProcessForDialog = null
                }
            )
        }
    }
}

@Composable
fun ProcessDetailsDialog(process: ProcessMetric, onDismiss: () -> Unit, onKill: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable(onClick = onDismiss), contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.fillMaxWidth(0.9f).background(ModernDarkGray, RoundedCornerShape(20.dp)).padding(24.dp).clickable(enabled = false) {}) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(process.appName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text(process.packageName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("CPU Usage", style = MaterialTheme.typography.labelMedium, color = Color.LightGray)
                        Text("${process.cpuUsage}%", style = MaterialTheme.typography.titleLarge, color = ProgressOrange, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Priority", style = MaterialTheme.typography.labelMedium, color = Color.LightGray)
                        Text("High", style = MaterialTheme.typography.titleLarge, color = ProgressRed, fontWeight = FontWeight.Bold) // Mock
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = onKill,
                    colors = ButtonDefaults.buttonColors(containerColor = ModernError),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Force Kill Process", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SystemMetricsDashboard(metricsHistory: List<SystemMetrics>) {
    val currentMetrics = metricsHistory.last()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(listOf(GlassWhite, Color(0x08FFFFFF))),
                shape = RoundedCornerShape(20.dp)
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column {
            Text("System Status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
            
            Spacer(modifier = Modifier.height(8.dp))
            Text("SOC: ${currentMetrics.cpuModel.uppercase()} | GPU: ${currentMetrics.gpuModel}", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
            Text("RAM: ${String.format(Locale.US, "%.1f", currentMetrics.availRamGb)} GB free of ${String.format(Locale.US, "%.1f", currentMetrics.totalRamGb)} GB", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
            Text("BATTERY: ${currentMetrics.batteryHealth} | ${currentMetrics.batteryCapacityMah} mAh", style = MaterialTheme.typography.labelSmall, color = Color.LightGray)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricGraphItem("CPU", currentMetrics.cpuUsage, ProgressOrange, metricsHistory.map { it.cpuUsage })
                MetricGraphItem("GPU", currentMetrics.gpuUsage, ModernAccent, metricsHistory.map { it.gpuUsage })
                MetricGraphItem("RAM", currentMetrics.ramUsage, ProgressGreen, metricsHistory.map { it.ramUsage })
                MetricGraphItem("NET", currentMetrics.networkDownloadSpeedMbps, Color(0xFF64B5F6), metricsHistory.map { it.networkDownloadSpeedMbps }, "Mbps")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            Text("CPU Cores", style = MaterialTheme.typography.labelMedium, color = Color.White)
            Spacer(modifier = Modifier.height(8.dp))
            
            val chunkedCores = currentMetrics.coreUsages.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chunkedCores.forEachIndexed { rowIndex, coreRow ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        coreRow.forEachIndexed { colIndex, usage ->
                            val coreIndex = rowIndex * 4 + colIndex
                            CoreUsageItem(coreIndex = coreIndex, usage = usage, modifier = Modifier.weight(1f))
                        }
                        if (coreRow.size < 4) {
                            repeat(4 - coreRow.size) { Spacer(modifier = Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoreUsageItem(coreIndex: Int, usage: Float, modifier: Modifier) {
    val animatedUsage by animateFloatAsState(
        targetValue = usage / 100f,
        label = "coreUsage",
        animationSpec = tween(1000)
    )

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Core $coreIndex", style = MaterialTheme.typography.labelSmall, color = Color.Gray, fontSize = 10.sp)
        LinearProgressIndicator(
            progress = { animatedUsage },
            modifier = Modifier.fillMaxWidth().height(4.dp).padding(vertical = 2.dp),
            color = ProgressOrange,
            trackColor = GlassBorder
        )
        Text("${usage.toInt()}%", style = MaterialTheme.typography.labelSmall, color = Color.White, fontSize = 10.sp)
    }
}

@Composable
fun MetricGraphItem(label: String, currentValue: Float, color: Color, history: List<Float>, unit: String = "%") {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.Gray)
        Text(text = "${currentValue.toInt()}$unit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        Spacer(modifier = Modifier.height(8.dp))
        
        Canvas(modifier = Modifier.size(width = 80.dp, height = 40.dp)) {
            val maxHistory = 20
            val pointWidth = size.width / (maxHistory - 1)
            
            val path = Path()
            val drawHistory = history.takeLast(maxHistory)
            
            if (drawHistory.isNotEmpty()) {
                val startX = size.width - (drawHistory.size - 1) * pointWidth
                drawHistory.forEachIndexed { index, value ->
                    val x = startX + (index * pointWidth)
                    val y = size.height - (value / 100f * size.height)
                    
                    if (index == 0) path.moveTo(x, y)
                    else path.lineTo(x, y)
                }
                
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun ProcessCard(process: ProcessMetric, modifier: Modifier = Modifier, onCheckedChange: (Boolean) -> Unit, onClick: () -> Unit) {
    val progressColor by animateColorAsState(
        targetValue = when {
            process.cpuUsage > 70 -> ProgressRed
            process.cpuUsage > 40 -> ProgressOrange
            else -> ProgressGreen
        },
        label = "progressColor",
        animationSpec = tween(1000)
    )

    val animatedProgress by animateFloatAsState(
        targetValue = process.cpuUsage / 100f,
        label = "cpuProgress",
        animationSpec = tween(1000)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(
                brush = Brush.linearGradient(listOf(Color(0x15FFFFFF), Color(0x05FFFFFF))),
                shape = RoundedCornerShape(16.dp)
            )
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = process.isSelected,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(checkedColor = ModernAccent, checkmarkColor = ModernBlack)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(process.appName, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text(process.packageName, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    color = progressColor,
                    trackColor = Color(0x22FFFFFF)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = "${process.cpuUsage}%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = progressColor
            )
        }
    }
}