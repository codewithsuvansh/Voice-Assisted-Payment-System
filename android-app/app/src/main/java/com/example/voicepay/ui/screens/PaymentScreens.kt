package com.example.voicepay.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.voicepay.R
import com.example.voicepay.payment.Money
import com.example.voicepay.payment.PaymentDetails
import com.example.voicepay.payment.PaymentOutcome
import com.example.voicepay.payment.Vpa
import com.example.voicepay.ui.components.BigButton
import com.example.voicepay.ui.components.BigOutlinedButton
import com.example.voicepay.ui.components.BodyText
import com.example.voicepay.ui.components.DemoNotice
import com.example.voicepay.ui.components.ScreenColumn
import com.example.voicepay.ui.components.StatusIcon
import com.example.voicepay.ui.components.Title
import com.example.voicepay.ui.theme.LocalExtraColors

@Composable
fun ConfirmScreen(
    payment: PaymentDetails,
    demo: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onReadAloud: () -> Unit,
) {
    val extra = LocalExtraColors.current
    ScreenColumn {
        Title(stringResource(R.string.confirm_title))
        PaymentCard(payment)
        TextButton(onClick = onReadAloud, modifier = Modifier.heightIn(min = 56.dp)) {
            Icon(painterResource(R.drawable.ic_volume_up), contentDescription = null, modifier = Modifier.size(28.dp))
            Text(
                stringResource(R.string.confirm_read_aloud),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (demo) {
            DemoNotice(stringResource(R.string.confirm_demo_notice))
        } else if (Vpa.isSample(payment.vpa)) {
            BodyText(stringResource(R.string.confirm_sample_warning), color = MaterialTheme.colorScheme.error)
        } else {
            BodyText(stringResource(R.string.confirm_real_notice))
        }
        BigButton(
            text = stringResource(if (demo) R.string.confirm_button_demo else R.string.confirm_button),
            onClick = onConfirm,
            icon = R.drawable.ic_check_circle,
            containerColor = extra.success,
            contentColor = extra.onSuccess,
        )
        BigOutlinedButton(stringResource(R.string.cancel), onCancel)
    }
}

/** Real payments only: shown while the user's UPI app is open. */
@Composable
fun AwaitingUpiScreen(payment: PaymentDetails, onClosedWithoutResult: () -> Unit) {
    ScreenColumn {
        CircularProgressIndicator(modifier = Modifier.size(96.dp), strokeWidth = 8.dp)
        Title(stringResource(R.string.awaiting_title))
        BodyText(
            stringResource(R.string.awaiting_hint, Money.format(payment.amountPaise), payment.payeeName),
            color = MaterialTheme.colorScheme.onSurface,
        )
        BigOutlinedButton(stringResource(R.string.awaiting_closed), onClosedWithoutResult)
    }
}

@Composable
fun ResultScreen(
    payment: PaymentDetails,
    outcome: PaymentOutcome,
    simulated: Boolean,
    onTryAgain: () -> Unit,
    onDone: () -> Unit,
) {
    val extra = LocalExtraColors.current
    val amount = Money.format(payment.amountPaise)
    ScreenColumn {
        if (simulated) DemoNotice(stringResource(R.string.result_simulated_notice))

        when (outcome) {
            is PaymentOutcome.Success -> {
                StatusIcon(R.drawable.ic_check_circle, extra.success)
                Title(
                    stringResource(if (simulated) R.string.result_success_title_demo else R.string.result_success_title),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                BodyText(
                    stringResource(
                        if (simulated) R.string.result_success_body_demo else R.string.result_success_body,
                        amount,
                        payment.payeeName,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                outcome.transactionId?.let {
                    BodyText(stringResource(R.string.result_transaction_id, it))
                }
                outcome.referenceId?.let {
                    BodyText(stringResource(R.string.result_reference_id, it))
                }
            }
            PaymentOutcome.Failed -> {
                StatusIcon(R.drawable.ic_error, MaterialTheme.colorScheme.error)
                Title(
                    stringResource(if (simulated) R.string.result_failed_title_demo else R.string.result_failed_title),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                BodyText(stringResource(R.string.result_failed_body, amount, payment.payeeName), color = MaterialTheme.colorScheme.onSurface)
                BigButton(stringResource(R.string.try_again), onTryAgain)
            }
            PaymentOutcome.Unconfirmed -> {
                StatusIcon(R.drawable.ic_info, extra.warning)
                Title(
                    stringResource(if (simulated) R.string.result_unconfirmed_title_demo else R.string.result_unconfirmed_title),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                BodyText(
                    stringResource(R.string.result_unconfirmed_body, amount, payment.payeeName),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        BigOutlinedButton(stringResource(R.string.done), onDone)
    }
}

@Composable
private fun PaymentCard(payment: PaymentDetails) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(24.dp).semantics(mergeDescendants = true) {},
        ) {
            Text(stringResource(R.string.confirm_pay), style = MaterialTheme.typography.titleLarge)
            Text(
                Money.format(payment.amountPaise),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
            Text(stringResource(R.string.confirm_to), style = MaterialTheme.typography.titleLarge)
            Text(payment.payeeName, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
            Text(
                stringResource(R.string.confirm_upi_id, payment.vpa),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
