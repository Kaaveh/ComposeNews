package ir.composenews.appwatch

import android.app.Application
import ir.composenews.appwatch.di.appWatchModule
import ir.composenews.base.di.dispatcherModule
import ir.composenews.data.di.dataModule
import ir.composenews.data.local.di.localDatasourceAndroidModule
import ir.composenews.data.local.di.localDatasourceModule
import ir.composenews.data.remote.di.remoteDatasourceModule
import ir.composenews.domain.di.domainModule
import ir.composenews.marketdetail.di.marketDetailModule
import ir.composenews.marketlist.di.marketListModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class ComposeNewsWearApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@ComposeNewsWearApplication)
            modules(
                dispatcherModule,
                localDatasourceModule,
                localDatasourceAndroidModule,
                remoteDatasourceModule,
                dataModule,
                domainModule,
                marketListModule,
                marketDetailModule,
                appWatchModule,
            )
        }
    }
}
