package com.carvolf.carvolfapp.shared.api

import android.os.SystemClock
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.ConnectionPool
import java.io.IOException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal actual fun apiEngine(): HttpClientEngine = okHttpEngine(SystemClock::elapsedRealtime)

/**
 * OkHttp that doesn't reuse a connection left idle for longer than [IDLE_LIMIT_MS], as in the BMS app. Mobile networks
 * forget idle connections without telling the phone, so the first request after a pause would wait out the whole
 * timeout in a dead one. The pool's own timer stops while the phone sleeps, so the idle time is also checked before
 * each request on a [clock] that keeps counting. After a failed request the next one starts on a new connection too.
 */
internal fun okHttpEngine(clock: () -> Long): HttpClientEngine {
    val pool = ConnectionPool(MAX_IDLE_CONNECTIONS, IDLE_LIMIT_MS, TimeUnit.MILLISECONDS)
    val lastUsed = AtomicLong(clock())
    val suspect = AtomicBoolean(false)
    return OkHttp.create {
        config {
            connectionPool(pool)
            addInterceptor { chain ->
                val started = clock()
                val idle = started - lastUsed.getAndSet(started)
                if (suspect.getAndSet(false) || idle > IDLE_LIMIT_MS) pool.evictAll()
                try {
                    chain.proceed(chain.request())
                } catch (e: IOException) {
                    // A search replaced by the next letter is cancelled too: that says nothing about the connection,
                    // unless it had already waited a long time.
                    if (!chain.call().isCanceled() || clock() - started > SLOW_ANSWER_MS) suspect.set(true)
                    throw e
                } finally {
                    lastUsed.set(clock())
                }
            }
        }
    }
}

private const val IDLE_LIMIT_MS = 15_000L
private const val MAX_IDLE_CONNECTIONS = 5
private const val SLOW_ANSWER_MS = 5_000L
