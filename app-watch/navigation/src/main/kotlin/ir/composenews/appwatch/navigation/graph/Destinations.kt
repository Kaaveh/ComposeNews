@file:Suppress(
    "ktlint:standard:class-signature",
    "ktlint:standard:blank-line-before-declaration",
    "ktlint:standard:trailing-comma-on-call-site"
)

package ir.composenews.appwatch.navigation.graph

import android.net.Uri
import ir.composenews.uimarket.model.MarketModel
import kotlinx.serialization.json.Json

sealed class Destinations(val route: String) {
    data object MarketListScreen : Destinations("market_list_screen")

    /** The selected market travels in the route, as JSON, so the detail screen needs no separate selection state. */
    data class MarketDetailScreen(val market: MarketModel? = null) :
        Destinations(
            if (market == null) {
                "$MARKET_DETAIL_ROUTE/{$MARKET_ARGUMENT}"
            } else {
                "$MARKET_DETAIL_ROUTE/${Uri.encode(Json.encodeToString(MarketModel.serializer(), market))}"
            },
        )

    companion object {
        const val MARKET_DETAIL_ROUTE = "market_detail_screen"
        const val MARKET_ARGUMENT = "market"

        fun decodeMarket(argument: String?): MarketModel? =
            argument?.let { Json.decodeFromString(MarketModel.serializer(), Uri.decode(it)) }
    }
}
