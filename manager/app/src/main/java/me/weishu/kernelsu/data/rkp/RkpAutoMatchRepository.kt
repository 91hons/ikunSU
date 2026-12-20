package me.weishu.kernelsu.data.rkp

import android.content.Context
import android.net.Uri
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ui.util.getRootShell
import java.io.File

data class RkpAutoMatchSnapshot(
    val root: Boolean = false,
    val directories: List<String> = emptyList(),
    val disabled: Boolean = false,
    val removing: Boolean = false,
    val pending: Boolean = false,
    val version: String? = null,
) {
    val installed: Boolean get() = directories.isNotEmpty()

    /** Installed and allowed to run; a removal request blocks both the toggle and the WebUI. */
    val usable: Boolean get() = installed && !disabled && !removing
}

/**
 * Manages the bundled RKP Manufacturer Auto-Match module (module id [MODULE_ID]).
 * The page only installs the module, toggles it and opens its own WebUI; keybox, app list,
 * boot-state and kernel-object settings stay in the upstream WebUI and its state files.
 */
class RkpAutoMatchRepository {
    suspend fun load(): RkpAutoMatchSnapshot = withContext(Dispatchers.IO) { read(getRootShell()) }

    // libsu only captures stdout when a collector is supplied to the job.
    private fun Shell.runWithOutput(command: String): Shell.Result =
        newJob().add(command).to(ArrayList<String>(), null).exec()

    private fun read(shell: Shell): RkpAutoMatchSnapshot {
        if (!shell.isRoot) return RkpAutoMatchSnapshot()
        val paths = MODULE_DIRECTORIES.filter { path ->
            shell.newJob().add("grep -qx 'id=$MODULE_ID' '$path/module.prop'").exec().isSuccess
        }
        if (paths.isEmpty()) return RkpAutoMatchSnapshot(root = true)
        val prop = shell.runWithOutput("cat '${paths.first()}/module.prop'")
        val version = if (prop.isSuccess) {
            prop.out.map(String::trim)
                .firstOrNull { it.startsWith("version=") }
                ?.substringAfter("version=")
                ?.trim()
                ?.takeIf(String::isNotEmpty)
        } else null
        val disabled = paths.any { path ->
            shell.newJob().add("[ -e '$path/disable' ]").exec().isSuccess
        }
        val removing = paths.any { path ->
            shell.newJob().add("[ -e '$path/remove' ]").exec().isSuccess
        }
        return RkpAutoMatchSnapshot(
            root = true,
            directories = paths,
            disabled = disabled,
            removing = removing,
            pending = paths.first().contains("/modules_update/"),
            version = version,
        )
    }

    suspend fun setEnabled(enabled: Boolean): RkpAutoMatchSnapshot = withContext(Dispatchers.IO) {
        val shell = getRootShell()
        val before = read(shell)
        check(before.root && before.installed && !before.removing) { "RKP-Mfr-Auto-Match is not available" }
        for (path in before.directories) {
            val command = if (enabled) "rm -f '$path/disable'" else "touch '$path/disable'"
            check(shell.newJob().add(command).exec().isSuccess) { "Cannot change RKP-Mfr-Auto-Match state" }
        }
        val after = read(shell)
        check(after.disabled == !enabled) { "RKP-Mfr-Auto-Match state verification failed" }
        after
    }

    suspend fun prepareInstall(context: Context): Uri = withContext(Dispatchers.IO) {
        val destination = File(context.cacheDir, ASSET_FILE_NAME)
        context.assets.open("rkp/$ASSET_FILE_NAME").use { input ->
            destination.outputStream().use { input.copyTo(it) }
        }
        Uri.fromFile(destination)
    }

    companion object {
        const val MODULE_ID = "rkp_mfr_auto"
        const val ASSET_FILE_NAME = "rkp-mfr-auto-v0.4.8.zip"
        private val MODULE_DIRECTORIES = listOf(
            "/data/adb/modules_update/$MODULE_ID",
            "/data/adb/modules/$MODULE_ID",
        )
    }
}
