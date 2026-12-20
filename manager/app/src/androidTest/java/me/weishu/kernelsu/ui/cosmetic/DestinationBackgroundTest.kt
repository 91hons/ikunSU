package me.weishu.kernelsu.ui.cosmetic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import me.weishu.kernelsu.ui.LocalUiMode
import me.weishu.kernelsu.ui.UiMode
import me.weishu.kernelsu.ui.theme.KernelSUTheme
import me.weishu.kernelsu.ui.theme.ThemeController
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File

@RunWith(Parameterized::class)
class DestinationBackgroundTest(private val mode: UiMode) {
    @get:Rule
    val compose = createComposeRule()

    private var expected = Color.Unspecified

    private fun show(background: BackgroundState) {
        compose.setContent {
            CompositionLocalProvider(LocalUiMode provides mode, LocalBackgroundState provides background) {
                KernelSUTheme(appSettings = ThemeController.getAppSettings(), uiMode = mode) {
                    expected = when (mode) {
                        UiMode.Material -> MaterialTheme.colorScheme.surfaceContainer
                        UiMode.Miuix -> MiuixTheme.colorScheme.background
                    }.copy(alpha = 1f)
                    RetainedPageStack()
                }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun RetainedPageStack() {
        Box(Modifier.fillMaxSize().testTag("stack")) {
            // Represents content retained by the navigation library under a child page.
            Box(Modifier.fillMaxSize().background(Color.Red))
            DestinationBackground {
                Box(Modifier.fillMaxSize())
            }
        }
    }

    private fun pixel(): Int = compose.onNodeWithTag("stack").captureToImage().toPixelMap()[20, 20].toArgb()

    @Test
    fun missingWallpaperStillMasksPreviousPage() {
        show(BackgroundState(uri = "file:///missing-ikunsu-background.png", alpha = 0.1f, dim = 0f))
        assertEquals(expected.toArgb(), pixel())
    }

    @Test
    fun disabledWallpaperStillMasksPreviousPage() {
        show(BackgroundState())
        assertEquals(expected.toArgb(), pixel())
    }

    @Test
    fun transparentWallpaperCannotExposePreviousPage() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "transparent-background-test.png")
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        try {
            show(BackgroundState(uri = Uri.fromFile(file).toString(), alpha = 0.1f, dim = 0f))
            assertEquals(expected.toArgb(), pixel())
        } finally {
            file.delete()
        }
    }

    @Test
    fun chosenWallpaperRemainsVisibleOverOpaqueBacking() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "opaque-background-test.png")
        val bitmap = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.BLUE)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        try {
            show(BackgroundState(uri = Uri.fromFile(file).toString(), alpha = 0.1f, dim = 0f))
            compose.waitUntil(10_000) { pixel() == Color.Blue.toArgb() }
            assertEquals(Color.Blue.toArgb(), pixel())
        } finally {
            file.delete()
        }
    }

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun modes() = UiMode.entries.map { arrayOf(it) }
    }
}
