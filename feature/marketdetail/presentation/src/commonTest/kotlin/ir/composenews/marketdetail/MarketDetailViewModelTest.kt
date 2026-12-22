@file:Suppress("MaxLineLength", "ktlint")

package ir.composenews.marketdetail

import app.cash.turbine.test
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import ir.composenews.base.LoadableData
import ir.composenews.testing.MainCoroutineListener
import ir.composenews.testing.dispatcher.TestDispatcherProvider
import ir.composenews.testing.repository.FakeMarketRepository
import ir.composenews.domain.model.Market
import ir.composenews.domain.model.MarketChart
import ir.composenews.domain.model.PricePoint
import ir.composenews.domain.model.MarketDetail
import ir.composenews.domain.use_case.GetMarketByIdUseCase
import ir.composenews.domain.use_case.GetMarketChartUseCase
import ir.composenews.domain.use_case.GetMarketDetailUseCase
import ir.composenews.domain.use_case.ToggleFavoriteMarketListUseCase
import ir.composenews.network.Errors
import ir.composenews.network.Resource
import ir.composenews.uimarket.mapper.toMarket
import ir.composenews.uimarket.mapper.toMarketChartModel
import ir.composenews.uimarket.mapper.toMarketDetailModel
import ir.composenews.uimarket.mapper.toMarketModel
import ir.composenews.uimarket.model.MarketChartModel
import ir.composenews.uimarket.model.MarketDetailModel
import ir.composenews.uimarket.model.MarketModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf

