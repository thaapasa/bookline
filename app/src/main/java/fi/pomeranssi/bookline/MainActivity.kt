package fi.pomeranssi.bookline

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import fi.pomeranssi.bookline.ui.navigation.BooklineApp
import fi.pomeranssi.bookline.ui.theme.BooklineTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleSignIn(intent)
        setContent {
            BooklineTheme {
                BooklineApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleSignIn(intent)
    }

    /** The browser opens the app with an address at the end of a sign-in. */
    private fun handleSignIn(intent: Intent) {
        intent.dataString?.let(booklineApp.syncCoordinator::finishSignIn)
    }
}
