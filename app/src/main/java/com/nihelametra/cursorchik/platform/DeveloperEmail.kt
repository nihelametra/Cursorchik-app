package com.nihelametra.cursorchik.platform

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.net.toUri
import com.nihelametra.cursorchik.R

internal fun Activity.openDeveloperEmailDraft(subject: String, body: String?) {
    val text = body?.replace("\r\n", "\n")
    val mailto = buildString {
        append("mailto:nihelametra@gmail.com?subject=")
        append(Uri.encode(subject))
        if (text != null) {
            val encodedBody = Uri.encode(text.replace("\n", "\r\n"))
            append("&body=$encodedBody")
        }
    }
    val intent = Intent(Intent.ACTION_SENDTO, mailto.toUri()).apply {
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (text != null) {
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            this,
            R.string.looks_like_you_haven_t_email_client_on_your_device,
            Toast.LENGTH_SHORT,
        ).show()
    }
}
