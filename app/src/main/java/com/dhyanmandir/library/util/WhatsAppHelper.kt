package com.dhyanmandir.library.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.dhyanmandir.library.data.local.entity.LibraryProfile
import com.dhyanmandir.library.data.local.entity.Student
import java.net.URLEncoder

/**
 * Builds and launches WhatsApp intents for sending dues reminders.
 *
 * The library's own WhatsApp number (the phone stored on the profile) is used as the
 * **host number**: it identifies the account that sends the message, is attached to
 * every WhatsApp intent we fire, and is used as the fallback chat target when a
 * student has no phone number saved.
 *
 * Every intent is resolved *before* it is launched, so Android never shows the
 * "No apps can perform this action" system dialog for a dead end.
 */
object WhatsAppHelper {

    /** WhatsApp packages we can talk to (regular app and WhatsApp Business). */
    private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")

    /** Intent extra that carries the host (sending) number. */
    const val EXTRA_HOST = "host"

    /** Intent extra WhatsApp uses to pick the recipient chat. */
    private const val EXTRA_JID = "jid"

    /** Default country code used when a local number is saved without one. */
    const val DEFAULT_COUNTRY_CODE = "91"

    /**
     * Normalises a phone number to international digits (no `+`, no spaces, no dashes).
     *
     * A 10 digit local number gets [countryCode] prefixed; a number that already
     * carries a country code is kept as it is.
     */
    fun normaliseNumber(raw: String?, countryCode: String = DEFAULT_COUNTRY_CODE): String {
        var digits = raw?.filter { it.isDigit() }.orEmpty()
        if (digits.startsWith("00")) digits = digits.substring(2)
        // Drop a local "0" prefix, but never shrink the number below 10 digits.
        while (digits.length > 10 && digits.startsWith("0")) digits = digits.substring(1)
        val cc = countryCode.filter { it.isDigit() }
        if (digits.length == 10 && cc.isNotEmpty()) digits = cc + digits
        return digits
    }

    /** The host number = the library's own WhatsApp number, taken from the profile. */
    fun hostNumber(profile: LibraryProfile): String = normaliseNumber(profile.phone)

    /**
     * Opens WhatsApp pre-filled with a dues message for [student].
     *
     * [hostNumber] is the library's own WhatsApp number. It is attached to the intent
     * as the sending identity and is used as the fallback target when the student has
     * no phone number saved.
     *
     * Returns false when nothing on the device can handle the request.
     */
    fun openDuesChat(
        context: Context,
        student: Student,
        message: String,
        hostNumber: String = ""
    ): Boolean {
        val host = normaliseNumber(hostNumber)
        val studentNumber = normaliseNumber(student.phone)
        val encoded = URLEncoder.encode(message, "UTF-8")

        val urls = buildList {
            if (studentNumber.isNotEmpty()) {
                // Direct chat with the student.
                add("https://api.whatsapp.com/send?phone=$studentNumber&text=$encoded")
                add("https://wa.me/$studentNumber?text=$encoded")
                add("whatsapp://send?phone=$studentNumber&text=$encoded")
            }
            // No number saved: let the owner pick the contact, message pre-filled.
            add("https://api.whatsapp.com/send?text=$encoded")
            add("whatsapp://send?text=$encoded")
            if (host.isNotEmpty()) {
                // Last resort: open the chat with the library's own (host) number.
                add("https://api.whatsapp.com/send?phone=$host&text=$encoded")
                add("whatsapp://send?phone=$host&text=$encoded")
            }
        }

        return launchFirstResolvable(context, urls, host)
    }

    /**
     * Sends a dues message with an attached image (e.g. a UPI QR) via WhatsApp.
     *
     * [imageUri] is a FileProvider content URI string. [hostNumber] is the library's
     * own WhatsApp number and is attached to the intent as the sending identity.
     * Returns false if nothing could be launched (the caller should fall back to
     * text-only).
     */
    fun sendDuesWithImage(
        context: Context,
        student: Student,
        imageUri: String,
        message: String,
        hostNumber: String = ""
    ): Boolean {
        val host = normaliseNumber(hostNumber)
        val studentNumber = normaliseNumber(student.phone)
        val uri = Uri.parse(imageUri)
        val pm = context.packageManager

        fun buildSend(pkg: String?): Intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (pkg != null) setPackage(pkg)
            if (studentNumber.isNotEmpty()) putExtra(EXTRA_JID, "$studentNumber@s.whatsapp.net")
            if (host.isNotEmpty()) putExtra(EXTRA_HOST, host)
        }

