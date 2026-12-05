package com.example

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.example.notifications.NotificationHelper
import com.example.notifications.RealtimeNotificationMonitor
import com.google.firebase.FirebaseApp

class TechSoporteApplication : Application(), Application.ActivityLifecycleCallbacks {
    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        NotificationHelper.ensureChannel(this)
        registerActivityLifecycleCallbacks(this)
        RealtimeNotificationMonitor.start(this)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        startedActivityCount++
        RealtimeNotificationMonitor.setAppInForeground(startedActivityCount > 0)
    }

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) {
        startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
        RealtimeNotificationMonitor.setAppInForeground(startedActivityCount > 0)
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}
