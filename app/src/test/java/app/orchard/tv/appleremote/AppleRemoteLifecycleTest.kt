package app.orchard.tv.appleremote

import org.junit.Assert.assertEquals
import org.junit.Test

class AppleRemoteLifecycleTest {
    @Test
    fun serviceDestructionMakesReadyPairedRemoteRecoverable() {
        val result = AppleRemoteController.stateAfterServiceStopped(
            current = AppleRemoteController.State(AppleRemoteController.Phase.Ready, paired = true),
            enabled = true,
            paired = true,
        )

        assertEquals(AppleRemoteController.Phase.Error, result.phase)
        assertEquals(true, result.paired)
    }

    @Test
    fun serviceDestructionDoesNotHideAnExistingStartupError() {
        val current = AppleRemoteController.State(AppleRemoteController.Phase.Error, paired = true)

        assertEquals(current, AppleRemoteController.stateAfterServiceStopped(current, enabled = true, paired = true))
    }

    @Test
    fun serviceDestructionPreservesAnIntentionalOffState() {
        val result = AppleRemoteController.stateAfterServiceStopped(
            current = AppleRemoteController.State(AppleRemoteController.Phase.Off, paired = true),
            enabled = false,
            paired = true,
        )

        assertEquals(AppleRemoteController.Phase.Off, result.phase)
        assertEquals(true, result.paired)
    }

    @Test
    fun inputFailureShowsRecoveryActionsWithoutDiscardingPairing() {
        val result = AppleRemoteController.connectionErrorState(paired = true)

        assertEquals(AppleRemoteController.Phase.Error, result.phase)
        assertEquals(true, result.paired)
    }
}
