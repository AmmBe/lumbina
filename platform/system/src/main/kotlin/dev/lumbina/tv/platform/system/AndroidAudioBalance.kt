package dev.lumbina.tv.platform.system

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.lumbina.tv.core.domain.audio.AudioOutput
import dev.lumbina.tv.core.domain.audio.AudioOutputDetector
import dev.lumbina.tv.core.domain.audio.MasterBalance
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The output that sounds now, as the audio devices say: a Bluetooth speaker when one is connected,
 * else the device's own. The callback needs no permission; the devices come with it and the state
 * is read again.
 */
internal class AndroidAudioOutputDetector @Inject constructor(
    @ApplicationContext private val context: Context,
) : AudioOutputDetector {

    private val audio = context.getSystemService(AudioManager::class.java)

    private val active = MutableStateFlow(detect())
    override val active: StateFlow<AudioOutput> = active

    init {
        audio?.registerAudioDeviceCallback(
            object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) = read()
                override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) = read()
            },
            null,
        )
    }

    private fun read() {
        active.value = detect()
    }

    private fun detect(): AudioOutput = runCatching {
        val outputs = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
        if (outputs.any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }) {
            AudioOutput.Bluetooth
        } else {
            AudioOutput.Speaker
        }
    }.getOrDefault(AudioOutput.Speaker)
}

/**
 * The device's own master balance — what AudioService applies to every output. Writing it needs the
 * WRITE_SETTINGS grant, which a person gives on the system's own screen.
 */
internal class AndroidMasterBalance @Inject constructor(
    @ApplicationContext private val context: Context,
) : MasterBalance {

    override val canWrite: Boolean get() = Settings.System.canWrite(context)

    override fun write(balance: Float): Boolean = runCatching {
        Settings.System.putFloat(context.contentResolver, MASTER_BALANCE, balance)
    }.getOrDefault(false)

    override fun openWriteSettings(): Boolean = runCatching {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    private companion object {
        /** The key AudioService reads the master balance under. */
        const val MASTER_BALANCE = "master_balance"
    }
}
