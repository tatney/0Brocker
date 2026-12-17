package com.homeapp.features.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.homeapp.core.icons.IconChevronRight
import com.homeapp.core.theme.AccountPalette
import com.homeapp.core.theme.HiveBrandTheme
import com.homeapp.core.time.currentInstant
import com.homeapp.data.model.formatUgx
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
fun RentPaymentScreen(onBack: () -> Unit) {
    var forAnother by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    HiveBrandTheme {
        Surface(Modifier.fillMaxSize(), color = AccountPalette.Page, contentColor = MaterialTheme.colorScheme.onSurface) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 680.dp).fillMaxWidth().imePadding()
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    PaymentPageHeading("Rent Payment", onBack)
                    PaymentPanel {
                        Text("Whose rent are you paying?", fontWeight = FontWeight.Bold)
                        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("My rent", "Pay for another").forEachIndexed { index, label ->
                                val selected = forAnother == (index == 1)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else AccountPalette.Row,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                                ) {
                                    Box(
                                        Modifier.selectable(selected, role = Role.RadioButton, onClick = {
                                            focus.clearFocus()
                                            forAnother = index == 1
                                        }).heightIn(min = 48.dp).padding(8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(label, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        Text(
                            if (forAnother) "Use the IDs the tenant shared with you. You are the payer."
                            else "Your signed-in account is the tenant and payer.",
                            color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    // A change of beneficiary must never reuse the other tenancy's payment details.
                    key(forAnother) { RentDetails(forAnother, onBack) }
                }
            }
        }
    }
}

@Composable
private fun RentDetails(forAnother: Boolean, onBack: () -> Unit) {
    var tenant by rememberSaveable { mutableStateOf("") }
    var landlord by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var month by rememberSaveable {
        val today = currentInstant().toLocalDateTime(TimeZone.of("Africa/Kampala")).date
        mutableIntStateOf(today.year * 12 + today.month.ordinal)
    }
    var reviewing by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val period = LocalDate(month / 12, month % 12 + 1, 1).let {
        it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() } + " " + it.year
    }
    val draft = RentDraft(forAnother, tenant, landlord, amount)

    PaymentPanel {
        Text("Rent details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (forAnother) RentField("Tenant ID", tenant, draft.tenantError) { tenant = it }
        RentField("Landlord ID", landlord, draft.landlordError) { landlord = it }
        Text("Rent month", style = MaterialTheme.typography.labelLarge, color = AccountPalette.Muted)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month-- }) {
                Icon(IconChevronRight, "Previous month", Modifier.rotate(180f))
            }
            Text(period, Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
            IconButton(onClick = { month++ }) { Icon(IconChevronRight, "Next month") }
        }
        RentField("Amount (UGX)", amount, draft.amountError, numeric = true) { amount = it }
    }
    Text(
        "You can review these details. Hive can’t verify tenancies or collect rent yet.",
        color = AccountPalette.Muted, style = MaterialTheme.typography.bodyMedium,
    )
    PaymentPrimary("Review rent", enabled = draft.canReview) {
        focus.clearFocus()
        reviewing = true
    }
    if (reviewing && draft.canReview && draft.amountMinor != null) {
        AlertDialog(
            onDismissRequest = { reviewing = false },
            title = { Text("Review rent") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(formatUgx(draft.amountMinor / 100.0), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(period)
                    Text("Payer · You")
                    Text(draft.tenantId?.let { "Tenant ID · " + it } ?: "Tenant · You")
                    Text("Landlord ID · " + draft.landlordId)
                    Text("These details are unverified. No money has been sent and no rent has been credited.",
                        color = AccountPalette.Muted)
                }
            },
            confirmButton = { TextButton(onClick = { reviewing = false }) { Text("Edit details") } },
            dismissButton = { TextButton(onClick = onBack) { Text("Close") } },
        )
    }
}

@Composable
private fun RentField(label: String, text: String, error: String?, numeric: Boolean = false, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = text, onValueChange = onChange, label = { Text(label) },
        singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
        isError = error != null, supportingText = if (error != null) ({ Text(error) }) else null,
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
            else KeyboardOptions(imeAction = ImeAction.Next),
    )
}
