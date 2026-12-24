package xyz.chevronten.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import xyz.chevronten.app.data.Api
import xyz.chevronten.app.notify.NotifyWorker
import java.util.concurrent.TimeUnit

class App : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        Api.init(this)
        val channel = NotificationChannel(NotifyWorker.CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = getString(R.string.channel_desc)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        // Checks for new notifications about every 15 minutes (the shortest Android allows) while signed in
        val work = PeriodicWorkRequestBuilder<NotifyWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("c10-notify", ExistingPeriodicWorkPolicy.KEEP, work)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this).crossfade(true).build()
}
