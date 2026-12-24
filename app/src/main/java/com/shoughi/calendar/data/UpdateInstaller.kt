package com.shoughi.calendar.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * The last step of an update: the phone's own install screen, and a notice in the shade when there
 * is a newer version.
 *
 * Android always shows its own confirmation before anything is installed, and the first time it
 * asks him to allow installs from this app. Everything up to those two screens happens inside the
 * app; the browser is never in the way.
 */
object UpdateInstaller {

    const val CHANNEL_ID = "update"
    const val NOTIFICATION_ID = 4701

    /** True when Android still needs his permission for this app to hand over an APK. */
    fun needsInstallPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()

    /** The settings screen that turns that permission on, for the one app. */
    fun permissionIntent(context: Context): Intent = Intent(
        android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}")
    )

    /**
     * Hands the downloaded file to the installer.
     *
     * The file goes through this app's own provider rather than a file:// Uri: since Android 7 a
     * file path is refused outright, and the refusal looks like nothing happening at all.
     */
    fun install(context: Context, apk: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    /** The notice in the shade: a newer version is out, and tapping it opens the app's own window. */
    fun notify(context: Context, version: String, text: String, open: () -> Unit) {
        runCatching {
            val manager = NotificationManagerCompat.from(context)
            if (Build.VERSION.SDK_INT >= 26 && manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                        .setName("تحديث التطبيق")
                        .setDescription("إشعار عند وجود إصدار جديد")
                        .build()
                )
            }
            val intent = Intent(context, Class.forName("com.shoughi.calendar.MainActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pending = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(com.shoughi.calendar.R.drawable.ic_stat_calendar)
                .setContentTitle("إصدار جديد $version")
                .setContentText(text)
                .setAutoCancel(true)
                .setContentIntent(pending)
                .build()
            if (Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                manager.notify(NOTIFICATION_ID, notification)
            }
        }
        open()
    }
}
