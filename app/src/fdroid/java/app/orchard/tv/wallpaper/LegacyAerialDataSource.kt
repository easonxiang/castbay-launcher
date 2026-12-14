package app.orchard.tv.wallpaper

import android.content.Context
import androidx.media3.datasource.DataSource

/** Apple aerial streaming is unavailable in this build. */
internal object LegacyAerialDataSource {
    fun factory(context: Context): DataSource.Factory = DataSource.Factory {
        error("Apple aerial streaming is unavailable in this build")
    }
}
