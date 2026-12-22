package ir.composenews.uimarket.model

import kotlinx.collections.immutable.PersistentList

/** The chart shown on the detail screen, mapped from the domain `MarketChart`. */
data class MarketChartModel(
    val prices: PersistentList<Pair<Long, Double>>,
)
