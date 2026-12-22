@file:Suppress("TopLevelPropertyNaming")

package ir.composenews.data.remote.api

import ir.composenews.data.remote.dto.MarketChartResponse
import ir.composenews.data.remote.dto.MarketDetailResponse
import ir.composenews.data.remote.dto.MarketResponse
import ir.composenews.network.ApiResponse

interface MarketsApi {
    suspend fun getMarkets(
        currency: String,
        order: String,
        perPage: Int,
        page: Int,
        sparkline: Boolean,
    ): ApiResponse<List<MarketResponse>>

    suspend fun getMarketChart(
        id: String,
        currency: String,
        days: Int,
    ): ApiResponse<MarketChartResponse>

    suspend fun getMarketDetail(id: String): ApiResponse<MarketDetailResponse>
}
