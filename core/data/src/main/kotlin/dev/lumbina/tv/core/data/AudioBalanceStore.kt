package dev.lumbina.tv.core.data

import dev.lumbina.tv.core.domain.audio.AudioBalanceSettings
import kotlinx.serialization.Serializable

@Serializable
internal data class StoredAudioBalance(val bluetooth: Float = 0f, val speaker: Float = 0f)

internal fun StoredAudioBalance.toDomain() = AudioBalanceSettings(bluetooth, speaker)

internal fun AudioBalanceSettings.toStored() = StoredAudioBalance(bluetooth, speaker)
