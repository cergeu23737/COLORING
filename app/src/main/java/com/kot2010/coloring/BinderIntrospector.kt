package com.kot2010.coloring

import android.os.IBinder
import android.os.ParcelFileDescriptor
import java.io.ByteArrayOutputStream
import java.lang.reflect.Modifier

/**
 * Read-only inspection of a vendor Binder service.
 * This class never transacts with vendor-specific control methods.
 */
object BinderIntrospector {
    fun inspect(binder: IBinder, descriptor: String): String {
        val out = StringBuilder()
        out.append("BINDER_INSPECTION\n")
        out.append("descriptor: ").append(descriptor).append('\n')
        out.append("binder class: ").append(binder.javaClass.name).append('\n')
        out.append("alive: ").append(binder.isBinderAlive).append('\n')
        out.append("ping: ").append(runCatching { binder.pingBinder() }.getOrDefault(false)).append('\n')
        out.append("local interface: ")
            .append(runCatching { binder.queryLocalInterface(descriptor)?.javaClass?.name ?: "none (remote binder)" }
                .getOrElse { "error: ${it.javaClass.simpleName}" })
            .append('\n')

        val loaders: List<ClassLoader?> = listOf(
            Thread.currentThread().contextClassLoader,
            BinderIntrospector::class.java.classLoader,
            ClassLoader.getSystemClassLoader(),
            null
        ).distinct()
        val candidates = linkedSetOf(descriptor, descriptor + "$" + "Stub")
        val loaded = linkedSetOf<Class<*>>()
        for (name in candidates) {
            for (loader in loaders) {
                val found = runCatching { Class.forName(name, false, loader) }.getOrNull()
                if (found != null) {
                    loaded.add(found)
                    break
                }
            }
        }

        if (loaded.isEmpty()) {
            out.append("AIDL classes: not visible to the app classloader\n")
        } else {
            for (type in loaded) {
                out.append("CLASS ").append(type.name).append('\n')
                val methods = type.declaredMethods
                    .filterNot { it.isSynthetic || Modifier.isStatic(it.modifiers) && it.name.startsWith("access$") }
                    .sortedBy { it.name }
                if (methods.isEmpty()) out.append("  no declared methods\n")
                for (method in methods) {
                    out.append("  ").append(method.name).append('(')
                        .append(method.parameterTypes.joinToString(",") { it.simpleName })
                        .append("): ").append(method.returnType.simpleName).append('\n')
                }
            }
        }

        out.append("BINDER_DUMP\n")
        out.append(readBinderDump(binder))
        return out.toString().take(MAX_OUTPUT)
    }

    private fun readBinderDump(binder: IBinder): String {
        val pipe = runCatching { ParcelFileDescriptor.createPipe() }
            .getOrElse { return "pipe creation failed: ${it.javaClass.simpleName}: ${it.message}\n" }
        val captured = ByteArrayOutputStream()
        val reader = Thread {
            runCatching {
                ParcelFileDescriptor.AutoCloseInputStream(pipe[0]).use { input ->
                    val buffer = ByteArray(1024)
                    var total = 0
                    while (total < MAX_DUMP_BYTES) {
                        val count = input.read(buffer, 0, minOf(buffer.size, MAX_DUMP_BYTES - total))
                        if (count <= 0) break
                        captured.write(buffer, 0, count)
                        total += count
                    }
                }
            }
        }.apply { name = "COLORING-BinderDumpReader"; isDaemon = true; start() }

        val dumpResult = runCatching {
            ParcelFileDescriptor.AutoCloseOutputStream(pipe[1]).use { output ->
                binder.dump(output.fd, emptyArray())
            }
        }
        if (dumpResult.isFailure) {
            runCatching { pipe[1].close() }
        }
        runCatching { reader.join(2500) }
        val dumpText = captured.toString(Charsets.UTF_8.name()).trim()
        val error = dumpResult.exceptionOrNull()
        return buildString {
            if (error != null) {
                append("dump failed: ").append(error.javaClass.simpleName)
                    .append(": ").append(error.message ?: "no message").append('\n')
            }
            if (dumpText.isBlank()) append("service returned no dump text\n")
            else append(dumpText).append('\n')
            if (reader.isAlive) append("dump read timed out or output exceeded limit\n")
        }
    }

    private const val MAX_DUMP_BYTES = 12000
    private const val MAX_OUTPUT = 16000
}
