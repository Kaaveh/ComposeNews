package ir.composenews.appwatch.di

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import org.koin.dsl.module

val appWatchModule =
    module {
        single<HttpClientEngine> { OkHttp.create() }
    }
