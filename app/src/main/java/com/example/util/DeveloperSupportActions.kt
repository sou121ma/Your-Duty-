package com.example.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

enum class SocialPlatform(
    val displayName: String,
    val url: String,
    val preferredPackages: List<String>
) {
    WHATSAPP(
        displayName = "WhatsApp",
        url = DeveloperSupportActions.WHATSAPP_URL,
        preferredPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    ),
    FACEBOOK(
        displayName = "Facebook",
        url = DeveloperSupportActions.FACEBOOK_URL,
        preferredPackages = listOf("com.facebook.katana", "com.facebook.lite")
    ),
    INSTAGRAM(
        displayName = "Instagram",
        url = DeveloperSupportActions.INSTAGRAM_URL,
        preferredPackages = listOf("com.instagram.android")
    )
}

object DeveloperSupportActions {
    const val DEVELOPER_NAME = "Soumajit Maity"
    const val DEVELOPER_MOBILE = "7585081578"
    const val WHATSAPP_URL = "https://wa.me/917585081578"
    const val FACEBOOK_URL = "https://www.facebook.com/sou121ma"
    const val INSTAGRAM_URL = "https://www.instagram.com/sou121ma"

    const val UPI_ID = "dvideo121@okhdfcbank"
    const val UPI_NUMBER = "7585081578"
    const val UPI_PAYEE_NAME = "Soumajit Maity"
    const val UPI_CURRENCY = "INR"
    const val UPI_TRANSACTION_NOTE = "Support for Your Duty List"

    /**
     * Builds a standard NPCI UPI payment URI:
     * upi://pay?pa=dvideo121@okhdfcbank&pn=Soumajit%20Maity&am=5&cu=INR&tn=Support%20for%20Your%20Duty%20List
     */
    fun buildUpiPaymentUri(amountInr: Int): Uri {
        require(amountInr > 0) { "UPI amount must be positive." }
        val encodedName = Uri.encode(UPI_PAYEE_NAME)
        val encodedNote = Uri.encode(UPI_TRANSACTION_NOTE)
        val rawUri = "upi://pay?pa=$UPI_ID&pn=$encodedName&am=$amountInr&cu=$UPI_CURRENCY&tn=$encodedNote"
        return Uri.parse(rawUri)
    }

    fun buildUpiPaymentIntent(amountInr: Int): Intent {
        return Intent(Intent.ACTION_VIEW, buildUpiPaymentUri(amountInr)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun buildSocialIntent(platform: SocialPlatform, targetPackage: String? = null): Intent {
        return Intent(Intent.ACTION_VIEW, Uri.parse(platform.url)).apply {
            if (!targetPackage.isNullOrBlank()) {
                setPackage(targetPackage)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    /**
     * Opens the respective social media app if installed and able to handle the link;
     * otherwise opens the URL in the device's web browser.
     */
    fun openSocialLink(context: Context, platform: SocialPlatform): Boolean {
        val pm = context.packageManager

        // Prefer opening the installed native app first
        for (pkg in platform.preferredPackages) {
            val appIntent = buildSocialIntent(platform, targetPackage = pkg)
            val canHandle = pm.queryIntentActivities(appIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
            if (canHandle) {
                try {
                    context.startActivity(appIntent)
                    return true
                } catch (_: ActivityNotFoundException) {
                    // Fall through to next option
                }
            }
        }

        // Fallback to default browser / system App Links handler
        val webIntent = buildSocialIntent(platform)
        return try {
            context.startActivity(webIntent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "No app or browser found to open ${platform.displayName}.",
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    /**
     * Launches a UPI payment chooser letting the user select their preferred UPI app
     * (Google Pay, PhonePe, Paytm, BHIM, etc.). Never auto-confirms payment.
     */
    fun launchUpiPayment(context: Context, amountInr: Int): Boolean {
        val upiIntent = buildUpiPaymentIntent(amountInr)
        val pm = context.packageManager
        val handlers = pm.queryIntentActivities(upiIntent, PackageManager.MATCH_DEFAULT_ONLY)
        if (handlers.isEmpty()) {
            Toast.makeText(
                context,
                "No UPI app found. Copy UPI ID ($UPI_ID) to pay manually.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        val chooser = Intent.createChooser(upiIntent, "Pay ₹$amountInr via UPI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Unable to open UPI app. Please copy the UPI ID instead.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
    }

    fun copyUpiIdToClipboard(context: Context): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", UPI_ID))
        Toast.makeText(context, "UPI ID copied: $UPI_ID", Toast.LENGTH_SHORT).show()
        return true
    }
}
