package com.homeapp.features.payments

import com.homeapp.core.theme.ServicesBrand

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.homeapp.core.icons.*
import com.homeapp.core.theme.HiveBrand
import com.homeapp.features.property.StorefrontHeader
import homeapp.shared.generated.resources.*
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

private val PayBlue = ServicesBrand.Primary
private val PayNavy = ServicesBrand.Primary
private val PayInk = ServicesBrand.Primary
private val PayPale = ServicesBrand.Soft
private val PayTeal = ServicesBrand.Primary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentsStorefrontScreen(
    modifier: Modifier = Modifier,
    onAddMoney: () -> Unit = {},
    onWithdraw: () -> Unit = {},
    onPayProvider: () -> Unit = {},
    onRentPayment: () -> Unit = {},
    onSendMoney: () -> Unit = {},
    onViewAll: () -> Unit = {},
    onHome: () -> Unit = {},
    onProperty: () -> Unit = {},
    onServices: () -> Unit = {},
    onChat: () -> Unit = {},
    onProfile: () -> Unit = {},
    onSaved: () -> Unit = {},
    viewModel: PaymentsViewModel = viewModel(key=com.homeapp.features.payments.security.paymentViewModelKey("Payments")) { PaymentsViewModel() },
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var rewardsTab by rememberSaveable { mutableStateOf("Gift Cards") }
    fun openRewards(tab: String) {
        rewardsTab = tab
        scope.launch { listState.animateScrollToItem(5) }
    }
    var information by rememberSaveable { mutableStateOf<String?>(null) }
    val expense: (String) -> Unit = { information = it }
    if (information != null) {
        val unsupported = information in listOf("Bank Account Payments", "Instacash")
        AlertDialog(onDismissRequest = { information = null }, title = { Text(information!!) },
            text = { Text(if (unsupported) "${information!!} is not connected in this test build. Contact our team for more information." else "You can explore a transfer using the test wallet. Bill-provider payments are not connected yet, and no real money is moved.") },
            confirmButton = { TextButton(onClick = { information = null; if (unsupported) onChat() else onSendMoney() }) { Text(if (unsupported) "Contact team" else "Open test wallet transfer") } },
            dismissButton = { TextButton(onClick = { information = null }) { Text("Close") } })
    }
    Column(modifier.fillMaxSize().background(ServicesBrand.Page)) {
        StorefrontHeader(onChat, onProfile, onSaved)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = { openRewards("Gift Cards") }) { Text("Gift Cards") }
            TextButton(onClick = { openRewards("My Rewards") }) { Text("My Rewards") }
            TextButton(onClick = onViewAll) { Text("Payment history") }
        }
        com.homeapp.features.payments.security.PaymentSecurityButton()
        LazyColumn(Modifier.weight(1f).imePadding(), state = listState, contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 7.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentTopTab("Property", IconHome, false, Modifier.weight(1f), onProperty)
                    PaymentTopTab("Home Services", IconWrench, false, Modifier.weight(1f), onServices)
                    PaymentTopTab("Payments", IconCreditCard, true, Modifier.weight(1f)) {}
                }
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(ServicesBrand.Gradient)).padding(16.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                    Column {
                        Text("Payments for your home", color = Color.White, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
                        Text("START NEW PAYMENT FOR Tuition Fee", Modifier.padding(top = 10.dp), color = HiveBrand.Cream, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentTransferTile("to Contact", Res.drawable.payment_contact, Modifier.weight(1f), onSendMoney)
                        PaymentTransferTile("Pay Provider", Res.drawable.store_handyman, Modifier.weight(1f), onPayProvider)
                        PaymentTransferTile("to Bank Account", Res.drawable.payment_bank, Modifier.weight(1f)) { expense("Bank Account Payments") }
                    }
                }
            }
            item {
                PaymentHeading("Your Wallet", "Add Money", onAddMoney)
                Surface(Modifier.fillMaxWidth().padding(horizontal = 24.dp), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Color(0xFFE0E3F0)), color = com.homeapp.core.theme.UiPalette.Surface) {
                    Column(Modifier.padding(18.dp)) {
                        Text(if (viewModel.previewTransfers) "Available test balance" else "Hive Cash balance", fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray)
                        Text(state.account?.formatBalance() ?: "UGX 0", Modifier.padding(top = 6.dp), color = PayNavy, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                        Text(if (viewModel.previewTransfers) "Sample wallet activity is stored on this device. No real money is moved." else "Live money transfers and reward redemption are not connected yet.", Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray)
                        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val padding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            Button(onClick = onSendMoney, contentPadding = padding,
                                colors = ButtonDefaults.buttonColors(containerColor = PayBlue)) {
                                Text("Send", fontSize = 12.sp, lineHeight = 17.sp)
                            }
                            OutlinedButton(onClick = onAddMoney, contentPadding = padding) {
                                Text("Add Money", fontSize = 12.sp, lineHeight = 17.sp)
                            }
                            OutlinedButton(onClick = onWithdraw, contentPadding = padding) {
                                Text("Withdraw", fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
                PaymentHeading("Recent Payments", "View All", onViewAll)
                if (state.transactions.isEmpty()) Text("No payments yet", Modifier.padding(horizontal = 24.dp), fontSize = 12.sp, lineHeight = 16.sp, color = Color.Gray)
                else Column(Modifier.padding(horizontal = 24.dp)) { state.transactions.take(3).forEach { transaction -> Row(Modifier.fillMaxWidth().clickable(onClick = onViewAll).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (transaction.isCredit) IconDownload else IconSend, null, Modifier.size(18.dp), tint = PayBlue); Column(Modifier.weight(1f).padding(horizontal = 10.dp)) { Text(transaction.title, fontSize = 12.sp, lineHeight = 17.sp); Text(transaction.meta, fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray) }; Text(transaction.formatAmount(), fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = if (transaction.isCredit) PayTeal else PayInk) } } }
            }
            item {
                PaymentHeading("Pay your expenses")
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaymentExpenseTile("Tuition Fee", "Explore payment", Res.drawable.payment_tuition, Modifier.weight(1f).height(147.dp), true) { expense("Tuition Fee") }
                    Column(Modifier.weight(1.5f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentExpenseTile("Rent Payment", "For you or another", Res.drawable.payment_house, Modifier.fillMaxWidth().height(68.dp), onClick = onRentPayment)
                        PaymentExpenseTile("Utility Bills", "View bill options", Res.drawable.payment_bill, Modifier.fillMaxWidth().height(68.dp)) { expense("Utility Bills") }
                    }
                }
                Surface(onClick = { expense("Tuition Fee") }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp).height(144.dp), shape = RoundedCornerShape(24.dp)) {
                    Box(Modifier.background(Brush.horizontalGradient(listOf(ServicesBrand.Soft, HiveBrand.Cream)))) {
                        Image(painterResource(Res.drawable.store_payment), null, Modifier.align(Alignment.BottomEnd).width(118.dp).height(118.dp), contentScale = ContentScale.Fit)
                        Column(Modifier.padding(14.dp).fillMaxWidth(.68f)) {
                            Text("EDUCATION PAYMENTS", color = PayNavy, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold)
                            Text("Plan your next\ntuition fee payment", Modifier.padding(top = 7.dp), color = PayInk, fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                            Button(onClick = { expense("Tuition Fee") }, shape = RoundedCornerShape(5.dp), colors = ButtonDefaults.buttonColors(containerColor = PayBlue), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp), modifier = Modifier.padding(top = 6.dp)) { Text("Get Started  →", fontSize = 12.sp, lineHeight = 17.sp) }
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().background(PayPale).padding(vertical = 24.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(Modifier.width(98.dp).padding(start = 18.dp, top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(IconCreditCard, null, Modifier.size(26.dp), tint = PayBlue)
                        Text("Why pay\nwith Hive?", Modifier.padding(top = 12.dp), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                    PaymentBenefit("Payments in one place", "Keep your wallet and payment activity together", IconBolt, onViewAll)
                    PaymentBenefit("Track your transactions", "Review your payment history any time", IconWallet, onViewAll)
                    Spacer(Modifier.width(8.dp))
                }
            }
            item {
                PaymentHeading("Pay utility bills", "View All") { expense("Utility Bills") }
                Column(Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(26.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentUtility("Fastag", IconCar, Modifier.weight(1f), expense)
                        PaymentUtility("Water\nBill", IconDroplet, Modifier.weight(1f), expense)
                        PaymentUtility("Mobile Prepaid", IconMobilePayment, Modifier.weight(1f), expense)
                        PaymentUtility("Credit Card", IconCreditCard, Modifier.weight(1f), expense)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PaymentUtility("Electricity\nBill", IconBolt, Modifier.weight(1f), expense)
                        PaymentUtility("Broadband\nPostpaid", IconBroadband, Modifier.weight(1f), expense)
                        PaymentUtility("DTH", IconTelevision, Modifier.weight(1f), expense)
                        PaymentUtility("Education Fees", IconEducation, Modifier.weight(1f), expense)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
            item(key = "payment-rewards") {
                PaymentHeading("Gift Cards & Rewards")
                PaymentsRewardsSection(selectedTab = rewardsTab, onTabSelected = { rewardsTab = it },
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            }
            item {
                PaymentHeading("Customer Review")
                Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min=180.dp), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, ServicesBrand.Border), color = com.homeapp.core.theme.UiPalette.Surface) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.Center) {
                        Box(Modifier.align(Alignment.End).size(34.dp).background(ServicesBrand.Soft, CircleShape), contentAlignment = Alignment.Center) { Icon(IconChat, null, Modifier.size(17.dp), tint = PayBlue) }
                        Text("Be the first to share your experience", Modifier.padding(top = 8.dp), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
                        Text("No payment reviews have been collected yet.", Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray)
                        TextButton(onClick = onChat) { Text("Share feedback  ›", fontSize = 12.sp, lineHeight = 17.sp, color = PayBlue) }
                    }
                }
            }
            item {
                PaymentHeading("Frequently Asked Questions")
                listOf(
                    "How secure are payments on Hive?" to "This test build uses a local sample wallet. It does not process live card or bank payments. Never enter real card credentials in a test payment flow.",
                    "How to contact Hive?" to "Use the Messages button in the header to open your chats, or Share feedback above.",
                    "What are the benefits of using Hive Pay?" to "Explore wallet transfers and view payment history in one place. The current wallet is for testing only.",
                    "What are the fees or charges?" to "No real service fee is charged by the sample wallet. Fees for future connected payment services are not configured yet.",
                    "How do I make my tuition fee payment?" to "Open Tuition Fee to explore the test wallet transfer. Payments to a school or bill provider are not connected yet.",
                    "How do I earn cashback or rewards?" to "Cashback and reward programmes are not available in this test build.",
                    "How do I withdraw money?" to "Choose Withdraw next to Add Money. Only the line used for a confirmed deposit can receive the remaining funds from that deposit. Live withdrawals are not available yet.",
                    "How do I see my payment history?" to "Select Payment history at the top of Payments to view your wallet transactions."
                ).forEach { (question, answer) -> PaymentFaq(question, answer) }
            }
        }
    }
}

@Composable
private fun PaymentTopTab(title: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min=64.dp), shape = RoundedCornerShape(13.dp), color = if (selected) PayNavy else Color.White, border = if (selected) null else BorderStroke(1.dp, ServicesBrand.Border), shadowElevation = 1.dp) { Column(Modifier.padding(8.dp),horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Icon(icon, null, Modifier.size(20.dp), tint = if (selected) Color.White else ServicesBrand.Muted); Text(title, Modifier.padding(top = 4.dp), fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, textAlign=TextAlign.Center,color = if (selected) Color.White else ServicesBrand.Muted) } }
}

@Composable
private fun PaymentTransferTile(title: String, art: DrawableResource, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min=104.dp), shape = RoundedCornerShape(20.dp), color = com.homeapp.core.theme.UiPalette.Surface, shadowElevation = 2.dp) {
        Column(Modifier.padding(7.dp).background(Color.White, RoundedCornerShape(15.dp)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Image(painterResource(art), null, Modifier.size(32.dp), contentScale = ContentScale.Fit)
            Text(title, Modifier.padding(top = 6.dp), fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, color = PayInk)
        }
    }
}

@Composable
private fun PaymentHeading(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) { Text(title,Modifier.weight(1f),fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = PayInk); if (action != null) TextButton(onClick=onAction) { Text(action,color=PayBlue,fontSize=12.sp) } }
}

@Composable
private fun PaymentExpenseTile(title: String, subtitle: String, art: DrawableResource, modifier: Modifier, tall: Boolean = false, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), color = com.homeapp.core.theme.UiPalette.Surface, shadowElevation = 3.dp) {
        Box {
            Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(22.dp).background(Color(0xFFF5F5F8), CircleShape), contentAlignment = Alignment.Center) { Icon(IconChevronRight, null, Modifier.size(11.dp), tint = Color.Gray) }
            if (tall) Column(Modifier.padding(14.dp)) { Image(painterResource(art), null, Modifier.fillMaxWidth().height(70.dp), contentScale = ContentScale.Fit); Text(title, Modifier.padding(top = 12.dp), fontSize = 12.sp, lineHeight = 17.sp); Text(subtitle, fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray) }
            else Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 25.dp), verticalAlignment = Alignment.CenterVertically) { Image(painterResource(art), null, Modifier.size(40.dp), contentScale = ContentScale.Fit); Column(Modifier.padding(start = 8.dp)) { Text(title, fontSize = 12.sp, lineHeight = 17.sp); Text(subtitle, fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray) } }
        }
    }
}

