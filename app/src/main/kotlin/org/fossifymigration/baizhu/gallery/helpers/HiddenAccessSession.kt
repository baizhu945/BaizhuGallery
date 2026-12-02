package org.fossifymigration.baizhu.gallery.helpers

internal enum class TemporaryHiddenAccess { NONE, HIDDEN_ONLY, ALL }

/** Temporary authorization belongs to the running Gallery process, not a screen or saved preference. */
internal class HiddenAccessSession(private val timeoutMs: Long, private val elapsedTime: () -> Long) {
    private var startedActivities = 0
    private var backgroundSince: Long? = null
    private var access = TemporaryHiddenAccess.NONE

    @Synchronized
    fun started() {
        expireIfNeeded()
        startedActivities++
        backgroundSince = null
    }

    @Synchronized
    fun stopped() {
        if (startedActivities > 0 && --startedActivities == 0) backgroundSince = elapsedTime()
    }

    @Synchronized
    fun current(): TemporaryHiddenAccess {
        expireIfNeeded()
        return access
    }

    @Synchronized
    fun grant(access: TemporaryHiddenAccess) {
        // An authentication result delivered to a stopped window must not extend a session.
        if (startedActivities > 0) this.access = access
    }

    @Synchronized
    fun clear(hiddenOnly: Boolean = false) {
        if (!hiddenOnly || access == TemporaryHiddenAccess.HIDDEN_ONLY) access = TemporaryHiddenAccess.NONE
    }

    private fun expireIfNeeded() {
        val since = backgroundSince ?: return
        if (elapsedTime() - since >= timeoutMs) access = TemporaryHiddenAccess.NONE
    }
}
