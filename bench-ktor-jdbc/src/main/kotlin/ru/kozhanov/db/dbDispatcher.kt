package ru.kozhanov.db

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

object dbDispatcher {
    @Volatile private var _dispatcher: CoroutineDispatcher? = null
    @Volatile private var executor: ExecutorService? = null

    private val threadId = AtomicInteger(0)

    val dispatcher: CoroutineDispatcher
        get() = _dispatcher ?: error("DB dispatcher not initialized")

    fun initialize(threads: Int) {
        if (_dispatcher != null) return

        synchronized(this) {
            if (_dispatcher == null) {
                val pool = Executors.newFixedThreadPool(threads) { r ->
                    Thread(r, "ru.kozhanov.db-exec-${threadId.incrementAndGet()}").apply {
                        isDaemon = true
                    }
                }
                executor = pool
                _dispatcher = pool.asCoroutineDispatcher()
            }
        }
    }

    fun shutdown() {
        synchronized(this) {
            executor?.shutdown()
            executor = null
            _dispatcher = null
        }
    }
}


