package org.fossifymigration.baizhu.gallery.tests

import org.fossifymigration.baizhu.gallery.helpers.HiddenAccessSession
import org.fossifymigration.baizhu.gallery.helpers.TemporaryHiddenAccess.ALL
import org.fossifymigration.baizhu.gallery.helpers.TemporaryHiddenAccess.HIDDEN_ONLY
import org.fossifymigration.baizhu.gallery.helpers.TemporaryHiddenAccess.NONE

private const val TIMEOUT = 300_000L

internal fun testHiddenAccessSession() {
    var now = 0L
    val session = HiddenAccessSession(TIMEOUT) { now }
    session.grant(HIDDEN_ONLY)
    check(session.current() == NONE) // no visible owner yet
    session.started() // album overview
    session.grant(HIDDEN_ONLY)
    session.started() // GIF list starts during an in-app transition
    session.stopped() // overview stops (show-all may destroy it)
    session.started() // GIF pager starts
    session.stopped() // GIF list stops
    now += TIMEOUT + 1
    check(session.current() == HIDDEN_ONLY) // neither old screen gets its own expiry
    session.started() // back to same GIF list
    session.stopped()
    check(session.current() == HIDDEN_ONLY)

    session.stopped() // Home, no visible activity
    now += TIMEOUT - 1
    session.started() // Recents just before expiry
    now += 10
    check(session.current() == HIDDEN_ONLY) // old background deadline cannot revoke it
    session.stopped()
    now += TIMEOUT
    session.grant(ALL) // a late callback cannot regrant while stopped
    session.started() // expires before resuming UI
    check(session.current() == NONE)

    session.grant(ALL)
    session.clear(hiddenOnly = true)
    check(session.current() == ALL) // user's separate Show hidden choice stays on
    session.clear()
    check(session.current() == NONE)
    session.grant(HIDDEN_ONLY)
    session.clear(hiddenOnly = true)
    check(session.current() == NONE)

    session.grant(HIDDEN_ONLY)
    session.stopped() // ordinary recreation without an overlap
    now += 50
    session.started()
    check(session.current() == HIDDEN_ONLY)
    session.stopped()
    now += TIMEOUT
    check(session.current() == NONE) // workers checking while in background also fail closed
    check(HiddenAccessSession(TIMEOUT) { now }.current() == NONE) // process restart
    println("PASS: in-app GIF navigation, same-process recreation, monotonic background expiry and grant isolation")
}