        // 1) Prefer an installed WhatsApp app so the image goes straight to it.
        for (pkg in WHATSAPP_PACKAGES) {
            val send = buildSend(pkg)
            if (!canResolve(pm, send)) continue
            val chooser = Intent.createChooser(send, "Send via WhatsApp")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (start(context, chooser)) return true
        }

        // 2) Any other app that can share an image (the message still goes along).
        val generic = buildSend(null)
        if (canResolve(pm, generic)) {
            val chooser = Intent.createChooser(generic, "Send dues reminder")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (start(context, chooser)) return true
        }

        // 3) Text-only fallback so the reminder is never lost.
        return openDuesChat(context, student, message, host)
    }

    /**
     * Launches the first intent that an app on the device can actually handle.
     *
     * Intents that cannot be resolved are skipped instead of being fired, which is
     * what used to trigger Android's "No apps can perform this action" dialog.
     */
    private fun launchFirstResolvable(context: Context, urls: List<String>, host: String): Boolean {
        val pm = context.packageManager
        for (url in urls) {
            val uri = Uri.parse(url)
            // Prefer an installed WhatsApp app (regular or Business) over a browser.
            for (pkg in WHATSAPP_PACKAGES) {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(pkg)
                    if (host.isNotEmpty()) putExtra(EXTRA_HOST, host)
                }
                if (canResolve(pm, intent) && start(context, intent)) return true
            }
            // Any other handler (browser, WhatsApp link handler, ...).
            val generic = Intent(Intent.ACTION_VIEW, uri).apply {
                if (host.isNotEmpty()) putExtra(EXTRA_HOST, host)
            }
            if (canResolve(pm, generic) && start(context, generic)) return true
        }
        return false
    }

    /** True when at least one installed app can handle [intent]. */
    private fun canResolve(pm: PackageManager, intent: Intent): Boolean = try {
        pm.queryIntentActivities(intent, 0).isNotEmpty()
    } catch (e: Exception) {
        false
    }

    /** Starts [intent], returning false instead of crashing when nothing can handle it. */
    private fun start(context: Context, intent: Intent): Boolean = try {
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    /**
     * Renders the owner-editable dues template, substituting {placeholders}.
     * Recognised: {name} {seat} {paidTo} {days} {daysLine} {amount} {library} {phone} {upi}.
     */
    fun renderTemplate(
        template: String,
        student: Student,
        profile: LibraryProfile,
        lastPaidTo: String?,
        daysOverdue: Long
    ): String {
        val paidTo = if (lastPaidTo.isNullOrBlank()) "nahin" else DateUtils.display(lastPaidTo)
        val daysLine = if (daysOverdue > 0) " $daysOverdue din ho gaye hain." else ""
        return template
            .replace("{name}", student.name)
            .replace("{seat}", student.seatNumber?.let { "Seat $it" } ?: "")
            .replace("{paidTo}", paidTo)
            .replace("{days}", if (daysOverdue > 0) "$daysOverdue" else "0")
            .replace("{daysLine}", daysLine)
            .replace("{amount}", "")
            .replace("{library}", profile.name)
            .replace("{phone}", profile.phone)
            .replace("{upi}", profile.upiId)
    }

    /** The default text used when no profile template is available. */
    fun defaultDuesMessage(studentName: String, lastPaidTo: String?, daysOverdue: Long): String {
        val paidLine = if (lastPaidTo.isNullOrBlank()) {
            "aapka seat fee ab tak deposit nahi hua hai."
        } else {
            "aapka seat fee ${DateUtils.display(lastPaidTo)} tak bhara hua hai."
        }
        val overdueLine = if (daysOverdue > 0) "$daysOverdue din ho gaye hain." else ""
        return buildString {
            append("Namaste $studentName ji,")
            append("\n\nDhyan Mandir Library, Mehda Shahpur (9572989190).")
            append("\n\n$paidLine $overdueLine")
            append("\nKripya apni seat fee jama karein. Dhanyavaad.")
        }
    }
}
