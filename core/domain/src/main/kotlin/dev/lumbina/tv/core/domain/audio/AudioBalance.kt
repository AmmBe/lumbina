package dev.lumbina.tv.core.domain.audio

import dev.lumbina.tv.core.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.StateFlow

/** Where the sound comes from now, as far as the balance cares: a Bluetooth speaker or the device's own. */
enum class AudioOutput { Bluetooth, Speaker }

/** The balance set for each output: -1 all left, 0 centred, 1 all right. */
data class AudioBalanceSettings(val bluetooth: Float = 0f, val speaker: Float = 0f)

typealias AudioBalanceRepository = SettingsRepository<AudioBalanceSettings>

/** The balance of [output] — what to put on the device while [output] is what sounds. */
fun AudioBalanceSettings.forOutput(output: AudioOutput): Float = when (output) {
    AudioOutput.Bluetooth -> bluetooth
    AudioOutput.Speaker -> speaker
}

/** What sounds now, as the device's audio devices say. */
interface AudioOutputDetector {
    val active: StateFlow<AudioOutput>
}

/**
 * The device's own master balance — what AudioService applies to every output, Bluetooth included.
 * Writing it needs the WRITE_SETTINGS grant, which a person gives on the system's own screen.
 */
interface MasterBalance {
    /** Whether the grant is given; false until it is. */
    val canWrite: Boolean

    /** False where the grant is missing or the write fails; the old balance stays. */
    fun write(balance: Float): Boolean

    /** Opens the system screen that gives the grant; false where the device has no such screen. */
    fun openWriteSettings(): Boolean
}
