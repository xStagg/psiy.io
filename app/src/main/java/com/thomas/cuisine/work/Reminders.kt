package com.thomas.cuisine.work

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.app.Notification
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.OneTimeWorkRequestBuilder
import com.thomas.cuisine.MainActivity
import com.thomas.cuisine.data.AppDatabase
import com.thomas.cuisine.data.Units
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

object Reminders {
    private const val WORK_NAME = "daily_reminder"

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        var next = now.with(LocalTime.of(18, 0))
        if (!next.isAfter(now)) next = next.plusDays(1)
        val delay = Duration.between(now, next).toMinutes()
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun testNow(context: Context) {
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<DailyReminderWorker>().build())
    }
}

class DailyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val dao = AppDatabase.get(applicationContext).dao()
        val recipes = dao.recipesOnce()
        val ingredients = dao.allIngredientsOnce()
        val products = dao.productsOnce().associateBy { it.id }
        val fridge = dao.fridgeOnce().associateBy { it.produitId }
        val today = LocalDate.now()

        val cookable = recipes.count { r ->
            ingredients.filter { it.recipeId == r.id && it.produitId != null && !it.aVerifierMaison }.all { i ->
                val p = products[i.produitId]
                val f = fridge[i.produitId]
                p != null && f != null && Units.same(i.unite, p.condUnite) &&
                    Units.same(f.unite, p.condUnite) && f.quantite + 1e-6 >= i.quantite
            }
        }

        val (title, text) = when {
            today.dayOfWeek == DayOfWeek.SUNDAY -> {
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
                val logs = dao.logsOnce().filter { it.epochDay >= weekStart }
                val cooked = logs.count { it.type == "COOKED" }
                val kcal = logs.filter { it.type == "EATEN" }.sumOf { it.kcal }
                "Récap de la semaine" to "$cooked plat(s) cuisiné(s), $kcal kcal enregistrées."
            }
            recipes.isNotEmpty() && cookable <= 1 ->
                "Courses" to "Il reste peu de plats réalisables avec ton frigo : prépare ta liste de courses."
            else -> "Ce soir" to "Un plat à cuisiner ? Ouvre l'app pour choisir."
        }
        notify(title, text)
        return Result.success()
    }

    private fun notify(title: String, text: String) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(NotificationChannel("cuisine", "Rappels cuisine", NotificationManager.IMPORTANCE_DEFAULT))
        val intent = PendingIntent.getActivity(
            applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = Notification.Builder(applicationContext, "cuisine")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .build()
        nm.notify(1, notification)
    }
}
