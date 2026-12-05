package app.vibeyfin.app.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** The two things the scheduler asks of WorkManager, so it can be checked without one. */
interface UniqueWork {
    fun enqueue(name: String, policy: ExistingPeriodicWorkPolicy, request: PeriodicWorkRequest)

    fun cancel(name: String)
}

private class WorkManagerUniqueWork(private val workManager: WorkManager) : UniqueWork {
    override fun enqueue(name: String, policy: ExistingPeriodicWorkPolicy, request: PeriodicWorkRequest) {
        workManager.enqueueUniquePeriodicWork(name, policy, request)
    }

    override fun cancel(name: String) {
        workManager.cancelUniqueWork(name)
    }
}

/** Runs [NewTitlesWorker] every few hours while any profile gets notifications, and stops it when none does. */
object NewTitlesScheduler {
    const val WORK_NAME = "new-titles"

    fun apply(context: Context, hours: Int?): Unit = apply(WorkManagerUniqueWork(WorkManager.getInstance(context)), hours)

    /** Runs the work every [hours]; null (no profile gets notifications) stops it. */
    fun apply(work: UniqueWork, hours: Int?) {
        // UPDATE: work already queued keeps its timer (re-applying at every start does not reset it), and a changed
        // interval or constraint still reaches installs that have the work.
        if (hours != null) work.enqueue(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request(hours)) else work.cancel(WORK_NAME)
    }

    /**
     * Applies [checkHours] (how often the profiles that get notifications ask to check; null when none does) for as long as [scope]
     * lives: at app start, and whenever a toggle, an interval, a sign-out, an expired session or a removed profile changes it.
     */
    fun follow(context: Context, checkHours: Flow<Int?>, scope: CoroutineScope) {
        val appContext = context.applicationContext

        scope.launch { changes(checkHours).collect { apply(appContext, it) } }
    }

    /** The interval to run at, each time it changes. */
    fun changes(checkHours: Flow<Int?>): Flow<Int?> = checkHours.distinctUntilChanged()

    fun request(hours: Int): PeriodicWorkRequest = PeriodicWorkRequestBuilder<NewTitlesWorker>(hours.toLong(), TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
        .build()
}
