package com.myanmarsongs.player

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.myanmarsongs.player.ui.MyanmarSongsApp
import com.myanmarsongs.player.ui.theme.MyanmarSongsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyanmarSongsTheme {
                MyanmarSongsApp()
            }
        }
    }
}
