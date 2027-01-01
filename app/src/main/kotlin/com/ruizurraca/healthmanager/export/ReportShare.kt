package com.ruizurraca.healthmanager.export

import android.content.ClipData
import android.content.Intent
import androidx.core.net.toUri
import com.ruizurraca.healthmanager.feature.insights.export.SharedReport

/** What the share sheet is asked to send. Only apps that take this type are offered. */
fun reportShareIntent(report: SharedReport): Intent {
    val uri = report.uri.toUri()
    return Intent(Intent.ACTION_SEND).apply {
        type = report.format.mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        // The clip is what carries the read grant through the chooser.
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
