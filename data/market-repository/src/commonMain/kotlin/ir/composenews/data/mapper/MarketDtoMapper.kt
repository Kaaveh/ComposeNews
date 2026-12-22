@file:Suppress("ktlint")

package ir.composenews.data.mapper

import ir.composenews.data.local.database.MarketEntity
import ir.composenews.domain.model.Market
import ir.composenews.data.local.database.FALSE
import ir.composenews.data.remote.dto.MarketResponse

fun MarketResponse.toMarketEntity(): MarketEntity = MarketEntity(
    id = id,
    name = name,
    symbol = symbol,
    currentPrice = currentPrice ?: 0.0,
    priceChangePercentage24h = priceChangePercentage24h ?: 0.0,
    imageUrl = imageUrl,
    isFavorite = FALSE,
    marketCapRank = marketCapRank,
    totalVolume = totalVolume,
    sparkline7d = sparklineIn7d?.price?.filterNotNull()?.toSparklineColumn(),
)

fun MarketResponse.toMarket(): Market = Market(
    id = id,
    name = name,
    symbol = symbol,
    currentPrice = currentPrice ?: 0.0,
    priceChangePercentage24h = priceChangePercentage24h ?: 0.0,
    imageUrl = imageUrl,
    marketCapRank = marketCapRank,
    totalVolume = totalVolume,
    sparkline7d = sparklineIn7d?.price?.filterNotNull().orEmpty(),
)
