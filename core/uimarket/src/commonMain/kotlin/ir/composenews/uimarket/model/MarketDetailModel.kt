package ir.composenews.uimarket.model

import kotlinx.serialization.Serializable

/** The market data shown on the detail screen, mapped from the domain `MarketDetail`. */
@Serializable
data class MarketDetailModel(
    val id: String,
    val marketCapRank: Int,
    val marketData: MarketData?,
    val name: String,
) {
    @Serializable
    data class MarketData(
        val high24hUSD: Double,
        val low24hUSD: Double,
        val marketCapUSD: Long?,
        val marketCapRank: Int,
    )
}