@Composable
private fun PaymentBenefit(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.width(200.dp).heightIn(min=160.dp), shape = RoundedCornerShape(16.dp), color = com.homeapp.core.theme.UiPalette.Surface) {
        Column(Modifier.padding(12.dp)) { Box(Modifier.size(40.dp).background(Color(0xFFF8F8FA), CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = PayBlue) }; Text(title, Modifier.padding(top = 10.dp), fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium); Text(subtitle, Modifier.padding(top = 5.dp), fontSize = 12.sp, lineHeight = 17.sp, color = Color.Gray) }
    }
}

@Composable
private fun PaymentUtility(title: String, icon: ImageVector, modifier: Modifier, onClick: (String) -> Unit) {
    Column(modifier.clickable { onClick(title.replace('\n', ' ')) }, horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(46.dp).border(1.dp, Color(0xFFE2E2E6), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(22.dp), tint = PayBlue) }; Text(title, Modifier.padding(top = 8.dp), fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center, color = PayInk) }
}

@Composable
private fun PaymentFaq(question: String, answer: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(horizontal = 24.dp)) { Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) { Text(question, Modifier.weight(1f), fontSize = 12.sp, lineHeight = 17.sp, color = PayInk); Icon(if (expanded) IconMinus else IconPlus, if (expanded) "Collapse answer" else "Expand answer", Modifier.size(14.dp)) }; if (expanded) Text(answer, Modifier.padding(bottom = 16.dp), fontSize = 12.sp, lineHeight = 16.sp, color = Color.Gray); HorizontalDivider(color = Color(0xFFE5E5E8)) }
}
