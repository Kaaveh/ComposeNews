package ir.composenews.appwatch.navigation.graph

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.wear.compose.navigation.composable
import ir.composenews.appwatch.ui.details.MarketDetailWearRoute

fun NavGraphBuilder.wearMarketDetail() {
    composable(
        route = Destinations.MarketDetailScreen().route,
        arguments =
            listOf(
                navArgument(Destinations.MARKET_ARGUMENT) { type = NavType.StringType },
            ),
    ) { entry ->
        Destinations.decodeMarket(entry.arguments?.getString(Destinations.MARKET_ARGUMENT))?.let { market ->
            MarketDetailWearRoute(market = market)
        }
    }
}
