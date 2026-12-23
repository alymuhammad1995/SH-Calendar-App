package com.shoughi.calendar.google

import android.app.Activity
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.shoughi.calendar.BuildConfig

/**
 * Signing in to his own Google account, so the app can read and write his calendars.
 *
 * The app asks for one scope, the calendar itself, and nothing else. Google hands back a short-lived
 * access token plus the account's address; the token is kept in memory only, because a token in a
 * file is a token that outlives the reason it was given. When it expires the next sync asks again,
 * which the library does without a screen unless his consent has been withdrawn.
 *
 * The client id is never in the repository: it comes from the build, and an empty one means this
 * build simply has no sync rather than a broken button.
 */
object GoogleAuth {

    const val SCOPE = "https://www.googleapis.com/auth/calendar"

    sealed interface State {
        data object SignedOut : State
        data object Working : State
        data class SignedIn(val email: String, val token: String, val expiresAt: Long) : State
        data class Failed(val reason: String?) : State
    }

    var state by mutableStateOf<State>(State.SignedOut)
        private set

    val email: String? get() = (state as? State.SignedIn)?.email

    val configured: Boolean get() = BuildConfig.GOOGLE_CLIENT_ID.isNotBlank()

    /** A token still good for a few minutes, or null. */
    fun token(): String? {
        val signed = state as? State.SignedIn ?: return null
        return if (signed.expiresAt - System.currentTimeMillis() > 5 * 60_000) signed.token else null
    }

    fun signOut() {
        state = State.SignedOut
    }

    /**
     * Asks for the calendar scope. Google either answers straight away or hands back an intent the
     * caller has to show; [onNeedsResolution] is how that intent reaches a launcher in the screen.
     */
    fun signIn(activity: Activity, onNeedsResolution: (android.content.IntentSender) -> Unit) {
        if (!configured) {
            state = State.Failed("no client id in this build")
            return
        }
        state = State.Working
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope(SCOPE)))
            .build()
        Identity.getAuthorizationClient(activity)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    state = State.SignedOut
                    result.pendingIntent?.intentSender?.let(onNeedsResolution)
                } else {
                    accept(result)
                }
            }
            .addOnFailureListener { error -> state = State.Failed(reasonOf(error)) }
    }

    /** The answer from the consent screen, when Google asked for one. */
    fun completeResolution(activity: Activity, data: Intent?) {
        if (data == null) {
            state = State.SignedOut
            return
        }
        state = State.Working
        // This call answers straight away rather than through a Task, unlike the first request.
        runCatching { Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(data) }
            .onSuccess { result -> accept(result) }
            .onFailure { error -> state = State.Failed(reasonOf(error)) }
    }

    private fun accept(result: AuthorizationResult) {
        val token = result.accessToken ?: run {
            state = State.Failed("no token")
            return
        }
        val email = result.toGoogleSignInAccount()?.email ?: "Google"
        state = State.SignedIn(
            email = email,
            token = token,
            expiresAt = System.currentTimeMillis() + 55 * 60_000
        )
    }

    private fun reasonOf(error: Throwable): String =
        (error as? ApiException)?.statusMessage ?: error.message ?: error.javaClass.simpleName
}
