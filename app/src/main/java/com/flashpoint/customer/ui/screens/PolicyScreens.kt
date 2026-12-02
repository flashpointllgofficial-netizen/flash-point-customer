package com.flashpoint.customer.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Route ids used in navigation: "policy/{id}". */
object Policies {
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val RETURN = "return"
    const val REFUND = "refund"
    const val ABOUT = "about"

    fun title(id: String) = when (id) {
        PRIVACY -> "Privacy Policy"
        TERMS -> "Terms and Conditions"
        RETURN -> "Return and Exchange Policy"
        REFUND -> "Refund Policy"
        ABOUT -> "About Us"
        else -> "Policy"
    }

    fun body(id: String) = when (id) {
        PRIVACY -> PRIVACY_TEXT
        TERMS -> TERMS_TEXT
        RETURN -> RETURN_TEXT
        REFUND -> REFUND_TEXT
        ABOUT -> ABOUT_TEXT
        else -> ""
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolicyScreen(id: String, onBack: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(title = { Text(Policies.title(id)) },
            navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } })
    }) { pad ->
        SelectionContainer {
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Policies.body(id).lines().forEach { line ->
                    val t = line.trim()
                    when {
                        t.isEmpty() -> Spacer(Modifier.height(4.dp))
                        // Section headings: short lines ending with ":" (e.g. "Eligible Reasons:")
                        t.endsWith(":") && t.length < 60 ->
                            Text(t, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        // Document title and tagline
                        t.startsWith("# ") ->
                            Text(t.removePrefix("# "), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        t.startsWith("- ") ->
                            Row { Text("•  "); Text(t.removePrefix("- ")) }
                        else -> Text(t)
                    }
                }
            }
        }
    }
}

private val PRIVACY_TEXT = """
# PRIVACY POLICY

FLASHPOINT respects your privacy and protects your personal information.

Information We Collect:
- Email address and password.
- Name and phone number.
- Delivery address.
- Google account details when you use Google Sign-In.
- Location, only when you grant permission.
- Order, payment and delivery information.

How We Use Your Information:
- To create and manage your account.
- To process orders and deliveries.
- To help delivery partners find your location.
- To provide customer support.
- To manage returns, exchanges and refunds.
- To improve our services and prevent fraud.

Information Sharing:
Relevant information may be shared with sellers, delivery partners and service providers when necessary to complete orders and operate FLASHPOINT.

Location Privacy:
Your precise location is accessed only with your permission for relevant delivery services.

Data Security:
We take reasonable steps to protect your personal information against unauthorized access or misuse.

For privacy questions or requests:
Email: helpdeskflashpoint@gmail.com
Phone/WhatsApp: +91 9863380883
Address: Bahok Ward, Longleng, Nagaland, India.

FLASHPOINT – Smart and Instant Delivery.
""".trimIndent()

private val TERMS_TEXT = """
# TERMS AND CONDITIONS

By using FLASHPOINT, you agree to the following terms:

1. FLASHPOINT is currently available only in Longleng District, Nagaland, India.
2. Customers must provide correct account details, phone numbers and delivery addresses.
3. Product images may be illustrative or promotional. Actual products may have differences in appearance, colour or packaging, but must match their advertised material specifications.
4. Product prices and discounts may change. Always check the final price before purchasing.
5. Additional delivery charges may apply to certain products or orders and will be shown before checkout.
6. Customers must preserve the product QR code for identification and return verification.
7. Customers must not misuse the application, submit fraudulent orders or manipulate refund requests.
8. Delivery times may vary due to weather, road conditions and operational circumstances.
9. FLASHPOINT may restrict accounts involved in fraud or unlawful activities.
10. All users must follow applicable Indian laws and consumer protection rules.

For assistance:
Email: helpdeskflashpoint@gmail.com
Phone/WhatsApp: +91 9863380883

FLASHPOINT – Smart and Instant Delivery.
""".trimIndent()

private val RETURN_TEXT = """
# RETURN AND EXCHANGE POLICY

Return and Exchange Period: 72 Hours

Customers can request a return or exchange within 72 hours from the recorded delivery timestamp.

Eligible Reasons:
- Product received damaged or defective.
- Wrong product delivered.
- Product materially differs from its advertised description.
- Missing items or components.

Conditions:
1. Products damaged, altered or misused by customers after delivery may not qualify for an ordinary return or exchange.
2. Do not remove or damage the product QR code. It is required for product identification and verification.
3. Old or unrelated products cannot be exchanged for FLASHPOINT inventory.
4. Returned products may be collected and inspected by FLASHPOINT or the seller.
5. Exchanges depend on product availability.

After 72 hours, the ordinary return and exchange option may be disabled in the application.

This policy does not remove any consumer rights available under Indian law.

For assistance:
Email: helpdeskflashpoint@gmail.com
Phone/WhatsApp: +91 9863380883

FLASHPOINT – Smart and Instant Delivery.
""".trimIndent()

private val REFUND_TEXT = """
# REFUND POLICY

FLASHPOINT provides refunds for eligible orders.

Refund Eligibility:
- Damaged or defective products.
- Wrong products delivered.
- Approved returns.
- Cancelled or unfulfilled orders where a refund is due.
- Other situations requiring refunds under applicable law.

Refund Conditions:
1. Ordinary return-related refund requests must be submitted within 72 hours of the delivery timestamp.
2. Returned products must be successfully collected and delivered to FLASHPOINT inventory or the relevant seller for verification, where applicable.
3. Refunds will be initiated after the return is verified and approved.
4. Refunds will generally be made through the original payment method or another agreed lawful method.
5. Bank or payment-provider processing times may vary.

Refund Not Received?
Contact customer support as soon as possible with your Order ID and payment details.

Email: helpdeskflashpoint@gmail.com
Phone/WhatsApp: +91 9863380883

Statutory consumer refund rights remain unaffected by this policy.

FLASHPOINT – Smart and Instant Delivery.
""".trimIndent()

private val ABOUT_TEXT = """
# ABOUT US – FLASHPOINT

FLASHPOINT is a smart and instant delivery application built under the leadership of its CEO, Heong.

Our mission is to make shopping and product delivery easier, faster and more convenient by connecting customers, local sellers and delivery partners.

Our Services:
- Online product shopping.
- Local seller connections.
- Convenient delivery services.
- Order tracking.
- Customer support.

Our Service Area: Longleng District, Nagaland, India.

Our Location: Bahok Ward, Longleng, Nagaland, India.

Founder / CEO: Heong

Contact Us:
Customer Support: helpdeskflashpoint@gmail.com
CEO Email: heongbuisnesspvt@gmail.com
Phone/WhatsApp: +91 9863380883

FLASHPOINT – Smart and Instant Delivery.
""".trimIndent()
