package me.weishu.kernelsu.ui.screen.ikunhide

import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.iohide.IoHideConfig
import me.weishu.kernelsu.data.rkp.RkpAutoMatchRepository
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.component.material.ExpressiveScaffold
import me.weishu.kernelsu.ui.component.material.ExpressiveSwitch
import me.weishu.kernelsu.ui.component.material.TonalCard
import me.weishu.kernelsu.ui.component.material.TopBarBackButton
import me.weishu.kernelsu.ui.component.material.expressiveTopAppBarColors
import me.weishu.kernelsu.ui.navigation3.LocalNavigator
import me.weishu.kernelsu.ui.navigation3.Route
import me.weishu.kernelsu.ui.screen.flash.FlashIt
import me.weishu.kernelsu.ui.theme.isInDarkTheme
import me.weishu.kernelsu.ui.viewmodel.IkunHideUiState
import me.weishu.kernelsu.ui.viewmodel.IkunHideViewModel
import me.weishu.kernelsu.ui.util.module.Shortcut
import me.weishu.kernelsu.ui.screen.module.ShortcutType
import me.weishu.kernelsu.ui.webui.WebUIActivity
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun IkunHideScreen() {
    val viewModel = viewModel<IkunHideViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val rkpWebUILauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val content: @Composable (PaddingValues) -> Unit = { padding ->
        HideContent(
            state, padding, viewModel::update,
            onRefresh = viewModel::refresh,
            onAdvanced = {
                context.startActivity(Intent(context, WebUIActivity::class.java).setData(
                    Shortcut.buildShortcutUri("zygisk_iohide", ShortcutType.WebUI)
                ))
            },
            onInstall = {
                viewModel.prepareInstall(context) { uri ->
                    navigator.push(Route.Flash(FlashIt.FlashModules(listOf(uri))))
                }
            },
            onInstallRkp = {
                viewModel.prepareRkpInstall(context) { uri ->
                    navigator.push(Route.Flash(FlashIt.FlashModules(listOf(uri))))
                }
            },
            onOpenRkpWebUi = {
                rkpWebUILauncher.launch(
                    Intent(context, WebUIActivity::class.java).setData(
                        Shortcut.buildShortcutUri(RkpAutoMatchRepository.MODULE_ID, ShortcutType.WebUI)
                    )
                )
            },
            onRkpEnabledChange = viewModel::setRkpEnabled,
        )
    }
    when (LocalUiMode.current) {
        UiMode.Material -> ExpressiveScaffold(
            topBar = {
                LargeFlexibleTopAppBar(
                    title = { Text(stringResource(R.string.ikun_hide_title)) },
                    navigationIcon = { TopBarBackButton(onClick = { navigator.pop() }) },
                    colors = expressiveTopAppBarColors(),
                )
            },
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top),
            content = content,
        )
        UiMode.Miuix -> {
            val colors = MiuixTheme.colorScheme
            val base = if (isInDarkTheme()) darkColorScheme() else lightColorScheme()
            MaterialTheme(colorScheme = base.copy(
                primary = colors.primary, background = colors.background,
                onBackground = colors.onBackground, surface = colors.surface,
                onSurface = colors.onSurface, onSurfaceVariant = colors.onSurfaceVariantSummary,
                surfaceContainer = colors.surfaceContainer,
            )) {
                Scaffold(
                    topBar = {
                        GlassTopAppBar(
                            title = stringResource(R.string.ikun_hide_title),
                            expandable = false,
                            navigationIcon = {
                                GlassIconButton(onClick = { navigator.pop() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.iohide_back))
                                }
                            },
                        )
                    },
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun HideContent(
    state: IkunHideUiState,
    padding: PaddingValues,
    onUpdate: ((IoHideConfig) -> IoHideConfig) -> Unit,
    onRefresh: () -> Unit,
    onAdvanced: () -> Unit,
    onInstall: () -> Unit,
    onInstallRkp: () -> Unit,
    onOpenRkpWebUi: () -> Unit,
    onRkpEnabledChange: (Boolean) -> Unit,
) {
    var packageInput by rememberSaveable { mutableStateOf("") }
    val snapshot = state.snapshot
    val editable = snapshot.root && snapshot.installed && !snapshot.blocked && !state.busy
    Column(
        Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.message?.let { Text(stringResource(it)) }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        HideCard {
            Text("I/O Hide", style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.iohide_summary))
            val status = when {
                !snapshot.root -> R.string.iohide_no_root
                !snapshot.installed -> R.string.iohide_not_installed
                snapshot.blocked -> R.string.iohide_blocked
                snapshot.pending -> R.string.iohide_pending
                else -> R.string.iohide_installed
            }
            Text(stringResource(status))
            if (!snapshot.installed) {
                val supported = "arm64-v8a" in Build.SUPPORTED_ABIS
                if (!supported) Text(stringResource(R.string.iohide_arm64_only))
                FilledTonalButton(onClick = onInstall, enabled = snapshot.root && supported && !state.busy) {
                    Text(stringResource(R.string.iohide_install))
                }
            }
            FilledTonalButton(onClick = onRefresh, enabled = !state.busy) {
                Text(stringResource(R.string.iohide_refresh))
            }
        }
        if (snapshot.installed) {
            HideCard {
                val options = listOf(
                    "enabled" to R.string.iohide_enabled,
                    "match_exact" to R.string.iohide_match_exact,
                    "match_isolated" to R.string.iohide_match_isolated,
                    "match_child" to R.string.iohide_match_child,
                    "hide_status" to R.string.iohide_hide_status,
                    "hide_fdmeta" to R.string.iohide_hide_fdmeta,
                    "hide_sigquery" to R.string.iohide_hide_sigquery,
                    "log" to R.string.iohide_log,
                )
                options.forEach { (key, title) ->
                    HideToggle(stringResource(title), snapshot.config.flag(key), editable) { enabled ->
                        onUpdate { it.withFlag(key, enabled) }
                    }
                }
                Text(stringResource(R.string.iohide_restart_apps), style = MaterialTheme.typography.bodySmall)
                FilledTonalButton(onClick = onAdvanced, enabled = editable && !snapshot.pending) {
                    Text(stringResource(R.string.iohide_advanced))
                }
            }
            HideCard {
                Text(stringResource(R.string.iohide_targets), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.iohide_targets_summary), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = packageInput, onValueChange = { packageInput = it },
                    modifier = Modifier.fillMaxWidth(), enabled = editable,
                    label = { Text(stringResource(R.string.iohide_package)) },
                    singleLine = true,
                )
                FilledTonalButton(
                    onClick = { onUpdate { it.addTargets(packageInput) } },
                    enabled = editable && packageInput.isNotBlank(),
                ) { Text(stringResource(R.string.iohide_add)) }
                snapshot.config.targets.forEach { target ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(target, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onUpdate { it.removeTarget(target) } }, enabled = editable) {
                            Icon(Icons.Filled.Delete, stringResource(R.string.iohide_remove, target))
                        }
                    }
                }
                if (snapshot.config.targets.isEmpty()) Text(stringResource(R.string.iohide_empty))
            }
        }
        val rkp = state.rkp
        HideCard {
            Text("RKP-Mfr-Auto-Match", style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.rkp_summary))
            val status = when {
                !rkp.root -> R.string.iohide_no_root
                !rkp.installed -> R.string.rkp_not_installed
                rkp.removing -> R.string.rkp_removing
                rkp.disabled -> R.string.rkp_disabled
                rkp.pending -> R.string.iohide_pending
                else -> R.string.rkp_installed
            }
            Text(stringResource(status))
            if (rkp.installed) rkp.version?.let {
                Text(stringResource(R.string.rkp_version, it), style = MaterialTheme.typography.bodySmall)
            }
            if (rkp.installed) {
                HideToggle(
                    title = stringResource(R.string.rkp_enabled),
                    checked = !rkp.disabled,
                    enabled = !rkp.removing && !state.busy,
                    onChange = onRkpEnabledChange,
                )
                // The WebUI activity reads the active module directory, which does not exist
                // for a module that is only staged in modules_update until the next boot.
                if (rkp.usable && !rkp.pending) {
                    FilledTonalButton(onClick = onOpenRkpWebUi, enabled = !state.busy) {
                        Text(stringResource(R.string.rkp_open_webui))
                    }
                }
            } else {
                FilledTonalButton(onClick = onInstallRkp, enabled = rkp.root && !state.busy) {
                    Text(stringResource(R.string.rkp_install))
                }
            }
            FilledTonalButton(onClick = onRefresh, enabled = !state.busy) {
                Text(stringResource(R.string.iohide_refresh))
            }
            Text(stringResource(R.string.rkp_restart_hint), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun HideCard(content: @Composable () -> Unit) {
    val body: @Composable () -> Unit = {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
    when (LocalUiMode.current) {
        UiMode.Material -> TonalCard(Modifier.fillMaxWidth()) { body() }
        UiMode.Miuix -> Card(Modifier.fillMaxWidth()) { body() }
    }
}

@Composable
private fun HideToggle(title: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    when (LocalUiMode.current) {
        UiMode.Material -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, modifier = Modifier.weight(1f))
            ExpressiveSwitch(checked = checked, onCheckedChange = onChange, enabled = enabled)
        }
        UiMode.Miuix -> SwitchPreference(title = title, checked = checked, enabled = enabled, onCheckedChange = onChange)
    }
}
