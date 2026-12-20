package me.weishu.kernelsu.ui.cosmetic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keeps translucent pages over their own wallpaper, including while it loads. */
@Composable
fun DestinationBackground(content: @Composable () -> Unit) {
    val color = when (LocalUiMode.current) {
        UiMode.Material -> MaterialTheme.colorScheme.surfaceContainer
        UiMode.Miuix -> MiuixTheme.colorScheme.background
    }
    Box(Modifier.fillMaxSize().clipToBounds().background(color.copy(alpha = 1f))) {
        BackgroundLayer(LocalBackgroundState.current)
        content()
    }
}
