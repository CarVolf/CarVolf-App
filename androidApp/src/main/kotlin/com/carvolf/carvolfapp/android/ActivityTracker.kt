package com.carvolf.carvolfapp.android

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference

/** The activity in front, for prompts that must open over one. Weak, so a finished activity can be collected. */
class ActivityTracker : Application.ActivityLifecycleCallbacks {
    private var current = WeakReference<Activity>(null)

    fun get(): Activity? = current.get()?.takeUnless { it.isFinishing || it.isDestroyed }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) { current = WeakReference(activity) }
    override fun onActivityResumed(activity: Activity) { current = WeakReference(activity) }
    override fun onActivityDestroyed(activity: Activity) { if (current.get() === activity) current = WeakReference(null) }
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
}
