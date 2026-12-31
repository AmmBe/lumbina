package dev.lumbina.tv.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import dev.lumbina.tv.core.domain.audio.AudioOutput
import dev.lumbina.tv.core.domain.audio.forOutput
import dev.lumbina.tv.core.ui.LumbinaPopup
import kotlin.math.roundToInt

/** The steps of a balance: 21, from all left through centred to all right. */
private const val STEP_COUNT = 21

/** The step where the balance is centred. */
private const val CENTER_STEP = 10

/** One step of the balance: one percent of the way from one side to the other. */
private const val STEP_SIZE = 0.01f

/**
 * The balance for the output that sounds now, Bluetooth included. Each row opens a card (◀ ▶ step,
 * OK close) and the step is on the device at once; the grant row shows only while the WRITE_SETTINGS
 * grant is missing, since the balance is the device's own master balance.
 */
@Composable
fun SoundPanel(
    state: SoundSettingsViewModel.SoundState?,
    onBalance: (AudioOutput, Float) -> Unit,
    onPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state == null) return
    // The row whose slider is open, if any: the card covers the panel while it is.
    var adjusting by rememberSaveable { mutableStateOf<AudioOutput?>(null) }
    SettingsColumn(modifier) {
        Note(stringResource(R.string.sound_note))
        Fact(
            label = stringResource(R.string.sound_active),
            value = stringResource(
                if (state.active == AudioOutput.Bluetooth) {
                    R.string.sound_output_bluetooth
                } else {
                    R.string.sound_output_speaker
                },
            ),
        )
        BalanceRow(
            title = stringResource(R.string.sound_balance_bluetooth),
            value = state.settings.bluetooth,
            onOpen = { adjusting = AudioOutput.Bluetooth },
        )
        BalanceRow(
            title = stringResource(R.string.sound_balance_speaker),
            value = state.settings.speaker,
            onOpen = { adjusting = AudioOutput.Speaker },
        )
        if (!state.canWrite) {
            SettingRow(
                onClick = onPermission,
                headlineContent = { Text(stringResource(R.string.sound_permission)) },
                supportingContent = { Text(stringResource(R.string.sound_permission_hint)) },
            )
        }
    }
    adjusting?.let { output ->
        BalanceSlider(
            output = output,
            value = state.settings.forOutput(output),
            onBalance = { onBalance(output, it) },
            onDone = { adjusting = null },
        )
    }
}

/** A row showing the balance as set; OK opens its card. */
@Composable
private fun BalanceRow(title: String, value: Float, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    SettingRow(
        onClick = onOpen,
        headlineContent = { Text(title) },
        supportingContent = { Text(balanceName(value)) },
        modifier = modifier,
    )
}

/** The open card: the balance in words, its steps, ◀ ▶ to change, OK to close. */
@Composable
private fun BalanceSlider(
    output: AudioOutput,
    value: Float,
    onBalance: (Float) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LumbinaPopup(onDismissRequest = onDone) {
        // Fills the screen so the card sits in its middle, wherever the panel is laid out.
        Box(modifier.fillMaxSize(), Alignment.Center) {
            val title = stringResource(
                if (output == AudioOutput.Bluetooth) {
                    R.string.sound_balance_bluetooth
                } else {
                    R.string.sound_balance_speaker
                },
            )
            SliderCard(
                title = title,
                note = stringResource(R.string.sound_slider_note),
                value = balanceName(value),
                at = stepFor(value),
                usual = CENTER_STEP,
                count = STEP_COUNT,
                keys = stringResource(R.string.sound_slider_keys),
                barWidth = 16.dp,
                onKey = { pressed ->
                    when (pressed) {
                        Key.DirectionLeft -> onBalance(valueAt((stepFor(value) - 1).coerceIn(0, STEP_COUNT - 1)))
                        Key.DirectionRight -> onBalance(valueAt((stepFor(value) + 1).coerceIn(0, STEP_COUNT - 1)))
                        Key.DirectionCenter, Key.Enter -> onDone()
                        else -> Unit
                    }
                },
            )
        }
    }
}

/** The balance in words: centred, or how far to one side in percents. */
@ReadOnlyComposable
@Composable
private fun balanceName(value: Float): String = when {
    value == 0f -> stringResource(R.string.balance_center)
    value < 0f -> stringResource(R.string.balance_left, percentOf(-value))
    else -> stringResource(R.string.balance_right, percentOf(value))
}

/** How many percents the distance is: one step is one percent. */
private fun percentOf(distance: Float): Int = (distance / STEP_SIZE).roundToInt().coerceIn(0, CENTER_STEP)

/** Where [value] sits on the steps: the step it is at, kept within them. */
private fun stepFor(value: Float): Int = (value / STEP_SIZE).roundToInt().plus(CENTER_STEP).coerceIn(0, STEP_COUNT - 1)

/** The balance of the [index]-th step. */
private fun valueAt(index: Int): Float = (index - CENTER_STEP) * STEP_SIZE
