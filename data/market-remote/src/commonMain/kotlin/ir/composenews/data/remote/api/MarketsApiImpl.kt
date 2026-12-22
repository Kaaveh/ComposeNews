@file:Suppress("ktlint")

package ir.composenews.data.remote.api

import io.ktor.client.HttpClient
import io.ktor.http.appendPathSegments
import ir.composenews.base.dispatcher.DispatcherProvider
import ir.composenews.network.ApiResponse
import ir.composenews.network.get
import ir.composenews.data.remote.dto.MarketChartResponse
import ir.composenews.data.remote.dto.MarketDetailResponse
import ir.composenews.data.remote.dto.MarketResponse
import ir.composenews.data.remote.util.HttpRoutes.COINS
import ir.composenews.data.remote.util.HttpRoutes.DAYS
import ir.composenews.data.remote.util.HttpRoutes.MARKETS
import ir.composenews.data.remote.util.HttpRoutes.MARKET_CHART
import ir.composenews.data.remote.util.HttpRoutes.ORDER
import ir.composenews.data.remote.util.HttpRoutes.PAGE
import ir.composenews.data.remote.util.HttpRoutes.PER_PAGE
import ir.composenews.data.remote.util.HttpRoutes.SPARKLINE
import ir.composenews.data.remote.util.HttpRoutes.VS_CURRENCY
import kotlinx.coroutines.withContext

class MarketsApiImpl(
    private val httpClient: HttpClient,
    private val dispatchers: DispatcherProvider,
) : MarketsApi {
    override suspend fun getMarkets(
        currency: String,
        order: String,
        perPage: Int,
        page: Int,
        sparkline: Boolean,
    ): ApiResponse<List<MarketResponse>> = withContext(dispatchers.io) {
        val response = httpClient.get<List<MarketResponse>> {
            url {
                appendPathSegments(COINS, MARKETS)
                parameters.append(VS_CURRENCY, currency)
                parameters.append(ORDER, order)
                parameters.append(PER_PAGE, perPage.toString())
                parameters.append(PAGE, page.toString())
                parameters.append(SPARKLINE, sparkline.toString())
            }
        }
        response
    }

    override suspend fun getMarketChart(
        id: String,
        currency: String,
        days: Int,
    ): ApiResponse<MarketChartResponse> = withContext(dispatchers.io) {
        val response = httpClient.get<MarketChartResponse> {
            url {
                appendPathSegments(COINS, id, MARKET_CHART)
                parameters.append(VS_CURRENCY, currency)
                parameters.append(DAYS, days.toString())
            }
        }
        response
    }

    override suspend fun getMarketDetail(id: String): ApiResponse<MarketDetailResponse> =
        withContext(dispatchers.io) {
            val response = httpClient.get<MarketDetailResponse> {
                url {
                    appendPathSegments(COINS, id)
                }
            }
            response
        }
}
