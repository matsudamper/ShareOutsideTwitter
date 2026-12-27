package net.matsudamper.shareoutside.bluebird

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import net.matsudamper.shareoutside.bluebird.compose.HelpScreenUiState
import net.matsudamper.shareoutside.bluebird.compose.MainNavigationScreen
import net.matsudamper.shareoutside.bluebird.compose.MainNavigationScreenUiState


public class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MainNavigationScreen(
                mainNavigationScreenUiState = remember {
                    MainNavigationScreenUiState(
                        event = object : MainNavigationScreenUiState.Event {
                        },
                    )
                },
                helpScreenUiStateProvider = {
                    remember {
                        HelpScreenUiState(
                            event = object : HelpScreenUiState.Event {
                                override fun onClickBack() {
                                    onBackPressedDispatcher.onBackPressed()
                                }
                            },
                        )
                    }
                },
            )
        }
    }
}
