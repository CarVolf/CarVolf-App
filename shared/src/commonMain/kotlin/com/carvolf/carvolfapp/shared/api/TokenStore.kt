package com.carvolf.carvolfapp.shared.api

/** Keeps the sign-in token between runs, encrypted. None of these throws: a token that can't be kept or read means signing in again. */
interface TokenStore {
    fun read(): String?
    fun save(token: String)
    fun clear()
}
