package ir.composenews.data.local.di

import ir.composenews.data.local.database.MarketDatabase
import ir.composenews.data.local.database.marketDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val localDatasourceAndroidModule =
    module {
        single<MarketDatabase> { marketDatabase(androidContext(), get()) }
    }
