package com.hoopsie.app.di

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.hoopsie.app.data.game.DataStoreGameRepository
import com.hoopsie.app.data.pattern.AssetPatternRepository
import com.hoopsie.app.data.project.HoopsieDatabase
import com.hoopsie.app.data.project.ProjectDao
import com.hoopsie.app.data.project.RoomProjectRepository
import com.hoopsie.app.data.store.LocalChartStore
import com.hoopsie.app.domain.ChartStore
import com.hoopsie.app.domain.GameRepository
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.ProjectRepository
import com.hoopsie.app.domain.model.Sale
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Qualifier
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Lives as long as the app, for work that must outlive a screen. Room and DataStore leave the main thread themselves. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): HoopsieDatabase =
        Room.databaseBuilder(context, HoopsieDatabase::class.java, "hoopsie.db").build()

    @Provides
    fun projectDao(database: HoopsieDatabase): ProjectDao = database.projects()

    @Provides
    @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("game") }

    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Provides
    fun clock(): Clock = Clock.systemDefaultZone()

    @Provides
    fun sale(@ApplicationContext context: Context): Sale =
        if (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) Sale.Test else Sale.ComingSoon
}

@Module
@InstallIn(SingletonComponent::class)
interface RepositoryModule {
    @Binds
    @Singleton
    fun patterns(impl: AssetPatternRepository): PatternRepository

    @Binds
    @Singleton
    fun projects(impl: RoomProjectRepository): ProjectRepository

    @Binds
    @Singleton
    fun game(impl: DataStoreGameRepository): GameRepository

    @Binds
    @Singleton
    fun charts(impl: LocalChartStore): ChartStore
}
