package com.nhom9.medminder.lan

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.work.*
import com.nhom9.medminder.MedMinderApp
import kotlinx.coroutines.*
import java.util.concurrent.TimeUnit

class LanSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = try {
        LanApi.sync(applicationContext as MedMinderApp)
        Result.success()
    } catch (cancel: CancellationException) { throw cancel
    } catch (error: Exception) {
        if (error is LanException && error.status == 401) Result.failure() else Result.retry()
    }
}

/** Five-second foreground sync; background WorkManager follows Android's scheduling limits. */
object LanSync {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    fun install(app: MedMinderApp) {
        val work=PeriodicWorkRequestBuilder<LanSyncWorker>(15,TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(app).enqueueUniquePeriodicWork("medminder_lan_sync",ExistingPeriodicWorkPolicy.KEEP,work)
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            private var count=0
            private var job: Job?=null
            override fun onActivityStarted(activity: Activity) {
                count++
                if (count==1) job=scope.launch {
                    while (isActive) {
                        try { LanApi.sync(app) } catch (cancel: CancellationException) { throw cancel
                        } catch (_: Exception) { /* Room retains the data; retry at the next cycle. */ }
                        delay(5000)
                    }
                }
            }
            override fun onActivityStopped(activity: Activity) { count--; if (count==0) { job?.cancel(); job=null } }
            override fun onActivityCreated(a: Activity,b: Bundle?) {}
            override fun onActivityResumed(a: Activity) {}
            override fun onActivityPaused(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity,b: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }
}
