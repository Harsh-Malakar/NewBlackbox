package top.niunaijun.blackboxa.util

import android.util.Log

object MemoryManager {

    private const val TAG = "MemoryManager"
    private const val MEMORY_THRESHOLD = 0.8
    private const val CRITICAL_MEMORY_THRESHOLD = 0.9

    fun isMemorySafe(): Boolean {
        return try {
            val runtime = Runtime.getRuntime()
            val usedMemory = runtime.totalMemory() - runtime.freeMemory()
            val maxMemory = runtime.maxMemory()
            (usedMemory.toDouble() / maxMemory.toDouble()) < MEMORY_THRESHOLD
        } catch (e: Exception) {
            Log.e(TAG, "Error checking memory: ${e.message}")
            true
        }
    }

    fun isMemoryCritical(): Boolean {
        return try {
            val runtime = Runtime.getRuntime()
            val usedMemory = runtime.totalMemory() - runtime.freeMemory()
            val maxMemory = runtime.maxMemory()
            (usedMemory.toDouble() / maxMemory.toDouble()) > CRITICAL_MEMORY_THRESHOLD
        } catch (e: Exception) {
            Log.e(TAG, "Error checking critical memory: ${e.message}")
            false
        }
    }

    fun getMemoryUsagePercentage(): Int {
        return try {
            val runtime = Runtime.getRuntime()
            val usedMemory = runtime.totalMemory() - runtime.freeMemory()
            val maxMemory = runtime.maxMemory()
            ((usedMemory.toDouble() / maxMemory.toDouble()) * 100).toInt()
        } catch (e: Exception) {
            0
        }
    }

    fun forceGarbageCollectionIfNeeded(): Boolean {
        return try {
            if (isMemoryCritical()) {
                Log.w(TAG, "Memory usage high (${getMemoryUsagePercentage()}%), hinting GC")
                System.gc()
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    fun optimizeMemoryForRecyclerView() {
        // Avoid synchronous GC pauses on the UI thread during scroll idle
    }

    fun shouldSkipIconLoading(): Boolean {
        return try {
            getMemoryUsagePercentage() > 85
        } catch (e: Exception) {
            false
        }
    }

    fun getMemoryInfo(): String {
        return try {
            val runtime = Runtime.getRuntime()
            val usedMemory = runtime.totalMemory() - runtime.freeMemory()
            val maxMemory = runtime.maxMemory()
            "Memory: ${usedMemory / 1024 / 1024}MB / ${maxMemory / 1024 / 1024}MB (${getMemoryUsagePercentage()}%)"
        } catch (e: Exception) {
            "Memory: Unknown"
        }
    }
}
