package me.weishu.kernelsu.data.iohide

/** The module's text format; unknown options survive edits from the Manager. */
data class IoHideConfig(val values: Map<String, String> = defaults) {
    val targets: List<String>
        get() = values["targets"].orEmpty().split(',').map(String::trim).filter(String::isNotEmpty).distinct()

    fun flag(key: String): Boolean = values[key] == "1"

    fun withFlag(key: String, enabled: Boolean): IoHideConfig {
        require(key in flags)
        return copy(values = values + (key to if (enabled) "1" else "0"))
    }

    fun addTargets(input: String): IoHideConfig {
        val added = input.trim().split(Regex("[,;\\s]+"))
        require(added.isNotEmpty() && added.all { packagePattern.matches(it) })
        // Adding a package is the whole workflow: make the module's hiding features take effect
        // for it. The upstream default (match_exact=0) only matches isolated/secondary processes,
        // so a plain package would never be hidden in its main process without this.
        val merged = values + ("targets" to (targets + added).distinct().joinToString(","))
        return copy(values = merged + autoEnabledFlags.associateWith { "1" })
    }

    fun removeTarget(target: String): IoHideConfig =
        copy(values = values + ("targets" to targets.filterNot { it == target }.joinToString(",")))

    fun applyChanges(before: IoHideConfig, after: IoHideConfig): IoHideConfig =
        copy(values = values + after.values.filter { (key, value) -> before.values[key] != value })

    fun serialize(): String = values.entries.joinToString("\n", postfix = "\n") { (key, value) ->
        require(keyPattern.matches(key) && '\n' !in value && '\r' !in value)
        "$key=$value"
    }

    companion object {
        private val packagePattern = Regex("[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*)+(?::[A-Za-z0-9_.]+)?")
        private val keyPattern = Regex("[A-Za-z_][A-Za-z0-9_.-]*")
        val flags = listOf("enabled", "match_exact", "match_isolated", "match_child", "hide_status", "hide_fdmeta", "hide_sigquery", "log")
        // Everything the module needs to hide a package's processes; "log" stays under user control.
        private val autoEnabledFlags = listOf(
            "enabled", "match_exact", "match_isolated", "match_child",
            "hide_status", "hide_fdmeta", "hide_sigquery",
        )
        val defaults = linkedMapOf(
            "enabled" to "1", "targets" to "com.chunqiunativecheck",
            "match_isolated" to "1", "match_exact" to "0", "match_child" to "1",
            "io_mode" to "dynamic", "base_rchar" to "4096", "base_syscr" to "8",
            "hide_status" to "1", "hide_fdmeta" to "1", "hide_sigquery" to "1", "log" to "1",
        )

        fun parse(text: String): IoHideConfig {
            val values = defaults.toMutableMap()
            text.lineSequence().map(String::trim).filter { it.isNotEmpty() && !it.startsWith('#') }.forEach { line ->
                val pair = line.split('=', limit = 2)
                if (pair.size == 2 && keyPattern.matches(pair[0].trim())) {
                    values[pair[0].trim()] = pair[1].trim()
                }
            }
            return IoHideConfig(values)
        }
    }
}

internal fun quoteIoHideValue(value: String): String = "'" + value.replace("'", "'\\''") + "'"