class MarketDetailViewModelTest : StringSpec({
    val dispatcherProvider = TestDispatcherProvider()
    lateinit var repository: FakeMarketRepository
    lateinit var viewModel: MarketDetailViewModel

    extensions(MainCoroutineListener(dispatcherProvider.testScheduler))

    beforeEach {
        // Like the relaxed mocks these replace: no stored market, and requests that complete without a value.
        repository = FakeMarketRepository().apply {
            marketById = { flowOf(null) }
            chart = { _, _ -> emptyFlow() }
            detail = { emptyFlow() }
        }
        viewModel = MarketDetailViewModel(
            getMarketChartUseCase = GetMarketChartUseCase(repository),
            getMarketDetailUseCase = GetMarketDetailUseCase(repository),
            toggleFavoriteMarketListUseCase = ToggleFavoriteMarketListUseCase(repository),
            getMarketByIdUseCase = GetMarketByIdUseCase(repository),
            dispatcherProvider = dispatcherProvider,
        )
    }

    "Given initial state, When ViewModel is created, Then state should be initial" {
        val initialState = viewModel.state.value

        initialState.market.shouldBeInstanceOf<LoadableData.Initial>()
        initialState.marketDetail.shouldBeInstanceOf<LoadableData.Initial>()
        initialState.marketChart.shouldBeInstanceOf<LoadableData.Initial>()
    }

    "Given market model from nav stack, When set market event is triggered, Then market state is updated" {
        val marketModel = provideMarketList(1).first().toMarketModel()

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = marketModel))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        marketState.data shouldBe marketModel
    }

    "Given calling market detail use case, When the market is set, Then the detail is loaded as a UI model" {
        val marketDetail = provideMarketDetail()
        repository.detail = { flowOf(Resource.Success(marketDetail)) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "testId")))

        viewModel.state.value.marketDetail shouldBe LoadableData.Loaded(data = marketDetail.toMarketDetailModel())
    }

    "Given market chart use case, When the market is set, Then the chart is loaded as a UI model" {
        val marketChart = provideMarketChart()
        repository.chart = { _, _ -> flowOf(Resource.Success(marketChart)) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "testId")))

        viewModel.state.value.marketChart shouldBe LoadableData.Loaded(data = marketChart.toMarketChartModel())
    }

    "Given market detail use case fails, When get market detail is triggered, Then error state is set" {
        val exception = RuntimeException("Network Error")
        repository.detail = { flow { throw exception } }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "testId")))

        val state = viewModel.state.value.marketDetail
        state.shouldBeInstanceOf<LoadableData.Error>()
        (state.error as Errors.ExceptionError).message shouldBe exception.message
    }

    "Given market chart use case fails, When get market chart is triggered, Then error state is set" {
        val exception = RuntimeException("Network Error")
        repository.chart = { _, _ -> flow { throw exception } }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "testId")))

        val state = viewModel.state.value.marketChart
        state.shouldBeInstanceOf<LoadableData.Error>()
        (state.error as Errors.ExceptionError).message shouldBe exception.message
    }

    "Given a market, When favorite click event is triggered, Then toggle favorite use case is called" {
        val marketModel = provideMarketList(1).first().toMarketModel()

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = marketModel))
        viewModel.event(MarketDetailContract.Event.OnFavoriteClick(market = marketModel))

        repository.toggled shouldBe listOf(marketModel.toMarket())
    }

    "Given a market that is already favorited, When set market event fires, Then market state has isFavorite true" {
        val marketModel = provideMarketList(1, isFavorite = true).first().toMarketModel()

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = marketModel))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        marketState.data.isFavorite shouldBe true
    }

    "Given DB emits a favorited market, When set market fires, Then isFavorite reflects DB value" {
        val marketModel = provideMarketList(1, isFavorite = false).first().toMarketModel()
        val dbMarket = marketModel.toMarket().copy(isFavorite = true)
        repository.marketById = { id -> flowOf(dbMarket.takeIf { id == marketModel.id }) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = marketModel))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        marketState.data.isFavorite shouldBe true
    }

    "Given DB emits a non-favorited market, When set market fires, Then isFavorite reflects DB value" {
        val marketModel = provideMarketList(1, isFavorite = true).first().toMarketModel()
        val dbMarket = marketModel.toMarket().copy(isFavorite = false)
        repository.marketById = { id -> flowOf(dbMarket.takeIf { id == marketModel.id }) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = marketModel))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        marketState.data.isFavorite shouldBe false
    }

    "Given a market with positive price change, When set market event fires, Then priceChangePercentage24h is positive in state" {
        val market = Market(
            id = "btc",
            name = "Bitcoin",
            symbol = "BTC",
            currentPrice = 50000.0,
            priceChangePercentage24h = 7.5,
            imageUrl = "",
            isFavorite = false,
        )

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = market.toMarketModel()))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        (marketState.data.priceChangePercentage24h > 0) shouldBe true
    }

    "Given a market with negative price change, When set market event fires, Then priceChangePercentage24h is negative in state" {
        val market = Market(
            id = "eth",
            name = "Ethereum",
            symbol = "ETH",
            currentPrice = 3000.0,
            priceChangePercentage24h = -3.2,
            imageUrl = "",
            isFavorite = false,
        )

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = market.toMarketModel()))

        val marketState = viewModel.state.value.market
        marketState.shouldBeInstanceOf<LoadableData.Loaded<MarketModel>>()
        (marketState.data.priceChangePercentage24h < 0) shouldBe true
    }

    "Given market chart with multiple data points, When loaded, Then all data points are present in state" {
        val prices = persistentListOf(
            Pair(1000L, 100.0),
            Pair(2000L, 110.0),
            Pair(3000L, 105.0),
        )
        val marketChart = MarketChart(prices = prices)
        repository.chart = { _, _ -> flowOf(Resource.Success(marketChart)) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "btc")))

        val chartState = viewModel.state.value.marketChart
        chartState.shouldBeInstanceOf<LoadableData.Loaded<MarketChartModel>>()
        chartState.data.prices.size shouldBe 3
    }

    "Given chart and detail fetch together, When both complete, Then both states are Loaded" {
        repository.chart = { _, _ -> flowOf(Resource.Success(provideMarketChart())) }
        repository.detail = { flowOf(Resource.Success(provideMarketDetail())) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "btc")))

        viewModel.state.value.marketChart.shouldBeInstanceOf<LoadableData.Loaded<MarketChartModel>>()
        viewModel.state.value.marketDetail.shouldBeInstanceOf<LoadableData.Loaded<MarketDetailModel>>()
    }

    "Given market detail API returns Resource.Error, When event triggered, Then error state contains the API error" {
        val apiError = Errors.ApiError(message = "Not Found", code = 404)
        repository.detail = { flowOf(Resource.Error(apiError)) }

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "unknown")))

        val state = viewModel.state.value.marketDetail
        state.shouldBeInstanceOf<LoadableData.Error>()
        (state.error as Errors.ApiError).code shouldBe 404
    }

    "Given a shown market, When a chart range is selected, Then the chart reloads for that many days" {
        val weekChart = MarketChart(persistentListOf(PricePoint(1L, 100.0), PricePoint(2L, 110.0)))
        repository.chart = { id, days -> if (id == "btc" && days == 7) flowOf(Resource.Success(weekChart)) else emptyFlow() }
        viewModel.event(MarketDetailContract.Event.OnSetMarket(provideMarketList(1).first().toMarketModel().copy(id = "btc")))

        viewModel.event(MarketDetailContract.Event.OnChartRangeSelect(MarketDetailContract.ChartRange.Week))

        viewModel.state.value.chartRange shouldBe MarketDetailContract.ChartRange.Week
        viewModel.state.value.marketChart shouldBe LoadableData.Loaded(weekChart.toMarketChartModel())
        viewModel.state.value.rangeChange shouldBe 10.0
    }

    "Given the selected range, When it is selected again, Then the chart is not reloaded" {
        viewModel.event(MarketDetailContract.Event.OnSetMarket(provideMarketList(1).first().toMarketModel().copy(id = "same")))
        val callsAfterSelection = repository.chartCalls.count { it.first == "same" }

        viewModel.event(MarketDetailContract.Event.OnChartRangeSelect(MarketDetailContract.ChartRange.Day))

        repository.chartCalls.count { it.first == "same" } shouldBe callsAfterSelection
    }

    "Given a market whose chart and detail are loaded, When the same market is set again, Then they are not requested again" {
        viewModel.event(MarketDetailContract.Event.OnSetMarket(provideMarketList(1).first().toMarketModel().copy(id = "again")))
        val chartCalls = repository.chartCalls.size

        viewModel.event(MarketDetailContract.Event.OnSetMarket(provideMarketList(1).first().toMarketModel().copy(id = "again")))

        repository.chartCalls.size shouldBe chartCalls
    }

    "Given a slow chart for the old range, When it answers after a new range was picked, Then it is ignored" {
        val dayChart = MutableSharedFlow<Resource<MarketChart, Errors>>()
        val weekChart = MarketChart(persistentListOf(PricePoint(1L, 100.0), PricePoint(2L, 90.0)))
        repository.chart = { id, days ->
            when {
                id != "slow" -> emptyFlow()
                days == 7 -> flowOf(Resource.Success(weekChart))
                else -> dayChart
            }
        }
        viewModel.event(MarketDetailContract.Event.OnSetMarket(provideMarketList(1).first().toMarketModel().copy(id = "slow")))

        viewModel.event(MarketDetailContract.Event.OnChartRangeSelect(MarketDetailContract.ChartRange.Week))
        dayChart.emit(Resource.Success(provideMarketChart()))

        viewModel.state.value.marketChart shouldBe LoadableData.Loaded(weekChart.toMarketChartModel())
        viewModel.state.value.rangeChange shouldBe -10.0
    }

    "Given a range picked for one market, When another market is set, Then the range goes back to 1D" {
        val model = provideMarketList(1).first().toMarketModel()
        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "a")))
        viewModel.event(MarketDetailContract.Event.OnChartRangeSelect(MarketDetailContract.ChartRange.Year))

        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "a")))
        viewModel.state.value.chartRange shouldBe MarketDetailContract.ChartRange.Year

        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "b")))
        viewModel.state.value.chartRange shouldBe MarketDetailContract.ChartRange.Day
    }

    "Given one market's chart and detail, When another market is set, Then they are cleared until it loads its own" {
        val model = provideMarketList(1).first().toMarketModel()
        repository.chart = { id, days -> if (id == "a" && days == 1) flowOf(Resource.Success(provideMarketChart())) else emptyFlow() }
        repository.detail = { id -> if (id == "a") flowOf(Resource.Success(provideMarketDetail())) else emptyFlow() }
        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "a")))

        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "a")))
        viewModel.state.value.marketChart.shouldBeInstanceOf<LoadableData.Loaded<MarketChartModel>>()

        viewModel.event(MarketDetailContract.Event.OnSetMarket(model.copy(id = "b")))
        viewModel.state.value.marketChart shouldBe LoadableData.Loading
        viewModel.state.value.marketDetail shouldBe LoadableData.Loading
        viewModel.state.value.rangeChange shouldBe null
    }

    "Given a slow detail for the previous market, When it answers after the next one was requested, Then it is ignored" {
        val slowDetail = MutableSharedFlow<Resource<MarketDetail, Errors>>()
        val nextDetail = provideMarketDetail()
        repository.detail = { id ->
            when (id) {
                "btc" -> slowDetail
                "eth" -> flowOf(Resource.Success(nextDetail))
                else -> emptyFlow()
            }
        }
        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "btc")))

        viewModel.event(MarketDetailContract.Event.OnSetMarket(market = provideMarketList(1).first().toMarketModel().copy(id = "eth")))
        slowDetail.emit(Resource.Success(provideMarketDetail()))

        viewModel.state.value.marketDetail shouldBe LoadableData.Loaded(nextDetail.toMarketDetailModel())
    }
})

private var nextId = 0

private fun provideMarketList(size: Int, isFavorite: Boolean = false): List<Market> =
    (0 until size).map {
        Market(
            id = "market-${nextId++}",
            name = "Market$it",
            symbol = "SYM",
            currentPrice = 100.0,
            priceChangePercentage24h = 1.0,
            isFavorite = isFavorite,
            imageUrl = "google.com",
        )
    }

private fun provideMarketDetail(): MarketDetail = MarketDetail(
    id = "detail-${nextId++}",
    name = "Test Market",
    marketCapRank = 1,
    marketData = null,
)

private fun provideMarketChart(): MarketChart = MarketChart(
    prices = persistentListOf(
        PricePoint(CHART_TIME, 100.0),
        PricePoint(CHART_TIME, 101.0),
    ),
)

private const val CHART_TIME = 1_700_000_000_000L
