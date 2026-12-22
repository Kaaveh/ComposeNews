package ir.composenews.appwatch.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.tooling.preview.devices.WearDevices
import ir.composenews.appwatch.navigation.ComposeNewsWearNavHost
import ir.composenews.appwatch.ui.ComposeNewsWearTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WearApp()
        }
    }

    @Composable
    @Suppress("ktlint:standard:function-naming")
    fun WearApp() {
        val navController = rememberSwipeDismissableNavController()
        ComposeNewsWearTheme {
            // One AppScaffold keeps TimeText in place while screens swipe away; each screen has its own ScreenScaffold.
            AppScaffold {
                ComposeNewsWearNavHost(
                    navController = navController,
                    modifier = Modifier,
                )
            }
        }
    }

    @Preview(device = WearDevices.LARGE_ROUND, showSystemUi = true)
    @Composable
    @Suppress("ktlint:standard:function-naming")
    fun DefaultPreview() {
        WearApp()
    }
}
