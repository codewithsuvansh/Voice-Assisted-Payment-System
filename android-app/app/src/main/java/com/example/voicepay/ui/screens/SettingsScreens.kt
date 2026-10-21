package com.example.voicepay.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.voicepay.BuildConfig
import com.example.voicepay.R
import com.example.voicepay.settings.AppLanguage
import com.example.voicepay.settings.AppSettings
import com.example.voicepay.settings.DemoPaymentOutcome
import com.example.voicepay.settings.DemoSettings
import com.example.voicepay.settings.DemoVoiceReply
import com.example.voicepay.ui.components.BigOutlinedButton
import com.example.voicepay.ui.components.BodyText
import com.example.voicepay.ui.components.Title
import com.example.voicepay.ui.components.TopBackRow
import com.example.voicepay.ui.theme.LocalExtraColors

@Composable
fun LanguageSelectScreen(
    firstRun: Boolean,
    current: AppLanguage?,
    onSelect: (AppLanguage) -> Unit,
    onBack: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (!firstRun) TopBackRow(stringResource(R.string.language), onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .selectableGroup(),
        ) {
            Title(stringResource(R.string.language_title))
            BodyText(stringResource(R.string.language_hint))
            AppLanguage.entries.forEach { language ->
                val selected = language == current
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(language) }),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                        Text(language.nativeName, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        if (language.nativeName != language.englishName) {
                            Text(language.englishName, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChangeLanguage: () -> Unit,
    onDemoChange: (DemoSettings) -> Unit,
    onBack: () -> Unit,
) {
    val demo = settings.demo
    var confirmDisableDemo by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopBackRow(stringResource(R.string.settings), onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
        ) {
            SectionHeading(stringResource(R.string.language))
            Text(
                settings.language?.let { "${it.nativeName} (${it.englishName})" } ?: "",
                style = MaterialTheme.typography.bodyLarge,
            )
            BigOutlinedButton(stringResource(R.string.change_language), onChangeLanguage)

            HorizontalDivider()

            SectionHeading(stringResource(R.string.demo_mode))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .toggleable(
                        value = demo.enabled,
                        role = Role.Switch,
                        onValueChange = { enable ->
                            if (enable) onDemoChange(demo.copy(enabled = true)) else confirmDisableDemo = true
                        },
                    ),
            ) {
                Text(
                    stringResource(if (demo.enabled) R.string.demo_mode_on else R.string.demo_mode_off),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = demo.enabled, onCheckedChange = null)
            }
            Text(
                stringResource(if (demo.enabled) R.string.demo_mode_on_description else R.string.demo_mode_off_description),
                style = MaterialTheme.typography.bodyMedium,
                color = if (demo.enabled) MaterialTheme.colorScheme.onSurfaceVariant else LocalExtraColors.current.warning,
            )

            if (demo.enabled) {
                SectionHeading(stringResource(R.string.demo_voice_reply))
                RadioGroup(
                    options = DemoVoiceReply.entries,
                    selected = demo.voiceReply,
                    label = { stringResource(it.labelRes()) },
                    onSelect = { onDemoChange(demo.copy(voiceReply = it)) },
                )
                SectionHeading(stringResource(R.string.demo_payment_result))
                RadioGroup(
                    options = DemoPaymentOutcome.entries,
                    selected = demo.paymentOutcome,
                    label = { stringResource(it.labelRes()) },
                    onSelect = { onDemoChange(demo.copy(paymentOutcome = it)) },
                )
            }

            HorizontalDivider()
            Text(
                stringResource(R.string.settings_backend_url, BuildConfig.BACKEND_URL),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (confirmDisableDemo) {
        AlertDialog(
            onDismissRequest = { confirmDisableDemo = false },
            title = { Text(stringResource(R.string.demo_disable_title)) },
            text = { Text(stringResource(R.string.demo_disable_body), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { onDemoChange(demo.copy(enabled = false)); confirmDisableDemo = false }) {
                    Text(stringResource(R.string.demo_disable_confirm), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDisableDemo = false }) {
                    Text(stringResource(R.string.demo_disable_keep), style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
}

@Composable
private fun <T> RadioGroup(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Column(Modifier.selectableGroup()) {
        options.forEach { option ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .selectable(selected = option == selected, role = Role.RadioButton, onClick = { onSelect(option) }),
            ) {
                RadioButton(selected = option == selected, onClick = null)
                Text(label(option), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
            }
        }
    }
}

private fun DemoVoiceReply.labelRes(): Int = when (this) {
    DemoVoiceReply.REAL_BACKEND -> R.string.demo_reply_real_backend
    DemoVoiceReply.CONFIRM -> R.string.demo_reply_confirm
    DemoVoiceReply.NEED_INFO -> R.string.demo_reply_need_info
    DemoVoiceReply.CONTACT_NOT_FOUND -> R.string.demo_reply_contact_not_found
    DemoVoiceReply.NOT_UNDERSTOOD -> R.string.demo_reply_not_understood
}

private fun DemoPaymentOutcome.labelRes(): Int = when (this) {
    DemoPaymentOutcome.SUCCESS -> R.string.demo_outcome_success
    DemoPaymentOutcome.FAILURE -> R.string.demo_outcome_failure
    DemoPaymentOutcome.NO_RESPONSE -> R.string.demo_outcome_no_response
}
