package com.carvolf.carvolfapp.shared.api

import io.ktor.client.engine.HttpClientEngine

/** What sends the requests: OkHttp on Android, the system's own on iOS. */
internal expect fun apiEngine(): HttpClientEngine
