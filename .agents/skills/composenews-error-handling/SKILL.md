---
name: composenews-error-handling
description: |
  Error handling in ComposeNews: ApiResponse and apiResponseOf (core:network:ktor), StatusCode, Errors (ApiError, ExceptionError, RateLimited), Resource<T, E>, LoadableData (core:base), errorViewMapper, the 429 countdown and sync errors. Use whenever handling a failed API call, adding an error case, mapping errors to state or UI text, or showing loading/error states. Trigger on "error handling", "Errors", "Resource", "ApiResponse", "LoadableData", "rate limit", "429", "error message", "retry".
---

# ComposeNews Error Handling

> Root `AGENTS.md` overrides this skill.

There is no `Result<T, E>`, `DataError` or `UiText` here. Errors travel through four types, one per layer:

```
Ktor HttpResponse ─apiResponseOf─▶ ApiResponse<T> ─repository─▶ Resource<T, Errors> ─ViewModel─▶ LoadableData<T> / syncError ─▶ UI text
 (core:network:ktor)                 (data:market-remote)        (domain contract)                 (core:base)                   (Compose / SwiftUI)
```

## 1. `ApiResponse<T>`: the HTTP result (`core:network:ktor`)

```kotlin
sealed interface ApiResponse<out T> {
    data class Success<T>(val data: T) : ApiResponse<T>
    sealed interface Failure<T> : ApiResponse<T> {
        data class Error(val payload: Any?) : Failure<Nothing>          // non-2xx; payload is the HttpResponse
        data class Exception(val throwable: Throwable) : Failure<Nothing> // no response: network, timeout, parsing
    }
}
```

- `apiResponseOf { }` (used by `HttpClient.get<T> { }`) turns a 2xx (`successCode = 200..299`) into `Success(body)`, any other status into `Failure.Error(response)`, and a thrown `Exception` into `Failure.Exception`. Note that it catches `CancellationException` too.
- `Failure.Error.statusCode` maps the status to the `StatusCode` enum (unknown codes → `StatusCode.Unknown`); `payloadResponse` gives the `HttpResponse` and throws if the payload is something else.
- `ResponseTransformer.kt` has chainable `onSuccess` / `onError` / `onException` (and `suspend…` variants with `suspendMap`), used by `MarketRepositoryImpl.fetchChart` / `fetchDetail`. A plain `when` over the three cases (as in `fetchMarketList`) is equally fine.

## 2. `Errors`: the error type every layer shares

```kotlin
sealed class Errors {
    data class ApiError(val message: String?, val code: Int) : Errors()
    data class ExceptionError(val message: String?, val throwable: Throwable? = null) : Errors()
    data class RateLimited(val retryAfterSeconds: Int) : Errors() // HTTP 429
}
```

`ApiResponse.Failure.Error.toErrors()` (`ErrorMapper.kt` in `core:network:ktor`) is the only place that builds an `Errors` from a response: a 429 becomes `RateLimited` with the `Retry-After` header, or 60 seconds when CoinGecko leaves it out; every other status becomes `ApiError(status.mapMessageStatusCode(), code)`. An exception becomes `Errors.ExceptionError(message, throwable)` in the repository.

A new error case: add a subclass to `Errors`, build it in `toErrors()` (or the repository), then handle it in `errorViewMapper` and in `errorMessage` in `iosApp/iosApp/Format.swift`. Both are exhaustive `when`/`switch`es, so the compilers point at every place to update.

## 3. `Resource<T, E>`: what the repository returns

```kotlin
sealed class Resource<out T, out E> {
    data class Success<out T>(val data: T) : Resource<T, Nothing>()
    data class Error<out E>(val error: E) : Resource<Nothing, E>()
}
```

`MarketRepository` returns `Resource<…, Errors>` for network work (`syncMarketList()`, `fetchChart`, `fetchDetail`) and plain `Flow<List<Market>>` for Room reads, which don't fail in practice. That's why `domain:market` depends on `core:network:ktor`. Use cases pass `Resource` through unchanged.

## 4. `LoadableData<T>`: what a screen's state holds (`core:base`)

```kotlin
sealed class LoadableData<out T> {
    abstract val data: T?
    data object Initial : LoadableData<Nothing>()
    data object Loading : LoadableData<Nothing>()
    data class Loaded<T>(override val data: T) : LoadableData<T>()
    data class Error(val error: Errors) : LoadableData<Nothing>()
}
```

The ViewModel maps `Resource` to it and catches anything the flow throws, as `MarketDetailViewModel.getMarketChart` does:

```kotlin
chartJob = getMarketChartUseCase(id = id, days = mutableState.value.chartRange.days).onEach { result ->
    when (result) {
        is Resource.Success -> mutableState.update { it.copy(marketChart = LoadableData.Loaded(result.data)) }
        is Resource.Error -> mutableState.update { it.copy(marketChart = LoadableData.Error(result.error)) }
    }
}.catch { e ->
    mutableState.update { it.copy(marketChart = LoadableData.Error(Errors.ExceptionError(message = e.message))) }
}.launchIn(viewModelScope)
```

- One `LoadableData` per independently loading part of the screen (`market`, `marketChart`, `marketDetail`), so a failed chart doesn't hide the rest.
- `data` is non-null only for `Loaded`; `isLoading` is an extension for `Loading`.

## Sync errors and the 429 countdown (`MarketListViewModel`)

The market list keeps showing stored markets when a sync fails:

- No stored markets → `marketList = LoadableData.Error(error)` and the screen shows `SyncErrorPane`.
- Stored markets → the list stays `Loaded` and `syncError` is set; the UI shows it once (snackbar on Android, banner on iOS) and sends `OnSyncErrorShown` to clear it.
- `Errors.RateLimited` starts a countdown in `retryInSeconds`; `OnRefresh` does nothing until it reaches 0, and the retry button shows `formatRetry(...)`.
- In the background, `SyncWorker` returns `Result.retry()` on `Resource.Error` or an exception; iOS's `ForegroundSyncScheduler` logs and waits for the next foreground.

## Showing errors

- **Compose:** `errorViewMapper(errors): String` (`core:base`) gives the English text. `LoadableComponent(loadableData, loading, error, loaded)` (`core:ui`) switches on the four states; screens may also `when` over `LoadableData` directly. Error and empty screens use `StatePane` / `SyncErrorPane` from `library:designsystem`, never Lottie.
- **SwiftUI:** `errorMessage(_:)` in `Format.swift` gives localized text (`Localizable.xcstrings`); error and empty screens use `ContentUnavailableView` (`MarketErrorPane` in `MarketListView.swift`), with `formatRetry` from `Format.swift`.

## Don'ts

- Don't throw from a repository for an expected failure; return `Resource.Error`.
- Don't put an `Errors` into the UI without a mapping on both platforms.
- Don't add a second error hierarchy or wrapper; extend `Errors`.
