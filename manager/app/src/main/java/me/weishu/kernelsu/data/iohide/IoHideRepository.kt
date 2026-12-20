package me.weishu.kernelsu.data.iohide

import android.content.Context
import android.net.Uri
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.ui.util.getRootShell
import java.io.File

data class IoHideSnapshot(
    val root: Boolean = false,
    val directories: List<String> = emptyList(),
    val blocked: Boolean = false,
    val pending: Boolean = false,
    val config: IoHideConfig = IoHideConfig(),
) {
    val installed: Boolean get() = directories.isNotEmpty()
}

class IoHideRepository {
    suspend fun load(): IoHideSnapshot = withContext(Dispatchers.IO) { read(getRootShell()) }

    // libsu only captures stdout when a collector is supplied to the job.
    private fun Shell.runWithOutput(command: String): Shell.Result =
        newJob().add(command).to(ArrayList<String>(), null).exec()

    private fun read(shell: Shell): IoHideSnapshot {
        if (!shell.isRoot) return IoHideSnapshot()
        val paths = listOf("/data/adb/modules_update/zygisk_iohide", "/data/adb/modules/zygisk_iohide")
            .filter { path ->
                shell.newJob().add("grep -qx 'id=zygisk_iohide' '$path/module.prop'").exec().isSuccess
            }
        if (paths.isEmpty()) return IoHideSnapshot(root = true)
        val config = shell.runWithOutput("cat '${paths.first()}/config.conf'")
        check(config.isSuccess) { "Cannot read I/O Hide config" }
        val blocked = paths.any { path ->
            !shell.newJob().add("[ ! -e '$path/disable' ] && [ ! -e '$path/remove' ]").exec().isSuccess
        }
        return IoHideSnapshot(
            root = true, directories = paths, blocked = blocked,
            pending = paths.first().contains("/modules_update/"),
            config = IoHideConfig.parse(config.out.joinToString("\n")),
        )
    }

    suspend fun update(transform: (IoHideConfig) -> IoHideConfig): IoHideSnapshot = withContext(Dispatchers.IO) {
        val shell = getRootShell()
        val before = read(shell)
        check(before.root && before.installed && !before.blocked) { "I/O Hide is not available" }
        val config = transform(before.config)
        for (path in before.directories) {
            val current = shell.runWithOutput("cat '$path/config.conf'")
            check(current.isSuccess) { "Cannot read I/O Hide config" }
            val updated = IoHideConfig.parse(current.out.joinToString("\n")).applyChanges(before.config, config)
            val text = updated.serialize()
            val temporary = "$path/.config.conf.ikunsu"
            val command = "umask 077; printf '%s' ${quoteIoHideValue(text)} > '$temporary' && " +
                "chmod 0644 '$temporary' && mv -f '$temporary' '$path/config.conf'"
            check(shell.newJob().add(command).exec().isSuccess) { "Cannot save I/O Hide config" }
            val saved = shell.runWithOutput("cat '$path/config.conf'")
            check(saved.isSuccess && IoHideConfig.parse(saved.out.joinToString("\n")) == updated) {
                "I/O Hide config verification failed"
            }
        }
        val after = read(shell)
        check(after.config.values == config.values) { "I/O Hide config verification failed" }
        after
    }

    suspend fun prepareInstall(context: Context): Uri = withContext(Dispatchers.IO) {
        val destination = File(context.cacheDir, "zygisk_iohide-v2.0.1.zip")
        context.assets.open("iohide/zygisk_iohide-v2.0.1.zip").use { input ->
            destination.outputStream().use { input.copyTo(it) }
        }
        Uri.fromFile(destination)
    }
}
