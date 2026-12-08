package com.doodlepair.app.ui.textnote

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.doodlepair.app.data.model.NormalizedPoint
import com.doodlepair.app.ui.theme.DoodlePairTheme

/**
 * A see-through screen for typing a text note. Overlay windows can't receive keyboard input,
 * so the floating pen opens this activity when the text tool is used.
 */
class TextNoteActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DoodlePairTheme {
                TextNoteRoute(onClose = ::finish)
            }
        }
    }

    companion object {
        const val EXTRA_X = "x"
        const val EXTRA_Y = "y"

        fun newIntent(context: Context, position: NormalizedPoint): Intent =
            Intent(context, TextNoteActivity::class.java)
                .putExtra(EXTRA_X, position.x)
                .putExtra(EXTRA_Y, position.y)
                // Started from the overlay service, which has no task of its own.
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
