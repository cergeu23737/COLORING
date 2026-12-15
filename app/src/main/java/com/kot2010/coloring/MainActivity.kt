package com.kot2010.coloring

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    private var shizukuReady by mutableStateOf(false)
    private var shizukuGranted by mutableStateOf(false)

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_REQUEST_CODE) {
                shizukuGranted = grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED
                refreshShizukuState()
            }
        }

    private val binderListener = Shizuku.OnBinderReceivedListener {
        refreshShizukuState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderListener)
        refreshShizukuState()

        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                var selectedMode by remember { mutableStateOf("Custom") }
                var serviceResult by remember { mutableStateOf("системный интерфейс ещё не проверен") }
                var selectedColor by remember { mutableStateOf(Color(0xFF6750A4)) }
                val palette = listOf(
                    Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00),
                    Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF007AFF),
                    Color(0xFF5856D6), Color(0xFFAF52DE), Color(0xFFFFFFFF)
                )

                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("COLORING", style = MaterialTheme.typography.headlineLarge)
                        Text("RGB-кольцо камеры · Redmi 17 4G")

                        Card(shape = RoundedCornerShape(20.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Shizuku", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when {
                                        !shizukuReady -> "не запущен"
                                        shizukuGranted -> "доступ разрешён"
                                        else -> "ожидает разрешения"
                                    }
                                )
                                if (shizukuReady && !shizukuGranted) {
                                    Button(onClick = { requestShizukuPermission() }) {
                                        Text("разрешить доступ")
                                    }
                                }
                                if (shizukuGranted) {
                                    Button(onClick = {
                                        inspectLightServices { result -> serviceResult = result }
                                    }) {
                                        Text("проверить API кольца")
                                    }
                                    Text(serviceResult, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Text("режим", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Always On", "Adaptive").forEach { mode ->
                                Button(
                                    onClick = { selectedMode = mode },
                                    modifier = Modifier.weight(1f),
                                    enabled = selectedMode != mode
                                ) { Text(mode) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Custom", "Off").forEach { mode ->
                                Button(
                                    onClick = { selectedMode = mode },
                                    modifier = Modifier.weight(1f),
                                    enabled = selectedMode != mode
                                ) { Text(mode) }
                            }
                        }

                        if (selectedMode != "Off") {
                            Text("цвет", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                palette.take(5).forEach { color ->
                                    ColorSwatch(color, selectedColor == color) { selectedColor = color }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                palette.drop(5).forEach { color ->
                                    ColorSwatch(color, selectedColor == color) { selectedColor = color }
                                }
                            }
                            Text(
                                if (selectedMode == "Adaptive")
                                    "Adaptive будет брать общий цвет из верхней части экрана."
                                else
                                    "выбранный цвет: #%06X".format(selectedColor.value.toLong() and 0xFFFFFF),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.size(2.dp))
                        Text(
                            "прототип: Shizuku подключён, но системная команда кольцу ещё проверяется.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "экономия ресурсов: без постоянного сервиса в Always On / Custom / Off; " +
                                "Adaptive будет редко читать маленький участок экрана.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            refreshShizukuState()
            return
        }
        if (Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            shizukuGranted = true
        } else {
            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
        }
    }

    private fun inspectLightServices(onResult: (String) -> Unit) {
        if (!shizukuGranted) {
            onResult("сначала разреши доступ Shizuku")
            return
        }
        Thread {
            val result = runCatching {
                fun readCommand(vararg command: String): String {
                    val process = Shizuku.newProcess(command, null, null)
                    val output = process.inputStream.bufferedReader().use { it.readText().trim() }
                    process.waitFor()
                    return output
                }
                val device = readCommand("getprop", "ro.product.device")
                val build = readCommand("getprop", "ro.build.version.incremental")
                val services = readCommand("service", "list")
                val matches = services.lineSequence().filter { line ->
                    val value = line.lowercase()
                    value.contains("light") || value.contains("led") ||
                        value.contains("lamp") || value.contains("rgb") ||
                        value.contains("miui")
                }.toList()
                buildString {
                    appendLine("устройство: ${device.ifBlank { "неизвестно" }}")
                    appendLine("сборка: ${build.ifBlank { "неизвестна" }}")
                    append(if (matches.isEmpty()) "подходящие службы не найдены" else matches.joinToString("\n"))
                }
            }.getOrElse { error -> "ошибка проверки: ${error.javaClass.simpleName}" }
            runOnUiThread { onResult(result) }
        }.start()
    }

    private fun refreshShizukuState() {
        shizukuReady = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        shizukuGranted = shizukuReady && runCatching {
            Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        Shizuku.removeBinderReceivedListener(binderListener)
        super.onDestroy()
    }

    companion object {
        private const val SHIZUKU_REQUEST_CODE = 1001
    }
}

@androidx.compose.runtime.Composable
private fun ColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            .clickable(onClick = onClick)
    )
}
