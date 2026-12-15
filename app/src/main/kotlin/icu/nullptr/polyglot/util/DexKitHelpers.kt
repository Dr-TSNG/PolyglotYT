package icu.nullptr.polyglot.util

import icu.nullptr.polyglot.module
import org.luckypray.dexkit.DexKitBridge
import org.luckypray.dexkit.result.MethodData
import java.lang.reflect.Constructor
import java.lang.reflect.Executable
import java.lang.reflect.Method
import java.lang.reflect.Modifier

object DexKitRuntime {
    private var libraryLoaded = false

    @Synchronized
    fun loadLibrary() {
        if (libraryLoaded) return

        System.loadLibrary("dexkit")
        libraryLoaded = true
    }

    fun <T> use(apkPath: String, block: (DexKitBridge) -> T): T {
        loadLibrary()
        return DexKitBridge.create(apkPath).use(block)
    }
}

fun MethodData.toMethod(): Method =
    getMethodInstance(module.hostClassLoader).apply { isAccessible = true }

fun MethodData.toConstructor(): Constructor<*> =
    getConstructorInstance(module.hostClassLoader).apply { isAccessible = true }

fun MethodData.toExecutable(): Executable =
    if (isConstructor) toConstructor() else toMethod()

fun MethodData.deoptimizeCallers(tag: String): Int {
    var count = 0
    for (caller in callers.distinctBy { it.descriptor }) {
        if (caller.isStaticInitializer) continue
        if (Modifier.isAbstract(caller.modifiers) || Modifier.isNative(caller.modifiers)) continue
        val executable = runCatching { caller.toExecutable() }.getOrNull() ?: continue
        if (deoptimize(executable)) {
            count++
            logD(tag, "Deoptimized caller ${caller.declaredClassName}#${caller.name} for ${declaredClassName}#$name")
        }
    }
    return count
}
