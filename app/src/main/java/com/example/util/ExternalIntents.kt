package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.model.PricingEngine
import java.net.URLEncoder
import java.text.NumberFormat
import java.util.Locale

object ExternalIntents {
    private val inrFormatter: NumberFormat by lazy {
        NumberFormat.getCurrencyInstance(
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        ).apply {
            maximumFractionDigits = 0
        }
    }

    fun formatInr(amount: Long): String = inrFormatter.format(amount)

    fun openWhatsApp(context: Context, message: String = "Namaste Deep Computer Embroidery, I need assistance.") {
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        val uri = Uri.parse("https://wa.me/${PricingEngine.OWNER_WHATSAPP_NUMBER}?text=$encoded")
        launchViewIntent(context, uri, "WhatsApp could not be opened on this device.")
    }

    fun openFacebook(context: Context) {
        val uri = Uri.parse(PricingEngine.OWNER_FACEBOOK_URL)
        launchViewIntent(context, uri, "Facebook link could not be opened.")
    }

    fun dialOwner(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+${PricingEngine.OWNER_WHATSAPP_NUMBER}"))
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Phone dialer unavailable", Toast.LENGTH_SHORT).show() }
    }

    fun emailAddress(context: Context, email: String, subject: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "Email app unavailable", Toast.LENGTH_SHORT).show() }
    }

    /**
     * Opens any installed UPI app (GPay, PhonePe, Paytm, BHIM) with real pre-filled payment parameters.
     */
    fun launchUpiPayment(
        context: Context,
        upiVpa: String,
        amountInr: Long,
        note: String,
        txnRef: String
    ): Boolean {
        val safeVpa = upiVpa.trim()
        if (safeVpa.isBlank() || !safeVpa.contains("@")) {
            return false
        }
        val uri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", safeVpa)
            .appendQueryParameter("pn", PricingEngine.BRAND_TITLE)
            .appendQueryParameter("tr", txnRef)
            .appendQueryParameter("tn", note.take(60))
            .appendQueryParameter("am", "$amountInr.00")
            .appendQueryParameter("cu", "INR")
            .build()
        val intent = Intent(Intent.ACTION_VIEW, uri)
        val chooser = Intent.createChooser(intent, "Pay with UPI")
        return runCatching {
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun openExternalUrl(context: Context, url: String) {
        launchViewIntent(context, Uri.parse(url), "Could not open payment page.")
    }

    private fun launchViewIntent(context: Context, uri: Uri, errorMsg: String) {
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, errorMsg, Toast.LENGTH_SHORT).show() }
    }
}
