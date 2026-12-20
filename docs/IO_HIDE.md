# Bundled I/O Hide integration

Settings > ikunSU Hide manages the user-supplied I/O Hide v2.0.1 module.
Installation uses the existing ksud module installation/log screen. It is an
explicit action; opening settings never installs or starts a module.

The supplied directory contained a prebuilt ARM64 Zygisk library, config,
installer, WebUI and GPL-3.0 license. It did not contain native source code.
All files are stored byte-for-byte in
`manager/app/src/main/assets/iohide/zygisk_iohide-v2.0.1.zip`, including LICENSE.
The original WebUI remains available through the module page for its advanced
I/O mode and base-counter settings. A working Zygisk provider is required.

- Module id: `zygisk_iohide`
- Version: `v2.0.1`, versionCode `21`
- Author from module.prop: `MONTAGEM JeTeeZnTmax`
- ZIP SHA-256: `78ba94a744e6c88483c8dc0f90b4845b9f02422335c3d516d6246ac4a37bf840`
- arm64-v8a.so SHA-256: `3d1750d1fb5bd684200134cfe3fa14fb18d05e92ce80ced163c6c70519fe236e`

The native settings page supports enable/disable, process matching, status/FD/
signal-query options, logging, and adding/removing comma-separated packages or
package:process entries. The upstream defaults (`match_exact=0`, which only
matches isolated/secondary processes) are kept until a package is added. Adding
package names through the Manager automatically sets `enabled=1`,
`match_exact=1`, `match_isolated=1`, `match_child=1`, `hide_status=1`,
`hide_fdmeta=1` and `hide_sigquery=1`, so the module's hiding features take
effect for the added package's main, isolated and child processes. Every switch
can still be turned off afterwards; `log` is never changed automatically.
Unknown configuration keys, I/O mode and base counters survive Manager edits.
Values are shell-quoted as data and writes use a temporary file plus rename.
If an update is staged, configuration is saved in both the live and staged
module directories so the update does not discard the new package list.

The UI distinguishes installation, pending reboot, disabled/removing and missing
Root. An installed module is not reported as proof of runtime Zygisk loading.
Config changes require restarting target apps; first installation requires a
device reboot. No target app is force-stopped automatically.

## Verification

The signed 3.3.2-8 Manager (`32770`) was installed on a rooted Xiaomi 14 Ultra
running Android 17. The page read the persisted configuration instead of
defaults, toggling main-process matching saved and updated the UI, and adding
`com.hons.ikuncheck` appended the target and automatically enabled the hiding
flags. The saved file was checked directly on the device. These checks cover
the Manager integration; they do not verify that Zygisk injects the module into
a particular target app.
