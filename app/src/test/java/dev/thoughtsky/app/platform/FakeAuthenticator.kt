package dev.thoughtsky.app.platform

import kotlinx.coroutines.CompletableDeferred

/** Test [Authenticator]: [available] says if the phone has a credential, [succeeds] decides each prompt. */
class FakeAuthenticator(var available: Boolean = true, var succeeds: Boolean = true) : Authenticator {
    /** Titles of every prompt shown, in order. */
    val prompts = mutableListOf<String>()

    /** When true, each prompt stays open until [finish] (e.g. to send the app to the background meanwhile). */
    var hold = false
    private var pending: CompletableDeferred<Boolean>? = null

    /** Closes the prompt left open by [hold] with [result]. */
    fun finish(result: Boolean) {
        checkNotNull(pending) { "no prompt open" }.complete(result)
        pending = null
    }

    override fun canAuthenticate() = available

    override suspend fun authenticate(title: String): Boolean {
        prompts += title
        if (hold) return CompletableDeferred<Boolean>().also { pending = it }.await()
        return available && succeeds
    }
}
