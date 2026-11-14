package com.example.intapp.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.intapp.MainActivity
import com.example.intapp.data.local.AppDatabase
import com.example.intapp.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val UNIQUE_POLL = "int-chat-announcement-notifications"
private const val UNIQUE_BASELINE = "int-chat-announcement-notification-baseline"
private const val PREFS = "int_notification_cursors"
private const val CHAT_PREFS = "int_chat_preferences"

fun chatMutePreferenceKey(className: String) = "muted:${className.trim().lowercase()}"

fun scheduleChatAnnouncementNotifications(context: Context) {
    val manager = WorkManager.getInstance(context.applicationContext)
    val baseline = OneTimeWorkRequestBuilder<ChatAnnouncementNotificationWorker>()
        .setInputData(workDataOf("baselineOnly" to true))
        .build()
    manager.enqueueUniqueWork(UNIQUE_BASELINE, ExistingWorkPolicy.KEEP, baseline)
    val periodic = PeriodicWorkRequestBuilder<ChatAnnouncementNotificationWorker>(15, TimeUnit.MINUTES)
        .build()
    manager.enqueueUniquePeriodicWork(UNIQUE_POLL, ExistingPeriodicWorkPolicy.KEEP, periodic)
}

fun cancelChatAnnouncementNotifications(context: Context) {
    WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_POLL)
    WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_BASELINE)
}

class ChatAnnouncementNotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val app = applicationContext
        val user = runCatching { AppDatabase.getInstance(app).userDao().getCurrentUserSync() }.getOrNull()
            ?: return@withContext Result.success()
        RetrofitClient.initialize(app)
        val api = RetrofitClient.apiService
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val baselineOnly = inputData.getBoolean("baselineOnly", false)

        var requestFailed = false
        val chat = user.className?.takeIf(String::isNotBlank)?.let { className ->
            runCatching {
                val response = api.getChatMessages(className)
                check(response.isSuccessful) { "Chat API returned ${response.code()}" }
                response.body()?.messages ?: error("Chat response was empty")
            }.onFailure { requestFailed = true }.getOrDefault(emptyList())
        }.orEmpty()
        val announcements = runCatching {
            val response = api.getDashboardItems("announcements")
            check(response.isSuccessful) { "Announcements API returned ${response.code()}" }
            response.body()?.data ?: error("Announcement response was empty")
        }.onFailure { requestFailed = true }.getOrDefault(emptyList())
        if (requestFailed) return@withContext Result.retry()

        val chatKey = "lastChat:${user.id}:${user.className.orEmpty()}"
        val announcementsKey = "lastAnnouncement:${user.id}"
        val latestChatId = chat.maxOfOrNull { it.id } ?: 0L
        val latestAnnouncementId = announcements.mapNotNull { it.idAsString().toLongOrNull() }.maxOrNull() ?: 0L
        if (!prefs.contains(chatKey) || !prefs.contains(announcementsKey) || baselineOnly) {
            prefs.edit().putLong(chatKey, latestChatId).putLong(announcementsKey, latestAnnouncementId).apply()
            return@withContext Result.success()
        }

        val previousChatId = prefs.getLong(chatKey, 0L)
        val previousAnnouncementId = prefs.getLong(announcementsKey, 0L)
        val muted = user.className?.let {
            app.getSharedPreferences(CHAT_PREFS, Context.MODE_PRIVATE).getBoolean(chatMutePreferenceKey(it), false)
        } ?: false
        val freshMessages = chat.filter { it.id > previousChatId && it.senderId != user.id }.takeLast(3)
        if (!muted) freshMessages.forEach { message ->
            postNotification(
                id = "chat:${message.id}".hashCode(),
                channel = "int_group_chat",
                title = "${message.senderName} · ${user.className.orEmpty()}",
                text = message.message.takeIf(String::isNotBlank)
                    ?: when (message.attachmentType) { "image" -> "Sent a photo"; "pdf" -> "Sent a PDF"; else -> "Sent an attachment" }
            )
        }

        val studentTarget = user.className.orEmpty().trim().lowercase()
        val freshAnnouncements = announcements.filter { item ->
            val id = item.idAsString().toLongOrNull() ?: return@filter false
            val target = item.target.orEmpty().trim().lowercase()
            id > previousAnnouncementId && (user.role.lowercase() != "student" || target.isBlank() || target in listOf("all", "everyone", "all students", "students", "student") || target == studentTarget)
        }.takeLast(3)
        freshAnnouncements.forEach { item ->
            postNotification(
                id = "announcement:${item.idAsString()}".hashCode(),
                channel = "int_announcements",
                title = item.title.orEmpty().ifBlank { "New announcement" },
                text = item.content.orEmpty().take(180)
            )
        }
        prefs.edit().putLong(chatKey, maxOf(previousChatId, latestChatId))
            .putLong(announcementsKey, maxOf(previousAnnouncementId, latestAnnouncementId)).apply()
        Result.success()
    }

    private fun postNotification(id: Int, channel: String, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = if (channel == "int_group_chat") "Group chat" else "Announcements"
            manager.createNotificationChannel(NotificationChannel(channel, name, NotificationManager.IMPORTANCE_DEFAULT))
        }
        val openApp = PendingIntent.getActivity(
            applicationContext,
            id,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(applicationContext).notify(id, notification) }
    }
}
