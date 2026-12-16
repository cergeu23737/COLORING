package com.kot2010.coloring

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.widget.Toast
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku
import rikka.shizuku.SystemServiceHelper

class MainActivity : ComponentActivity() {
    private var shizukuReady by mutableStateOf(false)
    private var shizukuGranted by mutableStateOf(false)
    private var diagnosticText by mutableStateOf("нажми «найти контроллер кольца»")
    private var hardwareStatus by mutableStateOf("управление кольцом ещё не проверено на этой прошивке")

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_REQUEST_CODE) {
                shizukuGranted = grantResult == PackageManager.PERMISSION_GRANTED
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
                            }
                        }

                        Button(onClick = { runHardwareDiagnostic() }, enabled = shizukuGranted) {
                            Text("найти контроллер кольца")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { runRingCommand(0xFFFF0000.toInt(), "отправляю команду красного цвета…") },
                                enabled = shizukuGranted
                            ) { Text("тест: красный") }
                            Button(
                                onClick = { runRingCommand(0x00000000, "отправляю команду выключения…") },
                                enabled = shizukuGranted
                            ) { Text("выключить") }
                        }
                        Text(diagnosticText, style = MaterialTheme.typography.bodySmall)
                        Text(hardwareStatus, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = { copyDiagnosticText() },
                            enabled = diagnosticText != "нажми «найти контроллер кольца»" &&
                                diagnosticText != "читаю службы и параметры подсветки…"
                        ) {
                            Text("копировать результат")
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
                                    "Adaptive: чтение цвета экрана ещё не подключено."
                                else
                                    "выбранный цвет: #%06X".format(selectedColor.value.toLong() and 0xFFFFFF),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.size(2.dp))
                        Text(
                            "тестовая команда Xiaomi Binder добавлена; её фактическое действие " +
                                "нужно подтвердить на Redmi 17.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Always On и Adaptive пока не включены: сначала проверяем совместимость " +
                                "команды кольца с этой прошивкой.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    private fun runRingCommand(color: Int, progress: String) {
        hardwareStatus = progress
        Thread {
            val result = runCatching {
                MiuiLightsClient.setCameraRing(color)
                if (color == 0) "команда выключения принята службой"
                else "команда красного цвета принята службой"
            }.fold(
                onSuccess = { it },
                onFailure = { "ошибка управления: ${it.javaClass.simpleName}: ${it.message}" }
            )
            runOnUiThread { hardwareStatus = result }
        }.start()
    }

    private fun copyDiagnosticText() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("COLORING diagnostic", diagnosticText))
        Toast.makeText(this, "результат скопирован", Toast.LENGTH_SHORT).show()
    }

    private fun runHardwareDiagnostic() {
        diagnosticText = "читаю службы и параметры подсветки…"
        Thread {
            val result = runCatching {
                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )
                method.isAccessible = true
                val process = method.invoke(
                    null,
                    arrayOf("sh", "-c", "echo DEVICE; getprop ro.product.device; getprop ro.build.version.incremental; getprop ro.build.version.sdk; echo LIGHT_SERVICES; service list | grep -Ei 'light|led|lamp|rgb|backlight'; echo SERVICE_CHECK; service check miui.lights.ILightsManager; service check android.hardware.lights.ILightsManager; echo DUMPSYS_LIGHTS; dumpsys miui.lights.ILightsManager 2>&1 | head -c 12000; echo; echo DUMPSYS_ANDROID_LIGHTS; dumpsys lights 2>&1 | head -c 8000; echo; echo LIGHT_SETTINGS; settings list global | grep -Ei 'light|led|lamp|rgb|backlight'; settings list system | grep -Ei 'light|led|lamp|rgb|backlight'; echo LIGHT_PROPS; getprop | grep -Ei 'light|led|lamp|rgb|backlight'"),
                    null,
                    null
                ) as Process
                val output = process.inputStream.bufferedReader().use { it.readText() }
                val error = process.errorStream.bufferedReader().use { it.readText() }
                process.waitFor()
                (output + if (error.isBlank()) "" else "\n$error").ifBlank {
                    "совпадений не найдено; exit=${process.exitValue()}"
                }
            }.getOrElse { "ошибка диагностики: ${it.javaClass.simpleName}: ${it.message}" }
            val binderInfo = runCatching {
                val binder = SystemServiceHelper.getSystemService("miui.lights.ILightsManager")
                if (binder == null) {
                    "MIUI_BINDER\nservice binder: null"
                } else {
                    val descriptor = binder.interfaceDescriptor ?: "descriptor unavailable"
                    BinderIntrospector.inspect(binder, descriptor)
                }
            }.getOrElse { "MIUI_BINDER\ninspection error: ${it.javaClass.simpleName}: ${it.message}" }
            runOnUiThread { diagnosticText = (result + "\n\n" + binderInfo).take(12000) }
        }.start()
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) {
            refreshShizukuState()
            return
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            shizukuGranted = true
        } else {
            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
        }
    }

    private fun refreshShizukuState() {
        shizukuReady = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        shizukuGranted = shizukuReady && runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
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
