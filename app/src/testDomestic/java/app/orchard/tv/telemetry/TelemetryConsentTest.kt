package app.orchard.tv.telemetry

import android.content.Context
import java.io.File
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TelemetryConsentTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val preferences by lazy { context.getSharedPreferences("tv_telemetry", Context.MODE_PRIVATE) }
    private val pendingCrash by lazy { File(context.filesDir, "pending-crash.txt") }

    @Before
    fun clearState() {
        preferences.edit().clear().commit()
        pendingCrash.delete()
    }

    @After
    fun restoreState() {
        preferences.edit().clear().commit()
        pendingCrash.delete()
    }

    @Test
    fun collectionDefaultsOffAndHomeDoesNotCreateAnInstallationId() {
        assertFalse(Telemetry.isEnabled(context))

        Telemetry.reportOnHome(context)

        assertNull(preferences.getString("installation_id", null))
    }

    @Test
    fun crashesAreNotCollectedWhileCollectionIsOff() {
        Telemetry.captureCrash(context, IllegalStateException("private exception message"))

        assertFalse(pendingCrash.exists())
    }

    @Test
    fun existingOptInPreferenceRemainsEnabledAfterUpgrade() {
        preferences.edit()
            .putBoolean("collection_enabled", true)
            .putString("installation_id", "existing-installation")
            .putInt("last_reported_version_code", 19)
            .putString("last_reported_local_day", "2026-12-14")
            .commit()

        assertTrue(Telemetry.isEnabled(context))

        Telemetry.setEnabled(context, true)

        assertTrue(Telemetry.isEnabled(context))
        assertTrue(preferences.getString("installation_id", null) == "existing-installation")
        assertTrue(preferences.getInt("last_reported_version_code", -1) == 19)
        assertTrue(preferences.getString("last_reported_local_day", null) == "2026-12-14")
    }

    @Test
    fun disablingCollectionClearsLocalIdentifierMarkersAndPendingCrash() {
        preferences.edit()
            .putBoolean("collection_enabled", true)
            .putString("installation_id", "existing-installation")
            .putInt("last_reported_version_code", 42)
            .putString("last_reported_local_day", "2026-12-14")
            .commit()
        pendingCrash.writeText("pending report")

        Telemetry.setEnabled(context, false)

        assertFalse(Telemetry.isEnabled(context))
        assertNull(preferences.getString("installation_id", null))
        assertFalse(preferences.contains("last_reported_version_code"))
        assertFalse(preferences.contains("last_reported_local_day"))
        assertFalse(pendingCrash.exists())
    }
}
