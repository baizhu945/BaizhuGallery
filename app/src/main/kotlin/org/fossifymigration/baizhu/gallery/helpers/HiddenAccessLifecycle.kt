package org.fossifymigration.baizhu.gallery.helpers

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.SystemClock

internal val hiddenAccessSession = HiddenAccessSession(SHOW_TEMP_HIDDEN_DURATION, SystemClock::elapsedRealtime)

internal object HiddenAccessLifecycle : Application.ActivityLifecycleCallbacks {
    override fun onActivityStarted(activity: Activity) = hiddenAccessSession.started()
    override fun onActivityStopped(activity: Activity) = hiddenAccessSession.stopped()
    override fun onActivityCreated(activity: Activity, state: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
