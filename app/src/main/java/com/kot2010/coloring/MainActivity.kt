package com.kot2010.coloring

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("COLORING", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "управление RGB-кольцом камеры · Redmi 17 4G",
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Card(shape = RoundedCornerShape(20.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("доступ Shizuku", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    when {
                                        !shizukuReady -> "Shizuku не запущен"
                                        shizukuGranted -> "разрешение получено"
                                        else -> "нужно разрешение"
                                    }
                                )
                                if (shizukuReady && !shizukuGranted) {
                                    Button(onClick = { requestShizukuPermission() }) {
                                        Text("выдать доступ")
                                    }
                                }
                            }
                        }

                        Text("режим подсветки", style = MaterialTheme.typography.titleMedium)
                        ModeCard("Always On", "постоянный выбранный цвет")
                        ModeCard("Adaptive", "цвет из верхней области экрана")
                        ModeCard("Custom", "ручной выбор цвета")
                        ModeCard("Off", "подсветка выключена")

                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "прототип интерфейса. команда управления кольцом ещё не подключена: " +
                                "сначала нужно подтвердить системный интерфейс HyperOS на самом устройстве.",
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
private fun ModeCard(title: String, description: String) {
    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
