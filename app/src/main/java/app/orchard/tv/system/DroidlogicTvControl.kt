package app.orchard.tv.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Amlogic's own source switching, `com.droidlogic.app.tv.TvControlManager` in
 * /vendor/framework/droidlogic-tv.jar, a shared library (droidlogic.tv.software.core) the manifest
 * asks for, optionally. Haier HRA962X2_2G_ALI6G_A (tl1, Android 9, issue #1786): its input page
 * (com.haier.tv.menusetting/.RootActivity) ignores every extra and data an intent carries and
 * tunes whatever input is current, so every tile reopened the same one; the page itself switches
 * with SetSourceInput(SourceInput) through the tvserver HAL, and the jar checks no caller: from
 * Aerial, an ordinary app, SetSourceInput(HDMI2) returned 0 and the TV switched (2.33, the
 * reporter's ADB). Input tiles use it through [openHaier]; ConfigReceiver's droidlogic_probe /
 * droidlogic_source call it from ADB. On a worker: getInstance() connects to the HAL.
 */
internal object DroidlogicTvControl {
    private const val TAG = "AerialDroidlogic"
    private const val CLASS = "com.droidlogic.app.tv.TvControlManager"

    /** Whether the library's class is on Aerial's class path (cheap: no connection). */
    fun present(): Boolean = runCatching { Class.forName(CLASS) }.isSuccess

    /** What the manager says about the inputs, as one line for a person to read. */
    fun probe(): String = runCatching {
        val type = Class.forName(CLASS)
        val manager = type.getMethod("getInstance").invoke(null) ?: return "getInstance() returned null"
        val parts = mutableListOf<String>()
        fun call(name: String) {
            parts += "$name=" + runCatching { type.getMethod(name).invoke(manager) }.fold({ "$it" }, { cause(it) })
        }
        call("GetSourceInputList")
        call("GetCurrentSourceInput")
        call("GetLastSourceInput")
        call("SSMReadLastSelectSourceInput")
        parts += "SourceInput=" + runCatching { sourceType(type).enumConstants?.joinToString(",") { "$it" } }.getOrElse { cause(it) }
        parts.joinToString("; ")
    }.getOrElse { "TvControlManager: ${cause(it)}" }.also { Log.i(TAG, it) }

    /**
     * Switches the TV's input to [name], one of SourceInput's constants ("HDMI2"), and says what
     * came back. The picture shows once the TV's own player tunes the current input.
     */
    fun switchTo(name: String): String = runCatching {
        val type = Class.forName(CLASS)
        val manager = type.getMethod("getInstance").invoke(null) ?: return "getInstance() returned null"
        val sourceType = sourceType(type)
        val input = sourceType.enumConstants?.firstOrNull { "$it".equals(name, ignoreCase = true) }
            ?: return "no SourceInput $name (${sourceType.enumConstants?.joinToString(",")})"
        val before = runCatching { type.getMethod("GetCurrentSourceInput").invoke(manager) }.getOrNull()
        val result = type.getMethod("SetSourceInput", sourceType).invoke(manager, input)
        val after = runCatching { type.getMethod("GetCurrentSourceInput").invoke(manager) }.getOrNull()
        "SetSourceInput($input)=$result; current $before -> $after"
    }.getOrElse { "SetSourceInput($name): ${cause(it)}" }.also {
        Log.i(TAG, it)
        DiagLog.i("droidlogic: $it")
    }

    /**
     * Open Haier's source page first, then switch after it tunes its remembered input. Switching
     * before the page opens is overwritten about 0.5 seconds later. SourceInput's constants run in
     * firmware hardware order, HDMI1 = 5 for Hdmi1InputService/HW5, HDMI2 = 6, HDMI3 = 7, so the
     * page's sourceid selects the requested input.
     */
    fun openHaier(context: Context, intent: Intent): Boolean {
        if (intent.component != HAIER_ROOT) return false
        val hw = intent.getIntExtra("sourceid", -1).takeIf { it >= 0 } ?: return false
        if (!present()) return false
        val pick = ++picks
        if (runCatching { context.startActivity(intent) }.isFailure) return true
        Thread({
            Thread.sleep(PAGE_TUNES_MS)
            if (pick == picks) switchToHardware(hw)
            Thread.sleep(LOOK_AGAIN_MS)
            if (pick == picks) switchToHardware(hw)
        }, "AerialDroidlogic").start()
        return true
    }

    @Volatile private var picks = 0

    /** Cancel a delayed input switch when Home returns to the foreground. */
    fun homeInFront() { picks++ }

    private const val PAGE_TUNES_MS = 1_200L
    private const val LOOK_AGAIN_MS = 1_500L

    private fun switchToHardware(hw: Int): String = runCatching {
        val type = Class.forName(CLASS)
        val input = sourceType(type).enumConstants?.getOrNull(hw)?.takeIf { "$it".startsWith("HDMI") }
            ?: return "no HDMI SourceInput at $hw".also { DiagLog.i("droidlogic: $it") }
        val manager = type.getMethod("getInstance").invoke(null)
        val current = runCatching { type.getMethod("GetCurrentSourceInput").invoke(manager) }.getOrNull()
        if (current == hw) return "already on $input".also { DiagLog.i("droidlogic: $it") }
        switchTo("$input")
    }.getOrElse { "SetSourceInput at $hw: ${cause(it)}".also { why -> DiagLog.i("droidlogic: $why") } }

    private val HAIER_ROOT = ComponentName("com.haier.tv.menusetting", "com.haier.tv.menusetting.RootActivity")

    private fun sourceType(type: Class<*>): Class<*> = Class.forName("$CLASS\$SourceInput", false, type.classLoader)

    private fun cause(e: Throwable): String {
        val root = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
        return "${root.javaClass.simpleName}: ${root.message}"
    }
}
