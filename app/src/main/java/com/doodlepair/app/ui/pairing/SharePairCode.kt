package com.doodlepair.app.ui.pairing

import android.content.Context
import android.content.Intent
import com.doodlepair.app.R

/** Opens the system share sheet with a ready-to-send pairing message. */
fun sharePairCode(context: Context, code: String) {
    val sendIntent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, context.getString(R.string.pairing_share_message, code))
    context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.pairing_share_code)))
}
