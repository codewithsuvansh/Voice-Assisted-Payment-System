package com.example.voicepay

import android.content.ActivityNotFoundException
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.voicepay.payment.UpiPayment
import com.example.voicepay.ui.Effect
import com.example.voicepay.ui.PayViewModel
import com.example.voicepay.ui.VoicePayRoot
import com.example.voicepay.ui.theme.VoicePayTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: PayViewModel by viewModels { PayViewModel.Factory }

    // Real payments only. The UPI app's result arrives here, whatever resultCode it uses;
    // only an explicit Status=SUCCESS in its response is treated as success.
    private val upiLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        viewModel.onUpiResult(UpiPayment.responseFrom(result.data))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is Effect.LaunchUpi -> try {
                            upiLauncher.launch(UpiPayment.intent(effect.upiUri))
                        } catch (e: ActivityNotFoundException) {
                            viewModel.onUpiAppMissing()
                        }
                    }
                }
            }
        }

        setContent {
            VoicePayTheme {
                VoicePayRoot(viewModel)
            }
        }
    }
}
