package ir.composenews.data.local.di

import ir.composenews.data.local.database.MarketDatabase
import ir.composenews.data.local.database.marketDatabase
import org.koin.dsl.module

val localDatasourceIosModule =
    module {
        single<MarketDatabase> { marketDatabase(get()) }
    }
