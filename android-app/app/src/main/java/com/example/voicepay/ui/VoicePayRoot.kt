package com.example.voicepay.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.voicepay.ui.components.DemoBanner
import com.example.voicepay.ui.screens.AddContactScreen
import com.example.voicepay.ui.screens.AmountEntryScreen
import com.example.voicepay.ui.screens.AwaitingUpiScreen
import com.example.voicepay.ui.screens.ConfirmScreen
import com.example.voicepay.ui.screens.ContactsScreen
import com.example.voicepay.ui.screens.FailureScreen
import com.example.voicepay.ui.screens.IdleScreen
import com.example.voicepay.ui.screens.LanguageSelectScreen
import com.example.voicepay.ui.screens.ListeningScreen
import com.example.voicepay.ui.screens.NeedInfoScreen
import com.example.voicepay.ui.screens.ProcessingScreen
import com.example.voicepay.ui.screens.ResultScreen
import com.example.voicepay.ui.screens.SettingsScreen

@Composable
fun VoicePayRoot(viewModel: PayViewModel) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val micLevel by viewModel.micLevel.collectAsStateWithLifecycle()
    val addContactError by viewModel.addContactError.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.startListening() else viewModel.onMicPermissionDenied()
    }
    // Every "speak" button goes through here so the microphone permission is always checked first.
    val onSpeak: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.startListening() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    BackHandler(enabled = viewModel.handlesBack(screen)) { viewModel.back() }

    Scaffold(
        topBar = { if (settings.demo.enabled) DemoBanner() },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            when (val s = screen) {
                is Screen.LanguageSelect -> LanguageSelectScreen(
                    firstRun = s.firstRun,
                    current = settings.language,
                    onSelect = viewModel::selectLanguage,
                    onBack = viewModel::back,
                )
                Screen.Idle -> IdleScreen(
                    languageName = settings.language?.nativeName.orEmpty(),
                    onSpeak = onSpeak,
                    onContacts = viewModel::openContacts,
                    onSettings = viewModel::openSettings,
                )
                Screen.Listening -> ListeningScreen(
                    micLevel = micLevel,
                    onDone = viewModel::stopListening,
                    onCancel = viewModel::cancel,
                )
                is Screen.Processing -> ProcessingScreen(kind = s.kind, onCancel = viewModel::cancel)
                is Screen.NeedInfo -> NeedInfoScreen(prompt = s.prompt, onSpeak = onSpeak, onCancel = viewModel::cancel)
                is Screen.Confirm -> ConfirmScreen(
                    payment = s.payment,
                    demo = s.demo,
                    onConfirm = viewModel::confirmPayment,
                    onCancel = viewModel::cancel,
                    onReadAloud = viewModel::readPaymentAloud,
                )
                is Screen.AwaitingUpi -> AwaitingUpiScreen(
                    payment = s.payment,
                    onClosedWithoutResult = { viewModel.onUpiResult(null) },
                )
                is Screen.Result -> ResultScreen(
                    payment = s.payment,
                    outcome = s.outcome,
                    simulated = s.simulated,
                    onTryAgain = viewModel::retryPayment,
                    onDone = viewModel::cancel,
                )
                is Screen.Failure -> FailureScreen(
                    message = s.message,
                    offerContacts = s.offerContacts,
                    onRetry = onSpeak,
                    onContacts = viewModel::openContacts,
                    onCancel = viewModel::cancel,
                )
                Screen.Contacts -> ContactsScreen(
                    contacts = contacts,
                    onSelect = viewModel::selectContact,
                    onDelete = viewModel::deleteContact,
                    onAdd = viewModel::openAddContact,
                    onBack = viewModel::back,
                )
                Screen.AddContact -> AddContactScreen(
                    errorRes = addContactError,
                    onSave = viewModel::saveContact,
                    onCancel = viewModel::back,
                )
                is Screen.AmountEntry -> AmountEntryScreen(
                    contact = s.contact,
                    onContinue = viewModel::submitAmount,
                    onBack = viewModel::back,
                )
                Screen.Settings -> SettingsScreen(
                    settings = settings,
                    onChangeLanguage = viewModel::openLanguagePicker,
                    onDemoChange = viewModel::updateDemo,
                    onBack = viewModel::back,
                )
            }
        }
    }
}
