---
name: composenews-data-layer
description: |
  Data layer for ComposeNews: Ktor MarketsApi (data:market-remote), Room KMP MarketDatabase and MarketDao (data:market-local), MarketRepositoryImpl and its mappers (data:market-repository), DTOs, entities, migrations and the market sync. Use whenever writing or reviewing an API call, DTO, Room entity, DAO query, migration, mapper or repository method, or changing how markets are synced or stored. Trigger on "add an endpoint", "new field from CoinGecko", "DTO", "Room entity", "DAO", "migration", "mapper", "repository", "sync".
---

# ComposeNews Data Layer

> Root `AGENTS.md` overrides this skill.

Everything here is KMP `commonMain` except the HTTP engine and the database builder, which are a few lines per platform. Errors and the `ApiResponse` → `Resource` conversion are in **composenews-error-handling**.

## Data flow

```
CoinGecko ──Ktor──▶ MarketsApi ──▶ MarketRepositoryImpl ──▶ use cases (domain:market) ──▶ ViewModels
                                     │        ▲
                                     ▼        │ Flow<List<MarketEntity>>
                                  MarketDao (Room, composenews.db)
```

- **Market list and favorites: Room is the source of truth.** `getMarketList()`, `getFavoriteMarketList()` and `getMarketById()` map DAO flows. `syncMarketList()` fetches the top 250 in one call (`per_page = 250`, `order = market_cap_desc`, `sparkline = true`) and writes them with `MarketDao.replaceTopMarkets`. No Paging.
- **Chart and detail: network only.** `fetchChart(id, days)` and `fetchDetail(id)` return a cold `Flow<Resource<…, Errors>>` that emits once; nothing is cached.
- `MarketRepositoryImpl` is a Koin `single` so overlapping `syncMarketList()` calls (the launch sync and the list's own) share one request through a `Mutex` and `CompletableDeferred`: CoinGecko's free tier answers a second one with a 429. Keep that when you touch sync.
- An empty sync answer is ignored rather than written, since it would clear every rank and blank the list.

## Remote: `data:market-remote`

`MarketsApi` is an interface returning `ApiResponse<T>`; `MarketsApiImpl` builds requests with the `HttpClient.get<T> { }` helper from `core:network:ktor` and runs on `dispatchers.io`. Path segments and query names are constants in `HttpRoutes` (base URL `https://api.coingecko.com/api/v3/`).

```kotlin
override suspend fun getMarketChart(id: String, currency: String, days: Int): ApiResponse<MarketChartResponse> =
    withContext(dispatchers.io) {
        httpClient.get<MarketChartResponse> {
            url {
                appendPathSegments(COINS, id, MARKET_CHART)
                parameters.append(VS_CURRENCY, currency)
                parameters.append(DAYS, days.toString())
            }
        }
    }
```

- `remoteDatasourceModule` builds the `HttpClient` (`defaultRequest` base URL, `ContentNegotiation` with `ignoreUnknownKeys = true`, `Logging`) from an `HttpClientEngine` it doesn't provide. Each app supplies the engine: `app`'s `live` flavor uses OkHttp with Chucker (`app/src/live/.../BackendModules.kt`), the `fixture` flavor uses `FixtureMarketsEngine` (a Ktor `MockEngine` with fixed JSON for benchmarks), and iOS uses `remoteDatasourceIosModule` (`Darwin`).
- A new endpoint: add the function to `MarketsApi`, implement it in `MarketsApiImpl` with `HttpRoutes` constants, add a fixture route to `FixtureMarketsEngine` if the benchmark build reaches it, and extend `FakeMarketsApi` in `data/market-repository/src/commonTest`.

### DTOs

`@Serializable` data classes in `remotedatasource/dto`, named `…Response`, snake_case mapped with `@SerialName`. Fields CoinGecko may leave out are nullable with a default (`MarketResponse.currentPrice: Double? = null`); sparkline gaps arrive as `null` and the mappers drop them.

## Local: `data:market-local` (Room KMP)

- One table, `marketEntity` (`MarketEntity`). Booleans are `Long` (`TRUE = 1L`, `FALSE = 0L` in `DbConst.kt`) and the sparkline is a comma-separated `String?`, since the table keeps the column types of the SQLDelight schema it replaced (#360). Name and symbol are not unique on purpose: CoinGecko reuses them.
- `MarketDao` returns `Flow` for reads and `suspend` for writes. Multi-step writes are `@Transaction` default methods (`insertMarkets`, `replaceTopMarkets`). `insertMarkets` does insert-or-ignore then `updateMarketData`, so a sync never resets `isFavorite`.
- A market that drops out of the top 250 keeps its row and favorite flag; `clearMarketCapRanks()` nulls its rank and `getMarketList()` lists only ranked rows.
- `buildMarketDatabase(builder, dispatchers, driver)` in `commonMain` sets the driver and `setQueryCoroutineContext(dispatchers.io)`. Android: `marketDatabase(context, dispatchers)` with `AndroidSQLiteDriver` and `LegacyImportCallback`, which copies the old SQLDelight `MarketDatabase` file once and deletes it. iOS: `marketDatabase(dispatchers)` with `BundledSQLiteDriver` in the Documents directory.
- Koin: `localDatasourceModule` (common) provides `MarketDao` from a `MarketDatabase` that `localDatasourceAndroidModule` or `localDatasourceIosModule` provides.

### Schema changes

1. Change `MarketEntity` (new columns nullable or with a default) and the DAO queries that list columns (`updateMarketData`).
2. Bump `version` in `@Database` and add `AutoMigration(from = n, to = n + 1)`, or a manual `Migration` when Room can't infer it.
3. Build once so KSP writes `schemas/ir.composenews.localdatasource.database.MarketDatabase/<n>.json`; commit it.
4. Extend `MarketDatabaseMigrationTest` (Robolectric) and the shared `MarketDaoChecks` (see **composenews-unit-testing**).
5. `LegacyImportCallback` copies only the original seven columns; leave it alone unless the legacy schema matters.

## Mappers: `data:market-repository/mapper`

Top-level extension functions, one file per source type: `MarketResponse.toMarketEntity()` / `.toMarket()`, `MarketEntity.toMarket()`, `Market.toMarketEntity()`, `MarketDetailResponse.toMarketDetail()`, `MarketChartResponse.toMarketChart()`. Missing numbers become `0.0`/`0`, missing lists `emptyList()`. The domain-to-UI mapping (`Market.toMarketModel()`) lives in `core:uimarket`, not here.

## Checklist: a new field from CoinGecko

1. DTO field (nullable, `@SerialName`) in `data:market-remote`.
2. Domain model field in `domain:market` (`Market` or `MarketDetail`), with a default if it is optional.
3. Entity column + migration if it is stored (above).
4. Mappers in `data:market-repository`, and `MarketModel` + `toMarketModel()`/`toMarket()` in `core:uimarket` if the UI shows it.
5. Mapper tests (`MarketDtoMapperTest`, `MarketEntityMapperTest`) and fixtures (`FixtureMarketsEngine`, `FakeMarketRepository`).
6. Then the UI on both platforms: Compose (`feature:*:ui`) and SwiftUI (`iosApp`).
