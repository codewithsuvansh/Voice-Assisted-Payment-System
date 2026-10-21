package com.example.voicepay.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.voicepay.R
import com.example.voicepay.VoicePayApplication
import com.example.voicepay.data.Contact
import com.example.voicepay.data.ContactRepository
import com.example.voicepay.demo.DemoBackend
import com.example.voicepay.demo.DemoPaymentSimulator
import com.example.voicepay.network.PayApiException
import com.example.voicepay.network.PayBackend
import com.example.voicepay.network.PayResponse
import com.example.voicepay.network.PayResponseMapper
import com.example.voicepay.network.VoiceReply
import com.example.voicepay.payment.Money
import com.example.voicepay.payment.PaymentDetails
import com.example.voicepay.payment.UpiResultParser
import com.example.voicepay.payment.UpiUri
import com.example.voicepay.payment.Vpa
import com.example.voicepay.settings.AppLanguage
import com.example.voicepay.settings.AppSettings
import com.example.voicepay.settings.DemoSettings
import com.example.voicepay.settings.SettingsStore
import com.example.voicepay.voice.AudioRecorder
import com.example.voicepay.voice.SpeechPlayer
import com.example.voicepay.voice.WavWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.InterruptedIOException

class PayViewModel(
    private val settingsStore: SettingsStore,
    private val contactRepository: ContactRepository,
    private val backend: PayBackend,
    private val recorder: AudioRecorder,
    private val speech: SpeechPlayer,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsStore.settings

    val contacts: StateFlow<List<Contact>> = contactRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _screen = MutableStateFlow<Screen>(
        if (settings.value.language == null) Screen.LanguageSelect(firstRun = true) else Screen.Idle,
    )
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _micLevel = MutableStateFlow(0f)
    val micLevel: StateFlow<Float> = _micLevel.asStateFlow()

    private val _addContactError = MutableStateFlow<Int?>(null)
    val addContactError: StateFlow<Int?> = _addContactError.asStateFlow()

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    val effects: Flow<Effect> = _effects.receiveAsFlow()

    /** The current recording, /pay request, or simulated payment. Only one runs at a time. */
    private var work: Job? = null

    private val language: AppLanguage get() = settings.value.language ?: AppLanguage.ENGLISH

    // ---- Language and settings ----

    fun selectLanguage(language: AppLanguage) {
        val firstRun = (_screen.value as? Screen.LanguageSelect)?.firstRun == true
        settingsStore.setLanguage(language)
        _screen.value = if (firstRun) Screen.Idle else Screen.Settings
    }

    fun openSettings() = goTo(Screen.Settings)

    fun openLanguagePicker() = goTo(Screen.LanguageSelect(firstRun = false))

    fun updateDemo(demo: DemoSettings) = settingsStore.setDemo(demo)

    // ---- Voice ----

    /** The caller must already hold the RECORD_AUDIO permission. */
    fun startListening() {
        cancelWork()
        speech.stop()
        _micLevel.value = 0f
        _screen.value = Screen.Listening
        work = viewModelScope.launch {
            val pcm = try {
                recorder.record { _micLevel.value = it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Recording failed", e)
                showFailure(UiText.Res(R.string.error_microphone))
                return@launch
            }
            if (pcm.size < AudioRecorder.MIN_PCM_BYTES) {
                showFailure(UiText.Res(R.string.error_nothing_heard))
                return@launch
            }
            _screen.value = Screen.Processing(ProcessingKind.VOICE)
            val response = fetchReply(WavWriter.wrap(pcm)) ?: return@launch
            handleReply(response)
        }
    }

    /** "Done speaking": ends the recording and sends it. */
    fun stopListening() = recorder.requestStop()

    fun onMicPermissionDenied() = showFailure(UiText.Res(R.string.error_mic_permission))

    /** Returns null after showing a Failure screen. */
    private suspend fun fetchReply(wav: ByteArray): PayResponse? {
        val demo = settings.value.demo
        if (demo.enabled) {
            DemoBackend.reply(demo.voiceReply, contactRepository.getAll())?.let {
                delay(DEMO_REPLY_DELAY_MS)
                return it
            }
        }
        return try {
            backend.pay(wav, language.code)
        } catch (e: PayApiException) {
            Log.w(TAG, "/pay returned ${e.httpStatus}: ${e.message}")
            showFailure(
                UiText.Res(
                    when (e.httpStatus) {
                        502 -> R.string.error_speech_service
                        in 400..499 -> R.string.error_bad_recording
                        else -> R.string.error_server
                    },
                ),
            )
            null
        } catch (e: InterruptedIOException) {
            Log.w(TAG, "/pay timed out", e)
            showFailure(UiText.Res(R.string.error_timeout))
            null
        } catch (e: IOException) {
            Log.w(TAG, "/pay network error", e)
            showFailure(UiText.Res(R.string.error_network))
            null
        }
    }

    private suspend fun handleReply(response: PayResponse) {
        val reply = PayResponseMapper.map(response, contactRepository.getAll())
        if (reply is VoiceReply.UnknownContact) {
            // The backend's speech is the confirm question; replace it with the app's own message.
            speech.speakAppText(R.string.error_unknown_contact, reply.payeeName)
        } else {
            speech.speak(response.speech, language.locale, response.ttsAudio)
        }
        _screen.value = when (reply) {
            is VoiceReply.Confirm -> Screen.Confirm(reply.payment, demo = settings.value.demo.enabled)
            is VoiceReply.NeedInfo -> Screen.NeedInfo(textOr(reply.prompt, R.string.need_info_default))
            is VoiceReply.ContactNotFound ->
                Screen.Failure(textOr(reply.prompt, R.string.error_contact_not_found), offerContacts = true)
            is VoiceReply.UnknownContact ->
                Screen.Failure(UiText.Res(R.string.error_unknown_contact, listOf(reply.payeeName)), offerContacts = true)
            is VoiceReply.NotUnderstood -> Screen.Failure(textOr(reply.prompt, R.string.error_not_understood))
            VoiceReply.InvalidPayment -> Screen.Failure(UiText.Res(R.string.error_invalid_payment))
        }
    }

    // ---- Contacts ----

    fun openContacts() = goTo(Screen.Contacts)

    fun openAddContact() {
        _addContactError.value = null
        _screen.value = Screen.AddContact
    }

    fun saveContact(name: String, vpa: String) {
        val error = when {
            name.isBlank() -> R.string.add_contact_error_name
            !Vpa.isValid(vpa) -> R.string.add_contact_error_vpa
            else -> null
        }
        if (error != null) {
            _addContactError.value = error
            return
        }
        viewModelScope.launch {
            if (contactRepository.add(name, vpa)) {
                _addContactError.value = null
                if (_screen.value == Screen.AddContact) _screen.value = Screen.Contacts
            } else {
                _addContactError.value = R.string.add_contact_error_duplicate
            }
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch { contactRepository.delete(contact) }
    }

    fun selectContact(contact: Contact) {
        _screen.value = Screen.AmountEntry(contact)
    }

    fun submitAmount(rupees: Long) {
        val screen = _screen.value as? Screen.AmountEntry ?: return
        val paise = rupees * 100
        if (!Money.isValidAmount(paise)) return
        _screen.value = Screen.Confirm(
            PaymentDetails(payeeName = screen.contact.name, vpa = screen.contact.vpa, amountPaise = paise),
            demo = settings.value.demo.enabled,
        )
    }

    // ---- Payment ----

    fun readPaymentAloud() {
        val payment = (_screen.value as? Screen.Confirm)?.payment ?: return
        val amount = Money.format(payment.amountPaise).removePrefix("₹")
        speech.speak("Pay $amount rupees to ${payment.payeeName}?", language.locale)
    }

    fun confirmPayment() {
        val screen = _screen.value as? Screen.Confirm ?: return
        speech.stop()

        if (screen.demo) {
            // Demo Mode: no UPI app is opened and no money moves.
            val outcomeSetting = settings.value.demo.paymentOutcome
            _screen.value = Screen.Processing(ProcessingKind.DEMO_PAYMENT)
            work = viewModelScope.launch {
                delay(DEMO_PAYMENT_DELAY_MS)
                _screen.value = Screen.Result(screen.payment, DemoPaymentSimulator.outcome(outcomeSetting), simulated = true)
            }
            return
        }

        // Real payment: hand off to the user's UPI app, which asks for the PIN.
        if (Vpa.isSample(screen.payment.vpa)) {
            showFailure(UiText.Res(R.string.error_sample_contact), offerContacts = true)
            return
        }
        _screen.value = Screen.AwaitingUpi(screen.payment)
        _effects.trySend(Effect.LaunchUpi(UpiUri.build(screen.payment)))
    }

    /** Called with the UPI app's response string, or null if it returned none. */
    fun onUpiResult(response: String?) {
        val screen = _screen.value as? Screen.AwaitingUpi ?: return
        _screen.value = Screen.Result(screen.payment, UpiResultParser.parse(response), simulated = false)
    }

    fun onUpiAppMissing() {
        if (_screen.value is Screen.AwaitingUpi) showFailure(UiText.Res(R.string.error_no_upi_app))
    }

    /** After a failed payment: back to the confirmation screen so the user confirms again. */
    fun retryPayment() {
        val screen = _screen.value as? Screen.Result ?: return
        _screen.value = Screen.Confirm(screen.payment, demo = screen.simulated)
    }

    // ---- Navigation ----

    fun cancel() = goTo(Screen.Idle)

    /** Whether the system Back button should be handled by [back] on this screen. */
    fun handlesBack(screen: Screen): Boolean =
        screen != Screen.Idle && !(screen is Screen.LanguageSelect && screen.firstRun)

    fun back() {
        when (val screen = _screen.value) {
            is Screen.AwaitingUpi -> Unit // wait for the UPI app's result; the screen has its own button
            Screen.AddContact, is Screen.AmountEntry -> goTo(Screen.Contacts)
            is Screen.LanguageSelect -> if (!screen.firstRun) goTo(Screen.Settings)
            Screen.Idle -> Unit
            else -> cancel()
        }
    }

    private fun goTo(screen: Screen) {
        cancelWork()
        speech.stop()
        _screen.value = screen
    }

    private fun showFailure(message: UiText, offerContacts: Boolean = false) {
        _screen.value = Screen.Failure(message, offerContacts)
    }

    private fun cancelWork() {
        work?.cancel()
        work = null
    }

    private fun textOr(text: String, fallback: Int): UiText =
        if (text.isBlank()) UiText.Res(fallback) else UiText.Raw(text)

    override fun onCleared() {
        speech.shutdown()
    }

    companion object {
        private const val TAG = "PayViewModel"
        private const val DEMO_REPLY_DELAY_MS = 1_000L
        private const val DEMO_PAYMENT_DELAY_MS = 1_500L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as VoicePayApplication
                PayViewModel(
                    settingsStore = app.container.settings,
                    contactRepository = app.container.contacts,
                    backend = app.container.payBackend,
                    recorder = AudioRecorder(),
                    speech = SpeechPlayer(app),
                )
            }
        }
    }
}
