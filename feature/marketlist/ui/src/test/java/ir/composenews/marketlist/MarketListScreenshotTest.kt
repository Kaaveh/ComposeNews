@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package ir.composenews.marketlist

import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import ir.composenews.base.LoadableData
import ir.composenews.designsystem.theme.ComposeNewsTheme
import ir.composenews.testing.fixture.buildMarketModel
import kotlinx.collections.immutable.persistentListOf
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MarketListScreenshotTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun givenLoadedMarkets_whenRendered_thenMatchesScreenshot() {
        val bitcoin = buildMarketModel()
        val ethereum = buildMarketModel("eth", "Ethereum", "ETH")
        composeTestRule.setContent {
            ComposeNewsTheme {
                Surface {
                    MarketListScreen(
                        state =
                            MarketListContract.State(
                                marketList = LoadableData.Loaded(persistentListOf(bitcoin, ethereum)),
                                topMover = bitcoin,
                            ),
                        onNavigateToDetailScreen = {},
                        onFavoriteClick = {},
                        onRefresh = {},
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(
            filePath = "src/test/screenshots/MarketListScreen_loaded.png",
        )
    }
}
