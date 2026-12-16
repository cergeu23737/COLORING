package com.kot2010.coloring

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    private var diagnosticText by mutableStateOf("диагностика ещё не запускалась")
    private var hardwareStatus by mutableStateOf("выбери режим и цвет")

    private val permissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == SHIZUKU_REQUEST_CODE) {
            shizukuGranted = grantResult == PackageManager.PERMISSION_GRANTED
            refreshShizukuState()
        }
    }
    private val binderListener = Shizuku.OnBinderReceivedListener { refreshShizukuState() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Shizuku.addRequestPermissionResultListener(permissionListener)
        Shizuku.addBinderReceivedListener(binderListener)
        refreshShizukuState()

        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                var selectedMode by remember { mutableStateOf("Custom") }
                var selectedColor by remember { mutableStateOf(Color(0xFFFF3B30)) }
                val palette = listOf(
                    Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00),
                    Color(0xFF34C759), Color(0xFF00C7BE), Color(0xFF007AFF),
                    Color(0xFF5856D6), Color(0xFFAF52DE), Color.White
                )
                val captureLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK && result.data != null) {
                        val service = Intent(this@MainActivity, AdaptiveCaptureService::class.java).apply {
                            action = AdaptiveCaptureService.ACTION_START
                            putExtra(AdaptiveCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                            putExtra(AdaptiveCaptureService.EXTRA_RESULT_DATA, result.data)
                        }
                        androidx.core.content.ContextCompat.startForegroundService(this@MainActivity, service)
                        hardwareStatus = "Adaptive включён: цвет верхней части экрана обновляется примерно раз в секунду"
                    } else {
                        selectedMode = "Custom"
                        hardwareStatus = "захват экрана не разрешён; выбран Custom"
                    }
                }

                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("COLORING", style = MaterialTheme.typography.headlineLarge)
                        Text("RGB-кольцо камеры · Redmi 17 4G")

                        Card(shape = RoundedCornerShape(20.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Shizuku", style = MaterialTheme.typography.titleMedium)
                                Text(when {
                                    !shizukuReady -> "не запущен"
                                    shizukuGranted -> "доступ разрешён"
                                    else -> "ожидает разрешения"
                                })
                                if (shizukuReady && !shizukuGranted) {
                                    Button(onClick = { requestShizukuPermission() }) { Text("разрешить доступ") }
                                }
                            }
                        }

                        Text("режим", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Always On", "Adaptive").forEach { mode ->
                                Button(
                                    modifier = Modifier.weight(1f),
                                    enabled = selectedMode != mode,
                                    onClick = {
                                        if (!shizukuGranted) {
                                            hardwareStatus = "сначала разреши доступ Shizuku"
                                        } else if (mode == "Adaptive") {
                                            selectedMode = mode
                                            val manager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                                            captureLauncher.launch(manager.createScreenCaptureIntent())
                                        } else {
                                            stopAdaptiveCapture()
                                            selectedMode = mode
                                            applyRingColor(selectedColor)
                                        }
                                    }
                                ) { Text(mode) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Custom", "Off").forEach { mode ->
                                Button(
                                    modifier = Modifier.weight(1f),
                                    enabled = selectedMode != mode,
                                    onClick = {
                                        stopAdaptiveCapture()
                                        selectedMode = mode
                                        if (!shizukuGranted) hardwareStatus = "сначала разреши доступ Shizuku"
                                        else if (mode == "Off") applyRingColor(Color.Transparent)
                                        else applyRingColor(selectedColor)
                                    }
                                ) { Text(mode) }
                            }
                        }

                        if (selectedMode != "Off") {
                            Text("цвет", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                palette.take(5).forEach { color ->
                                    ColorSwatch(color, selectedColor == color) {
                                        selectedColor = color
                                        if (selectedMode != "Adaptive" && shizukuGranted) applyRingColor(color)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                palette.drop(5).forEach { color ->
                                    ColorSwatch(color, selectedColor == color) {
                                        selectedColor = color
                                        if (selectedMode != "Adaptive" && shizukuGranted) applyRingColor(color)
                                    }
                                }
                            }
                            Text(
                                if (selectedMode == "Adaptive") "Adaptive использует средний цвет верхних 12% экрана."
                                else "выбранный цвет: #%06X".format(selectedColor.value.toLong() and 0xFFFFFF),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Text(hardwareStatus, style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { runHardwareDiagnostic() }, enabled = shizukuGranted) {
                            Text("диагностика контроллера")
                        }
                        Text(diagnosticText, style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = {
                                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("COLORING diagnostic", diagnosticText))
                                Toast.makeText(this@MainActivity, "диагностика скопирована", Toast.LENGTH_SHORT).show()
                            },
                            enabled = diagnosticText != "диагностика ещё не запускалась"
                        ) { Text("копировать диагностику") }

                        Text(
                            "Adaptive требует системного разрешения на захват экрана. " +
                                "остальные режимы управляют кольцом напрямую через службу HyperOS.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }

    private fun applyRingColor(color: Color) {
        hardwareStatus = "отправляю команду кольцу…"
        Thread {
            val result = runCatching {
                MiuiLightsClient.setCameraRing(if (color == Color.Transparent) 0 else color.toArgb())
                if (color == Color.Transparent) "кольцо выключено"
                else "цвет применён: #%06X".format(color.toArgb().toLong() and 0xFFFFFF)
            }.getOrElse { "ошибка управления: ${it.javaClass.simpleName}: ${it.message}" }
            runOnUiThread { hardwareStatus = result }
        }.start()
    }

    private fun stopAdaptiveCapture() {
        stopService(Intent(this, AdaptiveCaptureService::class.java).setAction(AdaptiveCaptureService.ACTION_STOP))
    }

    private fun runHardwareDiagnostic() {
        diagnosticText = "читаю службы и параметры подсветки…"
        Thread {
            val shell = runCatching {
                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
                )
                method.isAccessible = true
                val process = method.invoke(
                    null,
                    arrayOf("sh", "-c", "echo DEVICE; getprop ro.product.device; getprop ro.build.version.incremental; getprop ro.build.version.sdk; echo LIGHT_SERVICES; service list | grep -Ei 'light|led|lamp|rgb|backlight'; echo SERVICE_CHECK; service check miui.lights.ILightsManager; echo LIGHT_SETTINGS; settings list system | grep -Ei 'light|led|lamp|rgb|backlight'"),
                    null, null
                ) as Process
                process.inputStream.bufferedReader().use { it.readText() }
            }.getOrElse { "ошибка диагностики: ${it.message}" }
            val binderInfo = runCatching {
                val binder = SystemServiceHelper.getSystemService("miui.lights.ILightsManager")
                    ?: error("MIUI lights service not found")
                BinderIntrospector.inspect(binder, binder.interfaceDescriptor ?: "descriptor unavailable")
            }.getOrElse { "MIUI_BINDER: ${it.message}" }
            runOnUiThread { diagnosticText = (shell + "\n\n" + binderInfo).take(12000) }
        }.start()
    }

    private fun requestShizukuPermission() {
        if (!Shizuku.pingBinder()) { refreshShizukuState(); return }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) shizukuGranted = true
        else Shizuku.requestPermission(SHIZUKU_REQUEST_CODE)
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

    companion object { private const val SHIZUKU_REQUEST_CODE = 1001 }
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(color)
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
            else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
            .clickable(onClick = onClick)
    )
}
