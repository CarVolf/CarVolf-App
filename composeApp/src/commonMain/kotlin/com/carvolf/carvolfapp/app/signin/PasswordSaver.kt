package com.carvolf.carvolfapp.app.signin

/** The phone's own password manager. The app never stores a password itself. */
interface PasswordSaver {
    /** Asks the customer whether the phone should save it, and returns once they answered. Never throws. */
    suspend fun offer(email: String, password: String)
}

/** For iOS, until it has one, and tests. */
object NoPasswordSaver : PasswordSaver {
    override suspend fun offer(email: String, password: String) = Unit
}
