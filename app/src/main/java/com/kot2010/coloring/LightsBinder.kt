package com.kot2010.coloring

import android.content.pm.PackageManager
import android.os.Parcel
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

/**
 * Xiaomi ILightsManager client. The API was researched on another Xiaomi
 * device, so this call remains experimental until visually verified on leedsa.
 */
object LightsBinder {
    private const val DESCRIPTOR = "miui.lights.ILightsManager"
    private const val TX_SET_CUSTOM_LIGHT = 4
    private const val CAMERA_PACKAGE = "com.android.camera"
    private const val STYLE_CAMERA = 12

    fun setCameraRingColor(argb: Int): String {
        check(Shizuku.pingBinder()) { "Shizuku не запущен" }
        check(Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            "нет разрешения Shizuku"
        }

        val rawBinder = SystemServiceHelper.getSystemService(DESCRIPTOR)
            ?: error("служба $DESCRIPTOR не найдена")
        val binder = ShizukuBinderWrapper(rawBinder)
        check(binder.isBinderAlive) { "Binder службы подсветки недоступен" }

        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESCRIPTOR)
            data.writeInt(argb)
            data.writeInt(0) // flashMode: steady
            data.writeInt(500) // onMs
            data.writeInt(0) // offMs
            data.writeInt(0) // brightness mode
            data.writeString(CAMERA_PACKAGE)
            data.writeInt(STYLE_CAMERA)
            data.writeInt(0) // userId

            check(binder.transact(TX_SET_CUSTOM_LIGHT, data, reply, 0)) {
                "служба не приняла команду setCustomLight"
            }
            reply.readException()
            return "команда отправлена. проверь RGB-кольцо: если цвет не изменился, API на этой прошивке отличается."
        } finally {
            data.recycle()
            reply.recycle()
        }
    }
}
