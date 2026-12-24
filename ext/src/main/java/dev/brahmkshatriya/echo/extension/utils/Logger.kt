package dev.brahmkshatriya.echo.extension.utils

object Logger {
    private const val TAG = "YTMEcho"

    var enabled: Boolean = true

    fun d(message: String) {
        if (enabled) println("[$TAG] $message")
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (!enabled) return
        println("[$TAG] ERROR: $message")
        throwable?.printStackTrace()
    }
}
