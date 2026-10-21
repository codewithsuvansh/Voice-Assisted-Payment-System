package com.example.voicepay.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.voicepay.R
import com.example.voicepay.ui.ProcessingKind
import com.example.voicepay.ui.UiText
import com.example.voicepay.ui.components.BigButton
import com.example.voicepay.ui.components.BigOutlinedButton
import com.example.voicepay.ui.components.BodyText
import com.example.voicepay.ui.components.MicButton
import com.example.voicepay.ui.components.ScreenColumn
import com.example.voicepay.ui.components.StatusIcon
import com.example.voicepay.ui.components.Title
import com.example.voicepay.ui.components.resolve

@Composable
fun IdleScreen(languageName: String, onSpeak: () -> Unit, onContacts: () -> Unit, onSettings: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onSettings, modifier = Modifier.heightIn(min = 56.dp)) {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.labelLarge)
            }
        }
        ScreenColumn(Modifier.weight(1f)) {
            Title(stringResource(R.string.idle_title))
            MicButton(onClick = onSpeak, contentDescription = stringResource(R.string.idle_mic_description))
            BodyText(stringResource(R.string.idle_example))
            BigOutlinedButton(stringResource(R.string.contacts), onContacts, icon = R.drawable.ic_person)
            Text(
                stringResource(R.string.idle_language, languageName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun ListeningScreen(micLevel: Float, onDone: () -> Unit, onCancel: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900), RepeatMode.Reverse),
        label = "pulse",
    )
    val level by animateFloatAsState(targetValue = micLevel.coerceIn(0f, 1f), label = "level")
    val ringColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)

    ScreenColumn {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
            Box(
                Modifier
                    .size(190.dp)
                    .graphicsLayer {
                        val scale = pulse + level * 0.35f
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(ringColor, CircleShape),
            )
            MicButton(
                onClick = onDone,
                contentDescription = stringResource(R.string.listening_done),
                size = 170.dp,
                icon = R.drawable.ic_stop,
            )
        }
        Title(
            stringResource(R.string.listening_title),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        BodyText(stringResource(R.string.listening_hint))
        BigButton(stringResource(R.string.listening_done), onDone)
        BigOutlinedButton(stringResource(R.string.cancel), onCancel)
    }
}

@Composable
fun ProcessingScreen(kind: ProcessingKind, onCancel: () -> Unit) {
    ScreenColumn {
        CircularProgressIndicator(modifier = Modifier.size(96.dp), strokeWidth = 8.dp)
        Title(
            stringResource(if (kind == ProcessingKind.DEMO_PAYMENT) R.string.processing_demo_payment else R.string.processing_title),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (kind == ProcessingKind.DEMO_PAYMENT) {
            BodyText(stringResource(R.string.processing_demo_payment_hint))
        }
        BigOutlinedButton(stringResource(R.string.cancel), onCancel)
    }
}

@Composable
fun NeedInfoScreen(prompt: UiText, onSpeak: () -> Unit, onCancel: () -> Unit) {
    ScreenColumn {
        StatusIcon(R.drawable.ic_info, MaterialTheme.colorScheme.primary)
        Title(stringResource(R.string.need_info_title))
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                prompt.resolve(),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(20.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        BodyText(stringResource(R.string.need_info_hint))
        BigButton(stringResource(R.string.speak_again), onSpeak, icon = R.drawable.ic_mic)
        BigOutlinedButton(stringResource(R.string.cancel), onCancel)
    }
}

@Composable
fun FailureScreen(
    message: UiText,
    offerContacts: Boolean,
    onRetry: () -> Unit,
    onContacts: () -> Unit,
    onCancel: () -> Unit,
) {
    ScreenColumn {
        StatusIcon(R.drawable.ic_error, MaterialTheme.colorScheme.error)
        Title(stringResource(R.string.failure_title))
        BodyText(
            message.resolve(),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurface,
        )
        BigButton(stringResource(R.string.try_again), onRetry, icon = R.drawable.ic_mic)
        if (offerContacts) {
            BigOutlinedButton(stringResource(R.string.open_contacts), onContacts, icon = R.drawable.ic_person)
        }
        BigOutlinedButton(stringResource(R.string.cancel), onCancel)
    }
}
