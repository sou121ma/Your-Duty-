package com.soumajit.dutylite.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

enum class LiteSocialPlatform(
    val label: String,
    val url: String,
    val packages: List<String>
) {
    WHATSAPP("WhatsApp", LiteSupportActions.WHATSAPP_URL, listOf("com.whatsapp", "com.whatsapp.w4b")),
    FACEBOOK("Facebook", LiteSupportActions.FACEBOOK_URL, listOf("com.facebook.katana", "com.facebook.lite")),
    INSTAGRAM("Instagram", LiteSupportActions.INSTAGRAM_URL, listOf("com.instagram.android"))
}

object LiteSupportActions {
    const val DEVELOPER_NAME = "Soumajit Maity"
    const val DEVELOPER_MOBILE = "7585081578"
    const val WHATSAPP_URL = "https://wa.me/917585081578"
    const val FACEBOOK_URL = "https://www.facebook.com/sou121ma"
    const val INSTAGRAM_URL = "https://www.instagram.com/sou121ma"

    const val UPI_ID = "dvideo121@okhdfcbank"
    const val UPI_NUMBER = "7585081578"
    const val UPI_PAYEE_NAME = "Soumajit Maity"
    const val UPI_NOTE = "Support for Duty Lite"

    fun buildUpiUri(amountInr: Int): Uri {
        require(amountInr > 0)
        val name = Uri.encode(UPI_PAYEE_NAME)
        val note = Uri.encode(UPI_NOTE)
        return Uri.parse("upi://pay?pa=$UPI_ID&pn=$name&am=$amountInr&cu=INR&tn=$note")
    }

    fun buildUpiIntent(amountInr: Int): Intent =
        Intent(Intent.ACTION_VIEW, buildUpiUri(amountInr)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun buildSocialIntent(platform: LiteSocialPlatform, pkg: String? = null): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(platform.url)).apply {
            if (!pkg.isNullOrBlank()) setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openSocialLink(context: Context, platform: LiteSocialPlatform): Boolean {
        val pm = context.packageManager
        for (pkg in platform.packages) {
            val appIntent = buildSocialIntent(platform, pkg)
            if (pm.queryIntentActivities(appIntent, PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()) {
                try {
                    context.startActivity(appIntent)
                    return true
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
        return try {
            context.startActivity(buildSocialIntent(platform))
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Unable to open ${platform.label}.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun launchUpiPayment(context: Context, amountInr: Int): Boolean {
        val intent = buildUpiIntent(amountInr)
        val handlers = context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        if (handlers.isEmpty()) {
            Toast.makeText(context, "No UPI app found. Copy UPI ID ($UPI_ID).", Toast.LENGTH_LONG).show()
            return false
        }
        val chooser = Intent.createChooser(intent, "Pay ₹$amountInr via UPI").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Unable to open UPI app.", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun copyUpiId(context: Context): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("UPI ID", UPI_ID))
        Toast.makeText(context, "UPI ID copied: $UPI_ID", Toast.LENGTH_SHORT).show()
        return true
    }

    fun viewPdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        } catch (_: Exception) {
            Toast.makeText(context, "No PDF viewer app found.", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePdf(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.nameWithoutExtension)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share PDF.", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareBackupJson(context: Context, file: File) {
        if (!file.exists()) {
            Toast.makeText(context, "Backup file not found.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Duty Lite Backup (${file.name})")
                putExtra(Intent.EXTRA_TEXT, "Attached is my Duty Lite JSON backup file.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share Backup via").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to share backup file.", Toast.LENGTH_SHORT).show()
        }
    }
}
