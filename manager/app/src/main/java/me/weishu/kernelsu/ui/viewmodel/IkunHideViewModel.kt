package me.weishu.kernelsu.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.weishu.kernelsu.R
import me.weishu.kernelsu.data.iohide.IoHideConfig
import me.weishu.kernelsu.data.iohide.IoHideRepository
import me.weishu.kernelsu.data.iohide.IoHideSnapshot
import me.weishu.kernelsu.data.rkp.RkpAutoMatchRepository
import me.weishu.kernelsu.data.rkp.RkpAutoMatchSnapshot

data class IkunHideUiState(
    val snapshot: IoHideSnapshot = IoHideSnapshot(),
    val rkp: RkpAutoMatchSnapshot = RkpAutoMatchSnapshot(),
    val busy: Boolean = false,
    val message: Int? = null,
    val error: String? = null,
)

class IkunHideViewModel : ViewModel() {
    private val ioHideRepository = IoHideRepository()
    private val rkpRepository = RkpAutoMatchRepository()
    private val state = MutableStateFlow(IkunHideUiState())
    val uiState = state.asStateFlow()

    fun refresh() = runOperation {
        state.value.copy(
            snapshot = ioHideRepository.load(),
            rkp = rkpRepository.load(),
            message = null,
            error = null,
        )
    }

    fun update(transform: (IoHideConfig) -> IoHideConfig) = runOperation {
        state.value.copy(snapshot = ioHideRepository.update(transform), message = R.string.iohide_saved, error = null)
    }

    fun prepareInstall(context: Context, onReady: (Uri) -> Unit) = runOperation {
        onReady(ioHideRepository.prepareInstall(context))
        state.value
    }

    fun prepareRkpInstall(context: Context, onReady: (Uri) -> Unit) = runOperation {
        onReady(rkpRepository.prepareInstall(context))
        state.value
    }

    fun setRkpEnabled(enabled: Boolean) = runOperation {
        state.value.copy(rkp = rkpRepository.setEnabled(enabled), message = R.string.rkp_saved, error = null)
    }

    private fun runOperation(operation: suspend () -> IkunHideUiState) {
        if (state.value.busy) return
        state.value = state.value.copy(busy = true, message = null, error = null)
        viewModelScope.launch {
            try {
                state.value = operation().copy(busy = false)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.w("IkunHide", "operation failed", error)
                state.value = state.value.copy(
                    busy = false,
                    message = if (error is IllegalArgumentException) R.string.iohide_invalid_package else null,
                    error = if (error is IllegalArgumentException) null else error.message,
                )
            }
        }
    }
}
