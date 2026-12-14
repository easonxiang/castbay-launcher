package app.orchard.tv.telemetry

import android.content.Context

/** No analytics or crash collection is compiled into the F-Droid build. */
object Telemetry {
    fun isEnabled(context: Context): Boolean = false
    fun setEnabled(context: Context, enabled: Boolean) = Unit
    fun reportAfterConsent(context: Context) = Unit
    fun reportOnHome(context: Context) = Unit
    fun captureCrash(context: Context, error: Throwable) = Unit
    fun uploadPendingCrash(context: Context) = Unit
}
