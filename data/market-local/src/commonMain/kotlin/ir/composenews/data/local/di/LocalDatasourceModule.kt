package ir.composenews.data.local.di

import ir.composenews.data.local.database.MarketDao
import ir.composenews.data.local.database.MarketDatabase
import org.koin.dsl.module

/** Needs a `MarketDatabase` from the platform module (`localDatasourceAndroidModule` on Android). */
val localDatasourceModule =
    module {
        factory<MarketDao> { get<MarketDatabase>().marketDao() }
    }
