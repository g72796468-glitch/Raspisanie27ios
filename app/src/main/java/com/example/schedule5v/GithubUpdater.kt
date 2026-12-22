package com.example.schedule5v

import android.app.AlertDialog
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

object GithubUpdater {
    private const val RELEASE_API = "https://api.github.com/repos/g72796468-glitch/Raspisanie27ios/releases/tags/5v-latest"
    private const val ACTION_INSTALL_STATUS = "com.example.schedule5v.INSTALL_STATUS"
    private val executor = Executors.newSingleThreadExecutor()

    fun checkForUpdates(context: Context) {
        Toast.makeText(context, "Проверяю GitHub Releases…", Toast.LENGTH_SHORT).show()
        executor.execute {
            try {
                val connection = (URL(RELEASE_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 15000
                    readTimeout = 20000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Schedule5V-Android-Updater")
                }
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                connection.disconnect()
                val release = JSONObject(response)
                val tag = release.optString("tag_name")
                val assets = release.optJSONArray("assets")
                val apkAssets = mutableListOf<Pair<String, String>>()
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name")
                        val url = asset.optString("browser_download_url")
                        if (name.endsWith(".apk", ignoreCase = true) && url.startsWith("https://")) {
                            apkAssets.add(name to url)
                        }
                    }
                }
                // Prefer a release APK when a release contains both debug and release builds.
                val selectedAsset = apkAssets.firstOrNull { it.first.contains("release", ignoreCase = true) }
                    ?: apkAssets.firstOrNull { it.first.equals("app-release.apk", ignoreCase = true) }
                    ?: apkAssets.firstOrNull()
                val apkName = selectedAsset?.first
                val apkUrl = selectedAsset?.second
                val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
                val current = packageInfo.versionName.orEmpty()
                val currentCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    packageInfo.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    packageInfo.versionCode.toLong()
                }
                val releaseBody = release.optString("body")
                val availableCode = Regex("(?im)^Version code:\\s*(\\d+)\\s*$")
                    .find(releaseBody)?.groupValues?.get(1)?.toLongOrNull()
                val availableName = Regex("(?im)^Version name:\\s*(\\S+)\\s*$")
                    .find(releaseBody)?.groupValues?.get(1)
                val available = availableName ?: tag.removePrefix("v").removePrefix("V")
                val newer = if (availableCode != null) availableCode > currentCode
                    else compareVersions(available, current) > 0
                android.os.Handler(context.mainLooper).post {
                    if (apkUrl.isNullOrBlank()) {
                        Toast.makeText(context, "В последнем релизе пока нет APK-файла", Toast.LENGTH_LONG).show()
                    } else if (!newer) {
                        Toast.makeText(context, "Установлена последняя версия · $current ($currentCode)", Toast.LENGTH_LONG).show()
                    } else {
                        AlertDialog.Builder(context)
                            .setTitle("Доступно обновление $available")
                            .setMessage(releaseBody.lineSequence().filterNot { it.startsWith("Version code:", true) || it.startsWith("Version name:", true) }.joinToString("\n").trim().ifBlank { "Новая версия Schedule 5V готова." })
                            .setNegativeButton("Позже", null)
                            .setPositiveButton("Скачать и установить") { _, _ ->
                                downloadAndInstall(context, apkUrl!!, apkName ?: "schedule5v.apk")
                            }
                            .show()
                    }
                }
            } catch (error: Exception) {
                android.os.Handler(context.mainLooper).post {
                    Toast.makeText(context, "Не удалось проверить обновления: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun compareVersions(first: String, second: String): Int {
        val a = first.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
        val b = second.split(".", "-", "+").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left.compareTo(right)
        }
        return 0
    }

    private fun downloadAndInstall(context: Context, downloadUrl: String, fileName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settingsIntent)
            Toast.makeText(context, "Разреши установку приложений для Schedule 5V, затем нажми «Проверить обновления» ещё раз.", Toast.LENGTH_LONG).show()
            return
        }
        Toast.makeText(context, "Скачиваю обновление…", Toast.LENGTH_LONG).show()
        executor.execute {
            var sessionId = -1
            try {
                val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 60000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Schedule5V-Android-Updater")
                }
                val apk = File(context.cacheDir, fileName.replace(Regex("[^A-Za-z0-9._-]"), "_"))
                connection.inputStream.use { input ->
                    FileOutputStream(apk).use { output -> input.copyTo(output) }
                }
                connection.disconnect()

                val installer = context.packageManager.packageInstaller
                val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
                sessionId = installer.createSession(params)
                installer.openSession(sessionId).use { session ->
                    apk.inputStream().use { input ->
                        session.openWrite("base.apk", 0, apk.length()).use { output ->
                            input.copyTo(output)
                            session.fsync(output)
                        }
                    }
                    val installIntent = Intent(context, InstallStatusReceiver::class.java).setAction(ACTION_INSTALL_STATUS)
                    val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0)
                    val pending = PendingIntent.getBroadcast(context, sessionId, installIntent, flags)
                    session.commit(pending.intentSender)
                }
                android.os.Handler(context.mainLooper).post {
                    Toast.makeText(context, "Загрузка завершена. Подтверди установку Android.", Toast.LENGTH_LONG).show()
                }
            } catch (error: Exception) {
                if (sessionId >= 0) {
                    try { context.packageManager.packageInstaller.abandonSession(sessionId) } catch (_: Exception) { }
                }
                android.os.Handler(context.mainLooper).post {
                    Toast.makeText(context, "Не удалось установить обновление: ${error.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    internal fun installAction(): String = ACTION_INSTALL_STATUS
}

class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != GithubUpdater.installAction()) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirmation != null) {
                    confirmation.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirmation)
                }
            }
            PackageInstaller.STATUS_SUCCESS ->
                Toast.makeText(context, "Schedule 5V обновлено!", Toast.LENGTH_LONG).show()
            else -> {
                val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                Toast.makeText(context, "Ошибка установки: $message", Toast.LENGTH_LONG).show()
            }
        }
    }
}
