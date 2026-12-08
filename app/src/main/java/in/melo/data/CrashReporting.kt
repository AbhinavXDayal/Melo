package `in`.melo.data

import android.content.Context

/** Local no-op stub matching upstream 1.4.1 CrashReporting without adding Firebase Crashlytics telemetry. */
object CrashReporting {
    fun init(context: Context) {}
    fun setEnabled(enabled: Boolean) {}
    fun malformedRequest(source: String, endpoint: String, detail: String?) {}
    fun nonFatal(message: String, error: Throwable? = null) {}
}
