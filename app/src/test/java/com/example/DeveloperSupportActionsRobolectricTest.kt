package com.example

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import com.example.util.DeveloperSupportActions
import com.example.util.SocialPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeveloperSupportActionsRobolectricTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun buildsExactUpiPaymentUriFor5And10Rupees() {
        val uri5 = DeveloperSupportActions.buildUpiPaymentUri(5)
        assertEquals(
            "upi://pay?pa=dvideo121@okhdfcbank&pn=Soumajit%20Maity&am=5&cu=INR&tn=Support%20for%20Your%20Duty%20List",
            uri5.toString()
        )
        assertEquals("upi", uri5.scheme)
        assertEquals("pay", uri5.host)
        assertEquals("dvideo121@okhdfcbank", uri5.getQueryParameter("pa"))
        assertEquals("Soumajit Maity", uri5.getQueryParameter("pn"))
        assertEquals("5", uri5.getQueryParameter("am"))
        assertEquals("INR", uri5.getQueryParameter("cu"))
        assertEquals("Support for Your Duty List", uri5.getQueryParameter("tn"))

        val uri10 = DeveloperSupportActions.buildUpiPaymentUri(10)
        assertEquals(
            "upi://pay?pa=dvideo121@okhdfcbank&pn=Soumajit%20Maity&am=10&cu=INR&tn=Support%20for%20Your%20Duty%20List",
            uri10.toString()
        )
        assertEquals("10", uri10.getQueryParameter("am"))
    }

    @Test
    fun buildsExactSocialMediaIntents() {
        val waIntent = DeveloperSupportActions.buildSocialIntent(SocialPlatform.WHATSAPP)
        assertEquals(Intent.ACTION_VIEW, waIntent.action)
        assertEquals("https://wa.me/917585081578", waIntent.dataString)

        val fbIntent = DeveloperSupportActions.buildSocialIntent(SocialPlatform.FACEBOOK)
        assertEquals(Intent.ACTION_VIEW, fbIntent.action)
        assertEquals("https://www.facebook.com/sou121ma", fbIntent.dataString)

        val igIntent = DeveloperSupportActions.buildSocialIntent(SocialPlatform.INSTAGRAM)
        assertEquals(Intent.ACTION_VIEW, igIntent.action)
        assertEquals("https://www.instagram.com/sou121ma", igIntent.dataString)
    }

    @Test
    fun opensNativeSocialAppWhenInstalledAndFallsBackToBrowserOtherwise() {
        val shadowPm = shadowOf(app.packageManager)

        // Register WhatsApp as installed handler for https://wa.me/...
        val waResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = "com.whatsapp"
                name = "com.whatsapp.Main"
            }
        }
        val waFilter = IntentFilter(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_DEFAULT)
            addDataScheme("https")
            addDataAuthority("wa.me", null)
        }
        shadowPm.addActivityIfNotPresent(android.content.ComponentName("com.whatsapp", "com.whatsapp.Main"))
        shadowPm.addIntentFilterForActivity(
            android.content.ComponentName("com.whatsapp", "com.whatsapp.Main"),
            waFilter
        )
        shadowPm.addResolveInfoForIntent(
            DeveloperSupportActions.buildSocialIntent(SocialPlatform.WHATSAPP, "com.whatsapp"),
            waResolve
        )

        // WhatsApp should launch with com.whatsapp package
        val openedWa = DeveloperSupportActions.openSocialLink(app, SocialPlatform.WHATSAPP)
        assertTrue(openedWa)
        val startedWa = shadowOf(app).nextStartedActivity
        assertNotNull(startedWa)
        assertEquals("com.whatsapp", startedWa.`package`)
        assertEquals("https://wa.me/917585081578", startedWa.dataString)

        // Instagram is NOT installed -> falls back cleanly to browser ACTION_VIEW without package restriction
        val openedIg = DeveloperSupportActions.openSocialLink(app, SocialPlatform.INSTAGRAM)
        assertTrue(openedIg)
        val startedIg = shadowOf(app).nextStartedActivity
        assertNotNull(startedIg)
        assertEquals(null, startedIg.`package`)
        assertEquals("https://www.instagram.com/sou121ma", startedIg.dataString)
    }

    @Test
    fun launchesUpiChooserWhenUpiAppIsInstalledAndHandlesMissingUpiAppGracefully() {
        // Without any UPI app installed, returns false gracefully without throwing
        val noAppResult = DeveloperSupportActions.launchUpiPayment(app, 5)
        assertFalse(noAppResult)

        // Register a mock UPI app (e.g., Google Pay)
        val shadowPm = shadowOf(app.packageManager)
        val upiComponent = android.content.ComponentName("com.google.android.apps.nbu.paisa.user", "UpiActivity")
        shadowPm.addActivityIfNotPresent(upiComponent)
        val upiResolve = ResolveInfo().apply {
            activityInfo = ActivityInfo().apply {
                packageName = upiComponent.packageName
                name = upiComponent.className
            }
        }
        shadowPm.addResolveInfoForIntent(DeveloperSupportActions.buildUpiPaymentIntent(10), upiResolve)

        // With UPI app installed, launches ACTION_CHOOSER containing the ₹10 UPI payment intent
        val launched = DeveloperSupportActions.launchUpiPayment(app, 10)
        assertTrue(launched)
        val chooserIntent = shadowOf(app).nextStartedActivity
        assertNotNull(chooserIntent)
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = chooserIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals(Intent.ACTION_VIEW, targetIntent?.action)
        assertEquals(
            "upi://pay?pa=dvideo121@okhdfcbank&pn=Soumajit%20Maity&am=10&cu=INR&tn=Support%20for%20Your%20Duty%20List",
            targetIntent?.dataString
        )
    }

    @Test
    fun copiesUpiIdToSystemClipboard() {
        val copied = DeveloperSupportActions.copyUpiIdToClipboard(app)
        assertTrue(copied)
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        assertNotNull(clip)
        assertEquals("dvideo121@okhdfcbank", clip?.getItemAt(0)?.text?.toString())
    }
}
