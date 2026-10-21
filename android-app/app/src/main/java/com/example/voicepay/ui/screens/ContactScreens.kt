package com.example.voicepay.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.voicepay.R
import com.example.voicepay.data.Contact
import com.example.voicepay.payment.Money
import com.example.voicepay.payment.Vpa
import com.example.voicepay.ui.components.BigButton
import com.example.voicepay.ui.components.BigButtonHeight
import com.example.voicepay.ui.components.BigOutlinedButton
import com.example.voicepay.ui.components.BodyText
import com.example.voicepay.ui.components.Title
import com.example.voicepay.ui.components.TopBackRow

@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    onSelect: (Contact) -> Unit,
    onDelete: (Contact) -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
) {
    var pendingDelete by remember { mutableStateOf<Contact?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBackRow(stringResource(R.string.contacts), onBack)
        BodyText(
            stringResource(R.string.contacts_hint),
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (contacts.isEmpty()) {
                item { BodyText(stringResource(R.string.contacts_empty), Modifier.fillMaxWidth().padding(24.dp)) }
            }
            items(contacts, key = { it.id }) { contact ->
                ContactRow(contact, onSelect = { onSelect(contact) }, onDelete = { pendingDelete = contact })
            }
        }
        BigButton(
            stringResource(R.string.add_contact),
            onAdd,
            icon = R.drawable.ic_add,
            modifier = Modifier.padding(16.dp),
        )
    }

    pendingDelete?.let { contact ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_contact_title, contact.name)) },
            text = { Text(stringResource(R.string.delete_contact_body), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                TextButton(onClick = { onDelete(contact); pendingDelete = null }) {
                    Text(stringResource(R.string.delete), style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.keep), style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }
}

@Composable
private fun ContactRow(contact: Contact, onSelect: () -> Unit, onDelete: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .clip(RoundedCornerShape(16.dp))
            // Screen readers announce: "double-tap to Pay <name>".
            .clickable(onClickLabel = stringResource(R.string.contacts_pay_label, contact.name), onClick = onSelect),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp)) {
            Icon(painterResource(R.drawable.ic_person), contentDescription = null, modifier = Modifier.size(40.dp))
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(contact.name, style = MaterialTheme.typography.titleLarge)
                Text(contact.vpa, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (Vpa.isSample(contact.vpa)) {
                    Text(
                        stringResource(R.string.contacts_sample),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(64.dp)) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = stringResource(R.string.delete_contact_description, contact.name),
                    modifier = Modifier.size(30.dp),
                )
            }
        }
    }
}

@Composable
fun AddContactScreen(errorRes: Int?, onSave: (name: String, vpa: String) -> Unit, onCancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var vpa by rememberSaveable { mutableStateOf("") }

    Column(Modifier.fillMaxSize()) {
        TopBackRow(stringResource(R.string.add_contact), onCancel)
        Column(
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(50) },
                label = { Text(stringResource(R.string.add_contact_name)) },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = vpa,
                onValueChange = { vpa = it.trim().take(100) },
                label = { Text(stringResource(R.string.add_contact_vpa)) },
                supportingText = { Text(stringResource(R.string.add_contact_vpa_hint), style = MaterialTheme.typography.bodySmall) },
                textStyle = MaterialTheme.typography.bodyLarge,
                singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            if (errorRes != null) {
                Text(
                    stringResource(errorRes),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                )
            }
            BigButton(stringResource(R.string.save), { onSave(name, vpa) })
            BigOutlinedButton(stringResource(R.string.cancel), onCancel)
        }
    }
}

@Composable
fun AmountEntryScreen(contact: Contact, onContinue: (rupees: Long) -> Unit, onBack: () -> Unit) {
    var digits by rememberSaveable { mutableStateOf("") }
    val rupees = digits.toLongOrNull() ?: 0L

    fun press(key: String) {
        val next = (digits + key).trimStart('0')
        if (next.isNotEmpty() && Money.isValidAmount(next.toLong() * 100)) digits = next
    }

    Column(Modifier.fillMaxSize()) {
        TopBackRow(stringResource(R.string.amount_title_short), onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
        ) {
            Title(stringResource(R.string.amount_title, contact.name))
            Text(
                Money.format(rupees * 100),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            BodyText(stringResource(R.string.amount_limit, Money.format(Money.MAX_PAISE)))
            Keypad(
                onDigit = ::press,
                onBackspace = { digits = digits.dropLast(1) },
                onClear = { digits = "" },
            )
            BigButton(stringResource(R.string.amount_continue), { onContinue(rupees) }, enabled = rupees > 0)
        }
    }
}

@Composable
private fun Keypad(onDigit: (String) -> Unit, onBackspace: () -> Unit, onClear: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { key -> KeypadKey(key, Modifier.weight(1f)) { onDigit(key) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KeypadKey(stringResource(R.string.amount_clear), Modifier.weight(1f), onClick = onClear)
            KeypadKey("0", Modifier.weight(1f)) { onDigit("0") }
            Surface(
                onClick = onBackspace,
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.weight(1f).heightIn(min = BigButtonHeight),
            ) {
                Icon(
                    painterResource(R.drawable.ic_backspace),
                    contentDescription = stringResource(R.string.amount_backspace),
                    modifier = Modifier.padding(20.dp).size(32.dp),
                )
            }
        }
    }
}

@Composable
private fun KeypadKey(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier.heightIn(min = BigButtonHeight),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 16.dp),
        )
    }
}
