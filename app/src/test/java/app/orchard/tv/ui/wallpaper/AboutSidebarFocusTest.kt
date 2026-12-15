package app.orchard.tv.ui.wallpaper

import android.view.KeyEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import app.orchard.tv.BuildConfig
import app.orchard.tv.ui.components.Pressable
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.android.controller.ActivityController
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(org.robolectric.RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w960dp-h540dp-land-xhdpi")
class AboutSidebarFocusTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var host: ActivityController<ComponentActivity>? = null
    private lateinit var view: View
    private var focusedControl by mutableStateOf<AboutFirstFocusable?>(null)

    @After fun destroyHost() {
        compose.runOnUiThread {
            host?.close()
            host = null
        }
    }

    @Test fun sidebarRightMovesToFirstFocusableAboutControl() {
        assertEquals(AboutFirstFocusable.UpdateAction, resolveAboutFirstFocusable(true, true))
        assertEquals(AboutFirstFocusable.Telemetry, resolveAboutFirstFocusable(false, true))
        assertEquals(AboutFirstFocusable.UserAgreement, resolveAboutFirstFocusable(false, false))

        val sections = SettingsSection.entries.associateWith { FocusRequester() }
        val first = SettingsSection.entries.associateWith { FocusRequester() }
        val agreement = FocusRequester()
        val target = resolveAboutFirstFocusable(BuildConfig.SELF_UPDATER_ENABLED, BuildConfig.TELEMETRY_ENABLED)
        val sidebarFirst = aboutSidebarFirstFocusers(first, target, agreement)
        assertSame(
            if (target == AboutFirstFocusable.UserAgreement) agreement else first.getValue(SettingsSection.About),
            sidebarFirst.getValue(SettingsSection.About),
        )

        compose.mainClock.autoAdvance = false
        Shadows.shadowOf(RuntimeEnvironment.getApplication().packageManager)
            .setSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK, true)
        compose.runOnUiThread {
            val controller = Robolectric.buildActivity(ComponentActivity::class.java)
            host = controller
            controller.setup()
            controller.get().setContent {
                view = LocalView.current
                Row(Modifier.size(960.dp, 540.dp)) {
                    SettingsSidebar(
                        selected = SettingsSection.About,
                        focusers = sections,
                        firstFocusers = sidebarFirst,
                        onFocusChanged = {},
                        onSelect = {},
                        modifier = Modifier.width(192.dp).fillMaxHeight(),
                    )
                    Spacer(Modifier.width(24.dp))
                    Column(Modifier.fillMaxSize().focusGroup()) {
                        BasicText("Version 1.1.0", modifier = Modifier.height(58.dp))
                        val requester = when (target) {
                            AboutFirstFocusable.UpdateAction,
                            AboutFirstFocusable.Telemetry -> first.getValue(SettingsSection.About)
                            AboutFirstFocusable.UserAgreement -> agreement
                        }
                        Pressable(
                            onClick = {},
                            focusRequester = requester,
                            modifier = Modifier.onFocusChanged { if (it.isFocused) focusedControl = target },
                        ) {
                            Box(Modifier.size(180.dp, 52.dp), contentAlignment = Alignment.CenterStart) {
                                BasicText(target.name)
                            }
                        }
                    }
                }
                LaunchedEffect(Unit) {
                    withFrameNanos { }
                    sections.getValue(SettingsSection.About).requestFocus()
                }
            }
            controller.windowFocusChanged(true)
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.runOnUiThread { assertEquals(null, focusedControl) }
        tap(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.runOnUiThread { assertEquals(target, focusedControl) }
    }

    private fun tap(code: Int) = compose.runOnUiThread {
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        view.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }
}
