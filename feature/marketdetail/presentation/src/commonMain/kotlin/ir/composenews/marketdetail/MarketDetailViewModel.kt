@file:Suppress("ImportOrdering", "ktlint")

package ir.composenews.marketdetail

import androidx.lifecycle.viewModelScope
import ir.composenews.base.BaseViewModel
import ir.composenews.base.LoadableData
import ir.composenews.base.dispatcher.DispatcherProvider
import ir.composenews.domain.use_case.GetMarketByIdUseCase
import ir.composenews.domain.use_case.GetMarketChartUseCase
import ir.composenews.domain.use_case.GetMarketDetailUseCase
import ir.composenews.domain.use_case.ToggleFavoriteMarketListUseCase
import ir.composenews.network.Errors
import ir.composenews.network.Resource
import ir.composenews.uimarket.mapper.toMarket
import ir.composenews.uimarket.mapper.toMarketChartModel
import ir.composenews.uimarket.mapper.toMarketDetailModel
import ir.composenews.uimarket.model.MarketModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MarketDetailViewModel(
    private val getMarketChartUseCase: GetMarketChartUseCase,
    private val getMarketDetailUseCase: GetMarketDetailUseCase,
    private val toggleFavoriteMarketListUseCase: ToggleFavoriteMarketListUseCase,
    private val getMarketByIdUseCase: GetMarketByIdUseCase,
    dispatcherProvider: DispatcherProvider,
) : BaseViewModel(dispatcherProvider), MarketDetailContract {

    private var favoriteObserverJob: Job? = null
    private var chartJob: Job? = null
    private var detailJob: Job? = null
    /** The market the chart was last requested for; a range change reloads it. */
    private var chartMarketId: String? = null
    private var detailMarketId: String? = null

    private val mutableState = MutableStateFlow(MarketDetailContract.State())
    override val state: StateFlow<MarketDetailContract.State> = mutableState.asStateFlow()

    override fun event(event: MarketDetailContract.Event) = when (event) {
        is MarketDetailContract.Event.OnSetMarket -> setMarket(market = event.market)
        is MarketDetailContract.Event.OnFavoriteClick -> onFavoriteClick(market = event.market)
        is MarketDetailContract.Event.OnChartRangeSelect -> onChartRangeSelect(range = event.range)
    }

    private fun getMarketDetail(id: String) {
        mutableState.update {
            it.copy(marketDetail = LoadableData.Loading)
        }

        detailMarketId = id
        detailJob?.cancel()
        detailJob = getMarketDetailUseCase(id = id).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    result.data.let { detail ->
                        mutableState.update {
                            it.copy(marketDetail = LoadableData.Loaded(data = detail.toMarketDetailModel()))
                        }
                    }
                }

                is Resource.Error -> {
                    mutableState.update {
                        it.copy(
                            marketDetail = LoadableData.Error(error = result.error),
                        )
                    }
                }
            }
        }.catch { exception ->
            mutableState.update {
                it.copy(
                    marketDetail = LoadableData.Error(error = Errors.ExceptionError(message = exception.message)),
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun setMarket(market: MarketModel) {
        // The ViewModel outlives the screen: a range, chart or detail from one market doesn't carry over to the next.
        val isNewMarket = mutableState.value.market.data?.id != market.id
        val clearChart = isNewMarket && chartMarketId != market.id
        val clearDetail = isNewMarket && detailMarketId != market.id
        if (clearChart) {
            chartJob?.cancel()
            chartMarketId = null
        }
        if (clearDetail) {
            detailJob?.cancel()
            detailMarketId = null
        }
        mutableState.update {
            it.copy(
                market = LoadableData.Loaded(market),
                // A chart requested before this call keeps the range it was requested with.
                chartRange = if (clearChart) MarketDetailContract.ChartRange.Day else it.chartRange,
                marketChart = if (clearChart) LoadableData.Initial else it.marketChart,
                marketDetail = if (clearDetail) LoadableData.Initial else it.marketDetail,
            )
        }
        observeFavoriteState(market.id)
        loadMarketData(market.id)
    }

    /** Loads the chart and market data unless this market already has them loaded or loading. */
    private fun loadMarketData(id: String) {
        val state = mutableState.value
        val chartNeedsLoad = state.marketChart is LoadableData.Initial || state.marketChart is LoadableData.Error
        val detailNeedsLoad = state.marketDetail is LoadableData.Initial || state.marketDetail is LoadableData.Error
        if (chartMarketId != id || chartNeedsLoad) {
            getMarketChart(id)
        }
        if (detailMarketId != id || detailNeedsLoad) {
            getMarketDetail(id)
        }
    }

    private fun observeFavoriteState(id: String) {
        favoriteObserverJob?.cancel()
        favoriteObserverJob = getMarketByIdUseCase(id)
            .distinctUntilChanged()
            .onEach { dbMarket ->
                if (dbMarket == null) return@onEach
                mutableState.update { state ->
                    val current = state.market
                    if (current is LoadableData.Loaded && current.data.isFavorite != dbMarket.isFavorite) {
                        state.copy(
                            market = LoadableData.Loaded(
                                current.data.copy(isFavorite = dbMarket.isFavorite),
                            ),
                        )
                    } else {
                        state
                    }
                }
            }.launchIn(viewModelScope)
    }

    private fun onChartRangeSelect(range: MarketDetailContract.ChartRange) {
        if (range == mutableState.value.chartRange) return
        mutableState.update { it.copy(chartRange = range) }
        (chartMarketId ?: mutableState.value.market.data?.id)?.let { getMarketChart(id = it) }
    }

    private fun getMarketChart(id: String) {
        mutableState.update {
            it.copy(marketChart = LoadableData.Loading)
        }

        // A slower answer for the previous range must not replace the new one.
        chartMarketId = id
        chartJob?.cancel()
        chartJob = getMarketChartUseCase(id = id, days = mutableState.value.chartRange.days).onEach { result ->
            when (result) {
                is Resource.Success -> {
                    result.data.let { chart ->
                        mutableState.update {
                            it.copy(marketChart = LoadableData.Loaded(data = chart.toMarketChartModel()))
                        }
                    }
                }

                is Resource.Error -> {
                    mutableState.update {
                        it.copy(
                            marketChart = LoadableData.Error(error = result.error),
                        )
                    }
                }
            }
        }.catch { exception ->
            mutableState.update {
                it.copy(
                    marketChart = LoadableData.Error(error = Errors.ExceptionError(message = exception.message)),
                )
            }
        }.launchIn(viewModelScope)
    }

    private fun onFavoriteClick(market: MarketModel) {
        viewModelScope.launch {
            onIO {
                toggleFavoriteMarketListUseCase(market.toMarket())
            }
        }
    }
}
