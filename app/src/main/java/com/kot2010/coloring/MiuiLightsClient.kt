package com.kot2010.coloring

import android.os.IBinder
import android.os.Parcel
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

/**
 * Xiaomi HyperOS camera-ring bridge.
 *
 * Transaction 4 is documented by independent reverse-engineering on another
 * HyperOS device. It is exposed here only behind an explicit user action so
 * it can be validated on the Redmi 17 before enabling automatic modes.
 */
object MiuiLightsClient {
    private const val DESCRIPTOR = "miui.lights.ILightsManager"
    private const val TRANSACTION_SET_CUSTOM_LIGHT = 4
    private const val CAMERA_PACKAGE = "com.android.camera"
    private const val CAMERA_STYLE = 12
    private const val USER_ID = 0

    fun setCameraRing(colorArgb: Int) {
        check(Shizuku.pingBinder()) { "Shizuku не подключён" }
        val raw = SystemServiceHelper.getSystemService(DESCRIPTOR)
            ?: error("служба $DESCRIPTOR не найдена")
        val binder: IBinder = ShizukuBinderWrapper(raw)

        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(DESCRIPTOR)
            data.writeInt(colorArgb)
            data.writeInt(0)       // flashMode: solid
            data.writeInt(500)     // onMs
            data.writeInt(0)       // offMs
            data.writeInt(0)       // brightness mode
            data.writeString(CAMERA_PACKAGE)
            data.writeInt(CAMERA_STYLE)
            data.writeInt(USER_ID)

            val handled = binder.transact(TRANSACTION_SET_CUSTOM_LIGHT, data, reply, 0)
            check(handled) { "служба не приняла команду setCustomLight (transaction 4)" }
            reply.readException()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    fun turnOff() {
        // Black ARGB on the camera scene is used as the explicit off request.
        setCameraRing(0x00000000)
    }
}
