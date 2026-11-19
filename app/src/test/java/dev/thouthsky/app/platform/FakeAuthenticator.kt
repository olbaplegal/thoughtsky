package dev.thouthsky.app.platform

/** Test [Authenticator]: [available] says if the phone has a credential, [succeeds] decides each prompt. */
class FakeAuthenticator(var available: Boolean = true, var succeeds: Boolean = true) : Authenticator {
    /** Titles of every prompt shown, in order. */
    val prompts = mutableListOf<String>()

    override fun canAuthenticate() = available

    override suspend fun authenticate(title: String): Boolean {
        prompts += title
        return available && succeeds
    }
}
