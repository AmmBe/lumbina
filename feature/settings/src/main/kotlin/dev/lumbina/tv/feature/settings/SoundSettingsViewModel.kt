package dev.lumbina.tv.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.lumbina.tv.core.domain.audio.AudioBalanceRepository
import dev.lumbina.tv.core.domain.audio.AudioBalanceSettings
import dev.lumbina.tv.core.domain.audio.AudioOutput
import dev.lumbina.tv.core.domain.audio.AudioOutputDetector
import dev.lumbina.tv.core.domain.audio.MasterBalance
import dev.lumbina.tv.core.ui.WhileUiSubscribed
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SoundSettingsViewModel @Inject constructor(
    private val settings: AudioBalanceRepository,
    private val detector: AudioOutputDetector,
    private val balance: MasterBalance,
) : ViewModel() {

    /** The balances as set, the output that sounds now, and whether the grant for writing is given. */
    data class SoundState(
        val settings: AudioBalanceSettings,
        val active: AudioOutput,
        val canWrite: Boolean,
    )

    // Bumped when the page comes back, so the grant's state is read again.
    private val resumed = MutableStateFlow(0)

    val state: StateFlow<SoundState?> =
        combine(settings.settings, detector.active, resumed) { setting, active, _ ->
            SoundState(setting, active, balance.canWrite)
        }.stateIn(viewModelScope, WhileUiSubscribed, null)

    fun refresh() {
        resumed.value += 1
    }

    fun setBalance(output: AudioOutput, value: Float) {
        viewModelScope.launch {
            settings.update {
                when (output) {
                    AudioOutput.Bluetooth -> it.copy(bluetooth = value)
                    AudioOutput.Speaker -> it.copy(speaker = value)
                }
            }
        }
    }

    fun openPermission() {
        balance.openWriteSettings()
    }
}
