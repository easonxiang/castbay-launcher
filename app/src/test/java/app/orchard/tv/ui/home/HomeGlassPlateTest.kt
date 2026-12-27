package app.orchard.tv.ui.home

import android.graphics.Bitmap
import app.orchard.tv.ui.components.smoothMaskArgb
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeGlassPlateTest {
    @Test
    fun glassPlateMaskUsesArgbForPorterDuffClipping() {
        val mask = smoothMaskArgb(100, 80, 24f)

        assertEquals(Bitmap.Config.ARGB_8888, mask.config)
    }
}
