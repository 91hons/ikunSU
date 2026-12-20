package me.weishu.kernelsu.data.iohide

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class IoHideConfigTest {
    @Test
    fun editingStagedPackagesPreservesDifferentLiveAdvancedOptions() {
        val staged = IoHideConfig.parse("targets=com.old.app\nio_mode=dynamic\n")
        val live = IoHideConfig.parse("targets=com.old.app\nio_mode=fixed\nbase_rchar=123\nfuture_option=live\n")
        val edited = staged.addTargets("com.new.app")
        val patchedLive = live.applyChanges(staged, edited)
        assertEquals(edited.targets, patchedLive.targets)
        assertEquals("fixed", patchedLive.values["io_mode"])
        assertEquals("123", patchedLive.values["base_rchar"])
        assertEquals("live", patchedLive.values["future_option"])
    }

    @Test
    fun addingPackagesPreservesAdvancedAndUnknownOptions() {
        val original = IoHideConfig.parse("targets=com.existing.app\nio_mode=fixed\nbase_rchar=12345\nfuture_option=keep\n")
        val edited = original.addTargets("com.example.app, com.other.app:isolated\ncom.example.app")
        assertEquals(listOf("com.existing.app", "com.example.app", "com.other.app:isolated"), edited.targets)
        assertEquals("fixed", edited.values["io_mode"])
        assertEquals("12345", edited.values["base_rchar"])
        assertEquals("keep", edited.values["future_option"])
        assertEquals(edited, IoHideConfig.parse(edited.serialize()))
    }

    @Test
    fun removingLastPackageDoesNotRestoreDefaultTarget() {
        val config = IoHideConfig().removeTarget("com.chunqiunativecheck")
        assertTrue(config.targets.isEmpty())
        assertTrue(IoHideConfig.parse(config.serialize()).targets.isEmpty())
    }

    @Test
    fun commentsCrLfWhitespaceAndDuplicateKeysAreHandled() {
        val config = IoHideConfig.parse("# comment\r\n targets = com.example.app \r\nenabled=1\nenabled=0\n")
        assertFalse(config.flag("enabled"))
        assertEquals(listOf("com.example.app"), config.targets)
    }

    @Test
    fun invalidPackagesCannotBecomeConfigOrShellSyntax() {
        for (input in listOf("", "android", "com.example;id", "com.example.app'", "com.example/other", "com.example.app\nenabled=0", "com.example.\$(id)")) {
            assertThrows(input, IllegalArgumentException::class.java) { IoHideConfig().addTargets(input) }
        }
    }

    @Test
    fun switchingFlagsPreservesTargetsAndOriginalProcessDefaults() {
        val config = IoHideConfig()
        assertFalse(config.flag("match_exact"))
        val edited = config.withFlag("match_exact", true).withFlag("enabled", false)
        assertTrue(edited.flag("match_exact"))
        assertFalse(edited.flag("enabled"))
        assertEquals(config.targets, edited.targets)
        assertEquals(config.values["io_mode"], edited.values["io_mode"])
        assertThrows(IllegalArgumentException::class.java) { config.withFlag("targets", true) }
    }

    @Test
    fun addingPackagesAutoEnablesHidingForMainAndSecondaryProcesses() {
        val original = IoHideConfig(
            IoHideConfig.defaults + mapOf(
                "targets" to "",
                "enabled" to "0", "match_exact" to "0", "match_isolated" to "0", "match_child" to "0",
                "hide_status" to "0", "hide_fdmeta" to "0", "hide_sigquery" to "0", "log" to "0",
            ),
        )
        val edited = original.addTargets("com.example.app")
        for (key in listOf("enabled", "match_exact", "match_isolated", "match_child", "hide_status", "hide_fdmeta", "hide_sigquery")) {
            assertTrue(key, edited.flag(key))
        }
        assertFalse(edited.flag("log"))
        assertEquals(listOf("com.example.app"), edited.targets)
        assertEquals(edited, IoHideConfig.parse(edited.serialize()))

        // Activation happens when packages are added; switches can still be tuned afterwards.
        val tuned = edited.withFlag("match_exact", false).withFlag("hide_sigquery", false)
        assertFalse(tuned.flag("match_exact"))
        assertFalse(tuned.flag("hide_sigquery"))
        assertEquals(listOf("com.example.app"), tuned.targets)
    }

    @Test
    fun shellQuotesKeepApostrophesAndCommandSubstitutionsAsData() {
        assertEquals("'a'\\''b\n\$(id)'", quoteIoHideValue("a'b\n\$(id)"))
    }

    @Test
    fun serializationRejectsEmbeddedConfigLines() {
        val config = IoHideConfig(IoHideConfig.defaults + ("targets" to "com.example.app\nenabled=0"))
        assertThrows(IllegalArgumentException::class.java) { config.serialize() }
    }
}
