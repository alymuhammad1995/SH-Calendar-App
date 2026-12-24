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

    private const val PREFS = "sh-calendar-settings"
    private const val KEY_EMAIL = "google_account_email"

    /**
     * The account he connected, remembered across launches.
     *
     * The token cannot be kept, but the fact that he connected an account can, and it has to be: the
     * state lived only in memory, so the app forgot the account the moment it was closed and the row
     * went back to "not connected" with the address gone. What is stored is the address alone; the
     * token is asked for again when something needs it.
     */
    fun restore(context: android.content.Context) {
        if (!configured) return
        val email = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            .getString(KEY_EMAIL, null)
        if (!email.isNullOrBlank()) state = State.SignedIn(email, "", 0L)
    }

    /**
     * Asks Google for a token without showing anything, for the case where the account is remembered
     * and consent already exists. A consent screen that turns out to be needed is dropped rather than
     * opened behind his back: the row still says which account is connected, and the sync he asks for
     * will ask him properly.
     */
    fun refreshSilently(activity: Activity) {
        val signed = state as? State.SignedIn ?: return
        if (token() != null) return
        val request = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(SCOPE))).build()
        runCatching {
            Identity.getAuthorizationClient(activity).authorize(request)
                .addOnSuccessListener { result -> if (!result.hasResolution()) accept(result) }
        }
    }

    val configured: Boolean get() = BuildConfig.GOOGLE_CLIENT_ID.isNotBlank()

    /** A token still good for a few minutes, or null. */
    fun token(): String? {
        val signed = state as? State.SignedIn ?: return null
        return if (signed.expiresAt - System.currentTimeMillis() > 5 * 60_000) signed.token else null
    }

    fun signOut(context: android.content.Context? = null) {
        state = State.SignedOut
        context?.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            ?.edit()?.remove(KEY_EMAIL)?.apply()
    }

    /**
     * Asks for the calendar scope. Google either answers straight away or hands back an intent the
     * caller has to show; [onNeedsResolution] is how that intent reaches a launcher in the screen.
     */
    fun signIn(activity: Activity, onNeedsResolution: (android.content.IntentSender) -> Unit) {
        appContext = activity.applicationContext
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

    private var appContext: android.content.Context? = null

    /** Remembers the address of the account that just connected, so a restart still knows it. */
    private fun remember(email: String) {
        appContext?.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE)
            ?.edit()?.putString(KEY_EMAIL, email)?.apply()
    }

    private fun accept(result: AuthorizationResult) {
        val token = result.accessToken ?: run {
            state = State.Failed("no token")
            return
        }
        val email = result.toGoogleSignInAccount()?.email ?: "Google"
        remember(email)
        state = State.SignedIn(
            email = email,
            token = token,
            expiresAt = System.currentTimeMillis() + 55 * 60_000
        )
    }

    private fun reasonOf(error: Throwable): String =
        (error as? ApiException)?.statusMessage ?: error.message ?: error.javaClass.simpleName
}
