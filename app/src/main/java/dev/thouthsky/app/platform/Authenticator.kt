package dev.thouthsky.app.platform

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume

/** Asks the phone owner to prove who they are (biometrics or the screen lock PIN). */
interface Authenticator {
    /** False when the phone has neither biometrics nor a screen lock set up. */
    fun canAuthenticate(): Boolean

    /** Shows the system prompt; true only when the owner was recognized (false on cancel or error). */
    suspend fun authenticate(title: String): Boolean
}

/** Used until an activity provides the real prompt: nothing can be unlocked. */
object NoAuthenticator : Authenticator {
    override fun canAuthenticate() = false
    override suspend fun authenticate(title: String) = false
}

/** [Authenticator] over BiometricPrompt, accepting strong biometrics or the device credential. */
class BiometricAuthenticator(activity: FragmentActivity) : Authenticator {
    private val activity = WeakReference(activity)

    override fun canAuthenticate(): Boolean {
        val context = activity.get() ?: return false
        return BiometricManager.from(context).canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS
    }

    override suspend fun authenticate(title: String): Boolean {
        val owner = activity.get() ?: return false
        return suspendCancellableCoroutine { continuation ->
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (continuation.isActive) continuation.resume(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (continuation.isActive) continuation.resume(false)
                }
                // onAuthenticationFailed is one rejected attempt; the prompt stays open for another.
            }
            val prompt = BiometricPrompt(owner, ContextCompat.getMainExecutor(owner), callback)
            prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(ALLOWED).build())
            continuation.invokeOnCancellation { prompt.cancelAuthentication() }
        }
    }

    private companion object {
        const val ALLOWED = BIOMETRIC_STRONG or DEVICE_CREDENTIAL
    }
}

/**
 * Locked notes opened in this session (in memory only). Everything locks again on [lockAll].
 * While a prompt from [guarding] is open the app going to the background does not lock (the PIN
 * screen covers the app); that lock is applied afterwards if the prompt fails.
 */
class LockSession {
    private val unlocked = mutableSetOf<String>()
    private var prompts = 0
    private var stoppedWhilePrompting = false

    /** True while a biometric/PIN prompt is open. */
    val isAuthenticating get() = prompts > 0

    fun unlock(fileName: String) {
        unlocked += fileName
    }

    fun isUnlocked(fileName: String) = fileName in unlocked

    /** A note unlocked under [from] stays unlocked under [to] (its title, and so its file name, changed). */
    fun renamed(from: String, to: String) {
        if (unlocked.remove(from)) unlocked += to
    }

    fun lockAll() {
        unlocked.clear()
    }

    /** Locks everything whenever [lifecycle] stops (for the process: the app went to the background). */
    fun lockAllOnStop(lifecycle: Lifecycle) {
        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event != Lifecycle.Event.ON_STOP) return@LifecycleEventObserver
                if (isAuthenticating) stoppedWhilePrompting = true else lockAll()
            },
        )
    }

    /** [authenticator] whose prompts mark this session as authenticating while they are open. */
    fun guarding(authenticator: Authenticator): Authenticator = object : Authenticator {
        override fun canAuthenticate() = authenticator.canAuthenticate()

        override suspend fun authenticate(title: String): Boolean {
            prompts++
            val ok = try {
                authenticator.authenticate(title)
            } finally {
                prompts--
            }
            if (!isAuthenticating && stoppedWhilePrompting) {
                stoppedWhilePrompting = false
                if (!ok) lockAll()
            }
            return ok
        }
    }
}
