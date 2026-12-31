package dev.lumbina.tv.core.domain.audio

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Puts the balance set for the output that sounds on the device, and again whenever either the
 * setting or the output changes. Started by the app in the processes that stay alive; every write
 * is the whole balance, so the processes running it agree on one value.
 */
@Singleton
class AudioBalanceWatcher @Inject constructor(
    private val settings: AudioBalanceRepository,
    private val detector: AudioOutputDetector,
    private val balance: MasterBalance,
) {
    fun start(scope: CoroutineScope) {
        scope.launch {
            combine(settings.settings, detector.active) { setting, output -> setting.forOutput(output) }
                .distinctUntilChanged()
                .collect { balance.write(it) }
        }
    }
}
