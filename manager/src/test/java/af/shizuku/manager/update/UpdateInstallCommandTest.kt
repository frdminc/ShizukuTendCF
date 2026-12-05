package af.shizuku.manager.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * A silent update never stages the APK at a fixed shared path: /data/local/tmp is writable by the
 * shell uid, which every Shizuku-authorised app can run as, so a file or symlink planted there
 * could be followed by root or swapped before pm reads it. pm reads the verified APK on stdin.
 */
class UpdateInstallCommandTest {
    @Test
    fun `shizuku install streams the APK into pm on stdin`() {
        val command = UpdateManager.stdinInstallCommand(1_234_567L)
        assertEquals("pm install -r -S 1234567 2>&1; echo EXIT:\$?", command)
    }

    @Test
    fun `root install pipes the private copy into pm without a temp file`() {
        val command = UpdateManager.rootInstallCommand("/data/user/0/af.shizuku.plus.api/cache/updates/update-1.apk", 42L)
        assertEquals("cat '/data/user/0/af.shizuku.plus.api/cache/updates/update-1.apk' | pm install -r -S 42", command)
    }

    @Test
    fun `no install command names a shared temp path`() {
        for (command in listOf(UpdateManager.stdinInstallCommand(1L), UpdateManager.rootInstallCommand("/x/y.apk", 1L))) {
            assertFalse(command, command.contains("/data/local/tmp"))
            assertFalse(command, command.contains("cp "))
            assertFalse(command, command.contains("chmod"))
        }
    }

    @Test
    fun `root install quotes a path with a single quote`() {
        assertEquals(
            "cat '/a/b'\\''c.apk' | pm install -r -S 7",
            UpdateManager.rootInstallCommand("/a/b'c.apk", 7L),
        )
    }
}
