package com.hoopsie.app.data.pattern

import android.content.Context
import com.hoopsie.app.di.IoDispatcher
import com.hoopsie.app.domain.PatternRepository
import com.hoopsie.app.domain.model.Catalog
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads the patterns that ship with the app, once. */
@Singleton
class AssetPatternRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val io: CoroutineDispatcher,
) : PatternRepository {
    private val mutex = Mutex()
    private var cached: Catalog? = null

    override suspend fun catalog(): Catalog = cached ?: mutex.withLock {
        cached ?: withContext(io) {
            context.assets.open("patterns.json").bufferedReader().use { CatalogParser.parse(it.readText()) }
        }.also { cached = it }
    }
}
