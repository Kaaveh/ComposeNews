# How is ComposeNews structured? {#composenews-architecture}

ComposeNews keeps market logic in shared Kotlin Multiplatform modules and paints that state with native UI: **Compose on Android, SwiftUI on iOS**. Room is the source of truth for the market list.

- Phone, Wear OS, TV, and iOS all talk to the same shared ViewModels.
- The list reads stored markets first, then syncs the CoinGecko top 250 into Room.
- Chart and detail skip the database and fetch the network on each request.
- A failed refresh keeps stored markets on screen. An empty list shows the error.

@answer scope="README architecture · pinned commit e8c4a71 · list, sync, and modules"
@meta locale=en repo_url=https://github.com/Kaaveh/ComposeNews repo_revision=e8c4a712568e1e55394f3b3882cb981ce40e99bc
@source settings title="Gradle modules" path=settings.gradle.kts lines=35:63
@source applaunch title="Phone app launch and sync" path=app/src/main/java/ir/composenews/ComposeNewsApplication.kt lines=31:47
@source ioslaunch title="iOS launch" path=iosApp/iosApp/ComposeNewsApp.swift lines=3:12
@source listvm title="Market list ViewModel" path=feature/marketlist/presentation/src/commonMain/kotlin/ir/composenews/marketlist/MarketListViewModel.kt lines=66:107
@source repo title="Market repository" path=data/market-repository/src/commonMain/kotlin/ir/composenews/data/repository/MarketRepositoryImpl.kt lines=50:88
@source api title="CoinGecko markets call" path=data/market-remote/src/commonMain/kotlin/ir/composenews/remotedatasource/api/MarketsApiImpl.kt lines=28:45
@source routes title="CoinGecko base URL" path=data/market-remote/src/commonMain/kotlin/ir/composenews/remotedatasource/util/HttpRoutes.kt lines=3:6
@source konsist title="commonMain import check" path=konsist/src/test/java/ir/composenews/konsist/KonsistKmpTest.kt lines=26:32
@source wear title="Wear OS Koin start" path=app-watch/app/src/main/java/ir/composenews/ComposeNewsWearApplication.kt lines=16:33
@source tv title="TV Koin start" path=app-tv/app/src/main/java/ir/composenews/tv/ComposeNewsTvApplication.kt lines=16:33
@source retry title="429 retry default" path=core/network/ktor/src/commonMain/kotlin/ir/composenews/network/ErrorMapper.kt lines=8:15
@source worker title="SyncWorker retry" path=core/sync/src/androidMain/kotlin/ir/composenews/sync/worker/SyncWorker.kt lines=32:36
@source iossync title="iOS foreground sync" path=core/sync/src/iosMain/kotlin/ir/composenews/sync/ForegroundSyncScheduler.kt lines=23:34

## What talks to what? {#system-map}

Four apps share one data path. Each UI sends events to a shared ViewModel and draws the state that comes back.[](source:listvm)

@architecture id=system-map-flow title="ComposeNews system map"
| role frontend | App UI |
| role backend | Shared logic |
| role database | On-device store |
| role external | Remote API |
| phone | Phone app | frontend | source:applaunch |
| wear | Wear OS | frontend | source:wear |
| tv | Android TV | frontend | source:tv |
| ios | iOS app | frontend | source:ioslaunch |
| vms | Shared ViewModels | backend | source:listvm |
| domain | Domain use cases | backend |
| repo | Market repository | backend | source:repo |
| room | Room database | database | source:repo |
| ktor | Ktor MarketsApi | backend | source:api |
| gecko | CoinGecko API | external | source:routes |
| phone > vms | events | emphasis |
| ios > vms | events | emphasis |
| wear > vms | events |
| tv > vms | events |
| vms > domain | use cases | emphasis |
| domain > repo | repository | emphasis |
| repo > room | read and write | emphasis |
| room > repo | market rows | emphasis |
| repo > ktor | fetch top 250 | emphasis |
| ktor > gecko | HTTPS | emphasis |

@steps id=open-list-steps
| open | Phone app | The phone app starts Koin and schedules WorkManager sync. | system-map-flow | phone |
| event | Shared ViewModels | The list screen sends OnGetMarketList. The ViewModel observes Room and starts a sync. | system-map-flow | vms |
| store | Room database | Stored rows come back through the repository and use cases. | system-map-flow | room |
| fetch | CoinGecko API | Sync asks Ktor for the top 250 in USD, ordered by market cap. | system-map-flow | gecko |
| write | Market repository | A non-empty answer replaces ranked rows. An empty answer is ignored. | system-map-flow | repo |

## How do the modules split? {#modules}

Dependencies point inward: apps use features, features use domain and data, and those use core and library.[](source:settings)

@tree id=module-tree title="ComposeNews modules"
| root | ComposeNews | - | source:settings |
| android | Android apps | root |
| ios | iOS | root | source:ioslaunch |
| features | Features | root |
| domain | domain:market | root |
| data | Data | root |
| core | Core | root |
| library | Library | root |
| checks | konsist | root | source:konsist |
| app | app | android |
| watch | app-watch | android |
| tvapp | app-tv | android |
| iosapp | iosApp | ios |
| shared | shared | ios |
| list | marketlist | features |
| detail | marketdetail | features |

`konsist` fails the build if `commonMain` imports Compose or the Android SDK.[](source:konsist)

## Where does list data live? {#list-data}

| Path | Source of truth | Cached? |
| --- | --- | --- |
| Market list and favorites | Room `composenews.db` {good:Room} | Yes |
| Chart | CoinGecko {caution:Network} | No |
| Detail | CoinGecko {caution:Network} | No |

The repository is a Koin `single`, so the launch sync and the list sync share one in-flight request. CoinGecko can answer a second overlapping call with HTTP 429.[](source:repo)

@callout level=note title="Wear OS and TV sync"
The Wear OS and TV apps start the shared Koin modules, but they do not call `SyncScheduler`. Their list screens still sync when `OnGetMarketList` runs.[](source:wear)

## What happens when sync fails? {#sync-failure}

- If Room already has markets, they stay on screen and the error goes to `syncError`.
- If the list is still empty, the screen shows `LoadableData.Error`.
- A 429 starts a countdown from `Retry-After`, or 60 seconds when that header is missing.[](source:retry)
- WorkManager retries a failed `SyncWorker`. iOS waits for the next foreground sync.[](source:worker)[](source:iossync)

@code source=listvm language=kotlin
