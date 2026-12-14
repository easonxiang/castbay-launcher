package app.orchard.tv.system

import android.content.Context

/** Remote diagnostics upload is unavailable in this build. */
object LogUpload {
    suspend fun send(context: Context): String = error("Remote log upload is unavailable in this build")
}
