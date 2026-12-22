@file:Suppress(
    "ktlint:standard:multiline-expression-wrapping",
    "ktlint:standard:function-signature",
    "ktlint:standard:trailing-comma-on-call-site"
)

package ir.composenews.uimarket.mapper

import ir.composenews.domain.model.Market
import ir.composenews.domain.model.MarketChart
import ir.composenews.domain.model.MarketDetail
import ir.composenews.uimarket.model.MarketChartModel
import ir.composenews.uimarket.model.MarketDetailModel
import ir.composenews.uimarket.model.MarketModel

fun MarketModel.toMarket() = Market(
    id = id,
    name = name,
    symbol = symbol,
    currentPrice = currentPrice,
    priceChangePercentage24h = priceChangePercentage24h,
    imageUrl = imageUrl,
    isFavorite = isFavorite,
    marketCapRank = marketCapRank,
    totalVolume = totalVolume,
    sparkline7d = sparkline7d,
)

fun MarketChart.toMarketChartModel() = MarketChartModel(
    prices = prices,
)

fun MarketDetail.toMarketDetailModel() = MarketDetailModel(
    id = id,
    marketCapRank = marketCapRank,
    marketData = marketData?.let {
        MarketDetailModel.MarketData(
            high24hUSD = it.high24hUSD,
            low24hUSD = it.low24hUSD,
            marketCapUSD = it.marketCapUSD,
            marketCapRank = it.marketCapRank,
        )
    },
    name = name,
)

fun Market.toMarketModel() = MarketModel(
    id = id,
    name = name,
    symbol = symbol,
    currentPrice = currentPrice,
    priceChangePercentage24h = priceChangePercentage24h,
    imageUrl = imageUrl,
    isFavorite = isFavorite,
    marketCapRank = marketCapRank,
    totalVolume = totalVolume,
    sparkline7d = sparkline7d,
)
