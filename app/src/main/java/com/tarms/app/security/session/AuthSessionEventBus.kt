package com.tarms.app.security.session

import com.tarms.app.core.common.TimeProvider
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central, lifecycle-safe authentication state for the app.
 *
 * One instance exists per process (Hilt `@Singleton`). Repositories report
 * *proven* session invalidation here; ViewModels observe it and drop sensitive
 * in-memory state; the activity observes it and shows the re-authentication gate.
 *
 * Deliberately **not** a token store: it never receives or exposes credentials.
 */
@Singleton
class AuthSessionEventBus @Inject constructor(
    private val timeProvider: TimeProvider,
) {

    sealed interface State {
        /** No invalidation has been signalled; normal authenticated operation. */
        data object Active : State

        /** A proven revocation/expiry/unauthorized response was observed. */
        data class Invalidated(
            val reason: String,
            val source: String,
            val epochMs: Long,
        ) : State
    }

    data class InvalidationEvent(
        val reason: String,
        val source: String,
        val epochMs: Long,
    )

    private val lock = Any()

    private val _state = MutableStateFlow<State>(State.Active)
    val state: StateFlow<State> = _state.asStateFlow()

    private val _events = MutableSharedFlow<InvalidationEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<InvalidationEvent> = _events.asSharedFlow()

    /**
     * Transitions to invalidated exactly once. Repeat calls while already
     * invalidated are ignored so concurrent failing requests cannot produce a
     * logout storm; the caller learns whether it was the winning transition.
     */
    fun invalidate(reason: String, source: String, epochMs: Long = timeProvider.nowEpochMs()): Boolean {
        val safeReason = reason.ifBlank { "This session is no longer authorized." }
        val winning = synchronized(lock) {
            if (_state.value is State.Invalidated) return@synchronized false
            _state.value = State.Invalidated(safeReason, source, epochMs)
            true
        }
        if (winning) {
            _events.tryEmit(InvalidationEvent(safeReason, source, epochMs))
        }
        return winning
    }

    /**
     * Called after a fresh pairing/session has been authorized by the backend.
     * Clears a previous invalidation so new screens can load; it never restores
     * credentials by itself.
     */
    fun markAuthenticated(source: String) {
        synchronized(lock) {
            if (_state.value is State.Invalidated) {
                _state.value = State.Active
            }
        }
    }

    fun isInvalidated(): Boolean = _state.value is State.Invalidated
}

/**
 * Classifies backend failures. Only HTTP 401/403 carrying a session/token error
 * code counts as invalidation — I/O failures, 5xx and validation errors must not
 * log the owner out.
 */
object AuthFailureClassifier {

    private val SESSION_INVALIDATING_CODES = setOf(
        "AUTH_MISSING",
        "INVALID_TOKEN",
        "UNAUTHORIZED",
        "TOKEN_EXPIRED_OR_REVOKED",
        "TOKEN_REVOKED_OR_UNAUTHORIZED",
        "SESSION_INVALID",
        "SESSION_EXPIRED",
        "SESSION_REVOKED_OR_EXPIRED",
        "SESSION_STALE_OR_REVOKED",
    )

    private val NON_AUTHORIZATION_CODES = setOf(
        // Device identity/signature problems are rejected requests, not a revoked session.
        "DEVICE_IDENTITY_MISMATCH",
        "INVALID_DEVICE_SIGNATURE",
        "PAIRING_INVALID",
        "PAIRING_CODE_REPLAY",
        "PAIRING_CODE_EXPIRED",
        "OWNER_APPROVAL_REQUIRED",
        "POLICY_DENIED",
        "CROSS_DEVICE_FORBIDDEN",
        "COMMAND_NOT_ALLOWLISTED",
    )

    fun isSessionInvalidating(httpCode: Int, errorCode: String): Boolean {
        if (httpCode != 401 && httpCode != 403) return false
        val code = errorCode.trim().uppercase()
        if (code in NON_AUTHORIZATION_CODES) return false
        return code in SESSION_INVALIDATING_CODES
    }
}
