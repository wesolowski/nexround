package de.vexlano.nexround.ui.timer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.vexlano.nexround.R
import de.vexlano.nexround.data.TimerTextSize
import de.vexlano.nexround.ui.BackButton

/**
 * Timer for one workout, readable from a distance, on a plain grey background while active. Renders [display] only;
 * the remaining time is drawn in [textSize]. The back arrow calls [onBack].
 */
@Composable
fun TimerScreen(
    display: TimerDisplay,
    textSize: TimerTextSize,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val background = if (display.isActive) colors.surfaceVariant else colors.background
    val content = if (display.isActive) colors.onSurfaceVariant else colors.onBackground
    CompositionLocalProvider(LocalContentColor provides content) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(background)
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                if (display.canGoBack) BackButton(onBack = onBack, modifier = Modifier.align(Alignment.CenterStart))
                Text(text = display.workoutName, style = MaterialTheme.typography.headlineSmall)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = headline(display),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            RemainingTime(display, textSize)
            display.round?.let { round ->
                Text(
                    text = display.totalRounds?.let { stringResource(R.string.timer_round_of, round, it) }
                        ?: stringResource(R.string.timer_round, round),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            display.nextPhaseName?.let {
                Text(
                    text = stringResource(R.string.timer_next, it),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Controls(display, onStart, onPause, onResume, onStop)
        }
    }
}

/**
 * [TimerTextSize.NORMAL] keeps the fixed original sizes. Larger sizes grow up to their maximum and shrink to the
 * available width, never below the normal size, so the time stays on one line.
 */
@Composable
private fun RemainingTime(display: TimerDisplay, textSize: TimerTextSize) {
    val isCountdown = display.countdownSeconds != null
    val normalSize = if (isCountdown) RemainingTimeFontSize.COUNTDOWN_NORMAL else RemainingTimeFontSize.TIME_NORMAL
    val style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
    val maxSize = when (textSize) {
        TimerTextSize.NORMAL -> null
        TimerTextSize.LARGE -> if (isCountdown) RemainingTimeFontSize.COUNTDOWN_LARGE else RemainingTimeFontSize.TIME_LARGE
        TimerTextSize.EXTRA_LARGE -> if (isCountdown) RemainingTimeFontSize.COUNTDOWN_EXTRA_LARGE else RemainingTimeFontSize.TIME_EXTRA_LARGE
    }
    Text(
        text = display.countdownSeconds?.toString() ?: display.timeText,
        fontSize = normalSize,
        fontWeight = FontWeight.Bold,
        style = if (maxSize == null) style else style.copy(lineHeight = TextUnit.Unspecified),
        maxLines = 1,
        autoSize = maxSize?.let { TextAutoSize.StepBased(minFontSize = normalSize, maxFontSize = it) },
    )
}

private object RemainingTimeFontSize {
    val TIME_NORMAL = 100.sp
    val TIME_LARGE = 120.sp
    val TIME_EXTRA_LARGE = 200.sp
    val COUNTDOWN_NORMAL = 180.sp
    val COUNTDOWN_LARGE = 230.sp
    val COUNTDOWN_EXTRA_LARGE = 280.sp
}

@Composable
private fun headline(display: TimerDisplay): String = when (display.status) {
    TimerStatus.PAUSED -> stringResource(R.string.timer_paused)
    TimerStatus.FINISHED -> stringResource(R.string.timer_finished)
    TimerStatus.IDLE, TimerStatus.COUNTDOWN, TimerStatus.RUNNING -> display.phaseName.orEmpty()
}

@Composable
private fun Controls(
    display: TimerDisplay,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
) {
    val buttonModifier = Modifier.height(72.dp)
    val iconModifier = Modifier.size(40.dp)
    if (display.canStart) {
        Button(onClick = onStart, modifier = buttonModifier.fillMaxWidth()) {
            Text(text = stringResource(R.string.action_start), fontSize = 24.sp)
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = if (display.canResume) onResume else onPause,
            enabled = display.canPause || display.canResume,
            modifier = buttonModifier.weight(1f),
        ) {
            if (display.canResume) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.action_resume),
                    modifier = iconModifier,
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_pause),
                    contentDescription = stringResource(R.string.action_pause),
                    modifier = iconModifier,
                )
            }
        }
        OutlinedButton(
            onClick = onStop,
            enabled = display.canStop,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LocalContentColor.current),
            border = BorderStroke(2.dp, LocalContentColor.current),
            modifier = buttonModifier.weight(1f),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_stop),
                contentDescription = stringResource(R.string.action_stop),
                modifier = iconModifier,
            )
        }
    }
}
