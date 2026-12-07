package com.vikram.expressiveisland.ui.screen

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.SystemClock
import android.net.Uri
import android.provider.Settings
import android.widget.ImageView
import androidx.core.content.FileProvider
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vikram.expressiveisland.BuildConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

private const val UPDATE_API = "https://api.github.com/repos/hustlewithvikram/expressive-island"
private const val DEBUG_RELEASE_TAG = "expressive-island-debug-latest-build"
private data class UpdateInfo(val version:String,val notes:String,val runNumber:String,val runId:String,val commit:String,val branch:String,val apkUrl:String,val channel:String)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppUpdatesScreen(contentPadding: PaddingValues) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDebug = BuildConfig.DEBUG
    val channel = if (isDebug) "Development" else "Production"
    val installedVersion = remember { runCatching { context.packageManager.getPackageInfo(context.packageName,0).versionName ?: "Unknown" }.getOrDefault("Unknown") }
    val installedCommit = BuildConfig.BUILD_COMMIT
    val installedRunId = BuildConfig.BUILD_RUN_ID
    val installedRunNumber = BuildConfig.BUILD_RUN_NUMBER
    val installedBranch = BuildConfig.BUILD_BRANCH
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(GithubUpdateTransfer.state.value.running) }
    var progress by remember { mutableStateOf(GithubUpdateTransfer.state.value.progress) }
    var downloadSpeed by remember { mutableStateOf(GithubUpdateTransfer.state.value.speedBytesPerSecond) }
    var downloadedBytes by remember { mutableLongStateOf(GithubUpdateTransfer.state.value.downloadedBytes) }
    var totalBytes by remember { mutableLongStateOf(GithubUpdateTransfer.state.value.totalBytes) }
    var transferPaused by remember { mutableStateOf(GithubUpdateTransfer.state.value.paused) }
    var downloadId by remember { mutableLongStateOf(-1L) }
    var latest by remember { mutableStateOf<UpdateInfo?>(null) }
    var downloadedUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var apk by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var installDialog by remember { mutableStateOf(false) }
    var discardDialog by remember { mutableStateOf(false) }
    var cancelDialog by remember { mutableStateOf(false) }

    fun checkUpdates() {
        if (checking || downloading) return
        checking = true; error = null
        scope.launch {
            try {
                latest = withContext(Dispatchers.IO) { fetchUpdate(isDebug) }
                val latestInfo = latest
                if (latestInfo?.apkUrl.isNullOrBlank()) error = "No APK is attached to the latest $channel build."
                else if (latestInfo != null && (if (isDebug) isSameBuild(latestInfo, installedRunId, installedCommit) else compareVersions(latestInfo.version, installedVersion) <= 0)) error = "You are already running the latest $channel version (${latestInfo.version})."
                else if (apk != null && latestInfo != null && downloadedUpdate != null && isSameBuild(latestInfo, downloadedUpdate!!.runId, downloadedUpdate!!.commit)) error = "The latest update is downloaded and ready to install."
                else if (apk != null) error = "A newer build is available. Download it to replace the saved APK."
            } catch (e: Exception) {
                error = when {
                    e is SecurityException || e.message?.contains("permission",true)==true ->
                        "Network access failed. Check app settings and allow network access if restricted."
                    else -> e.message ?: "Could not check for updates. Check your connection."
                }
            } finally { checking = false }
        }
    }
    fun startDownload() {
        val info = latest ?: return
        if (info.apkUrl.isBlank() || downloading) return
        val target = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
        target.parentFile?.mkdirs()
        downloading = true
        downloadId = -2L // Reserved marker for the app-managed parallel GitHub transfer.
        progress = 0f
        downloadSpeed = 0L
        downloadedBytes = 0L
        totalBytes = 0L
        transferPaused = false
        error = null
        val prefs = context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
        val previousDownloadId = prefs.getLong("download_id", -1L)
        if (previousDownloadId >= 0L) {
            runCatching {
                (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(previousDownloadId)
            }
        }
        target.delete()
        prefs.edit()
            .putBoolean("install_prompt_dismissed", false)
            .putLong("download_id", -2L)
            .putString("download_url", info.apkUrl)
            .putString("download_version", info.version)
            .putString("download_notes", info.notes)
            .putString("download_run_number", info.runNumber)
            .putString("download_run_id", info.runId)
            .putString("download_commit", info.commit)
            .putString("download_branch", info.branch)
            .putString("download_channel", info.channel)
            .putString("installed_version_at_download", installedVersion)
            .putBoolean("download_complete", false)
            .apply()

        GithubUpdateTransfer.start(
            url = info.apkUrl,
            target = target,
            onComplete = {
                apk = target
                downloadedUpdate = info
                progress = 1f
                downloading = false
                downloadSpeed = 0L
                prefs.edit()
                    .putBoolean("download_complete", true)
                    .putBoolean("install_prompt_dismissed", false)
                    .apply()
                installDialog = true
            },
            onFailure = { message ->
                downloading = false
                downloadId = -1L
                target.delete()
                File(target.parentFile, "expressive-island-update.apk.parts").deleteRecursively()
                prefs.edit().remove("download_id").putBoolean("download_complete", false).apply()
                error = "Could not download the update: $message"
            },
        )
    }
    fun discardDownloadedApk() {
        GithubUpdateTransfer.cancel()
        val prefs = context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
        val id = prefs.getLong("download_id", -1L)
        if (id >= 0L) runCatching { (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id) }
        val target = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
        apk?.delete()
        target.delete()
        File(target.parentFile, "expressive-island-update.apk.parts").deleteRecursively()
        prefs.edit().clear().apply()
        downloadId = -1L; downloading = false; downloadSpeed = 0L
        apk = null; downloadedUpdate = null; installDialog = false; error = null
    }
    fun openSettings() {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:${context.packageName}")))
    }
    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val savedId = prefs.getLong("download_id", -1L)
        val savedInstalledVersion = prefs.getString("installed_version_at_download", null)
        if (savedInstalledVersion != null && savedInstalledVersion != installedVersion) {
            File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk").delete()
            prefs.edit().clear().apply()
        } else if (savedId == -2L) {
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
            if (GithubUpdateTransfer.state.value.running) {
                downloading = true
            } else if (prefs.getBoolean("download_complete", false) && file.exists() && file.length() > 0L) {
                downloadId = -2L
                apk = file
                downloadedUpdate = savedUpdateInfo(prefs, channel)
                progress = 1f
            } else {
                // An app-managed transfer cannot survive process death; discard incomplete parts safely.
                file.delete()
                File(file.parentFile, "expressive-island-update.apk.parts").deleteRecursively()
                prefs.edit().clear().apply()
            }
        } else if (savedId >= 0L) {
            downloadId = savedId
            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
            manager.query(DownloadManager.Query().setFilterById(savedId)).use { cursor ->
                if (cursor != null && cursor.moveToFirst()) {
                    when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                        DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> downloading = true
                        DownloadManager.STATUS_SUCCESSFUL -> if (file.exists() && file.length() > 0L) {
                            apk = file
                            downloadedUpdate = savedUpdateInfo(prefs, channel)
                            progress = 1f
                        } else error = "Download finished but the APK file is missing. Download it again."
                        DownloadManager.STATUS_FAILED -> {
                            error = "Download failed (code ${cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))}). Try again on a stable connection."
                            prefs.edit().remove("download_id").apply()
                        }
                    }
                }
            }
        }
        checkUpdates()
        launch {
            GithubUpdateTransfer.state.collect { transfer ->
                downloading = transfer.running
                progress = transfer.progress
                downloadSpeed = transfer.speedBytesPerSecond
                downloadedBytes = transfer.downloadedBytes
                totalBytes = transfer.totalBytes
                transferPaused = transfer.paused
                if (transfer.completed) {
                    val completedFile = File(
                        context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                        "expressive-island-update.apk",
                    )
                    if (completedFile.exists() && completedFile.length() > 0L) {
                        apk = completedFile
                        downloadedUpdate = savedUpdateInfo(prefs, channel)
                        if (!prefs.getBoolean("install_prompt_dismissed", false)) installDialog = true
                    }
                }
            }
        }
        // Keep compatibility with an in-flight DownloadManager transfer created by older app builds.
        var legacyLastBytes = 0L
        var legacyLastTime = SystemClock.elapsedRealtime()
        while (true) {
            delay(500L)
            val id = downloadId
            if (id < 0L) continue
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (cursor == null || !cursor.moveToFirst()) {
                    downloading = false
                } else {
                    val status = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                    val bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)).coerceAtLeast(0L)
                    val total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)).coerceAtLeast(0L)
                    downloadedBytes = bytes
                    totalBytes = total
                    val now = SystemClock.elapsedRealtime()
                    val elapsed = now - legacyLastTime
                    if (elapsed >= 500L) {
                        downloadSpeed = (((bytes - legacyLastBytes).coerceAtLeast(0L) * 1000L) / elapsed)
                        legacyLastBytes = bytes
                        legacyLastTime = now
                    }
                    if (total > 0L) progress = (bytes.toFloat() / total).coerceIn(0f, 1f)
                    when (status) {
                        DownloadManager.STATUS_PENDING, DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PAUSED -> downloading = true
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            downloading = false
                            val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
                            if (file.exists() && file.length() > 0L) {
                                apk = file
                                downloadedUpdate = savedUpdateInfo(prefs, channel)
                                progress = 1f
                                if (!prefs.getBoolean("install_prompt_dismissed", false)) installDialog = true
                            } else error = "Download finished but the APK file is missing. Download it again."
                        }
                        DownloadManager.STATUS_FAILED -> {
                            downloading = false
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                            error = downloadFailureMessage(reason)
                            prefs.edit().remove("download_id").apply()
                            downloadId = -1L
                        }
                    }
                }
            }
        }
    }

    val latestIsInstalledBuild = latest?.let { info ->
        isSameBuild(info, installedRunId, installedCommit) &&
            (isDebug || compareVersions(info.version, installedVersion) <= 0)
    } == true
    val latestBranch = latest?.branch?.takeIf { it.isNotBlank() }
        ?: if (latestIsInstalledBuild) installedBranch else if (checking) "Checking…" else "—"
    val latestBuildNumber = latest?.runNumber?.takeIf { it.isNotBlank() && it != "Release" }
        ?: if (latestIsInstalledBuild) installedRunNumber else "—"
    val latestCommit = latest?.commit?.takeIf { it.isNotBlank() }
        ?: if (latestIsInstalledBuild) installedCommit else ""
    val latestDiffersFromInstalled = latest?.let { info ->
        if (isDebug) !isSameBuild(info, installedRunId, installedCommit)
        else compareVersions(info.version, installedVersion) > 0
    } == true
    val latestDiffersFromDownloaded = latest?.let { info ->
        downloadedUpdate == null || !isSameBuild(info, downloadedUpdate!!.runId, downloadedUpdate!!.commit)
    } == true
    val newerDownloaded = apk != null && latestDiffersFromDownloaded && latestDiffersFromInstalled
    val statusContainer = when {
        error?.startsWith("You are already running") == true || error?.startsWith("The latest update is downloaded") == true -> MaterialTheme.colorScheme.primaryContainer
        error?.startsWith("A newer build") == true || latestDiffersFromInstalled -> MaterialTheme.colorScheme.tertiaryContainer
        error != null && !error!!.startsWith("No APK is attached") -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val statusInk = when {
        error?.startsWith("You are already running") == true || error?.startsWith("The latest update is downloaded") == true -> MaterialTheme.colorScheme.onPrimaryContainer
        error?.startsWith("A newer build") == true || latestDiffersFromInstalled -> MaterialTheme.colorScheme.onTertiaryContainer
        error != null && !error!!.startsWith("No APK is attached") -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("App updates", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("Manage your Expressive Island installation.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isDebug) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isDebug) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(if (isDebug) Icons.Rounded.Code else Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp))
                    Text(if (isDebug) "Development" else "Stable", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)) {
                        AndroidView(
                            factory = { viewContext ->
                                ImageView(viewContext).apply {
                                    contentDescription = "Expressive Island icon"
                                    val icon = runCatching { viewContext.packageManager.getApplicationIcon(viewContext.packageName) }.getOrNull()
                                    if (icon != null) setImageDrawable(icon) else setImageResource(android.R.drawable.sym_def_app_icon)
                                    scaleType = ImageView.ScaleType.FIT_CENTER
                                }
                            },
                            modifier = Modifier.padding(8.dp).size(52.dp),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Expressive Island", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text("Installed version $installedVersion", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Icon(Icons.Rounded.SystemUpdateAlt, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(28.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.16f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BuildDetail("Installed version", installedVersion)
                    Spacer(Modifier.weight(1f))
                    Text(if (isDebug) "Dev builds" else "Stable releases", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    BuildSummaryCard("Installed", installedBranch, installedRunNumber, installedCommit, Modifier.weight(1f))
                    BuildSummaryCard("Latest", latestBranch, latestBuildNumber, latestCommit, Modifier.weight(1f))
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = statusContainer,
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(14.dp), color = statusInk.copy(alpha = 0.10f)) {
                    Icon(
                        when {
                            error?.startsWith("You are already running") == true || error?.startsWith("The latest update is downloaded") == true -> Icons.Rounded.CheckCircle
                            error?.startsWith("A newer build") == true || latestDiffersFromInstalled -> Icons.Rounded.SystemUpdate
                            error != null && !error!!.startsWith("No APK is attached") -> Icons.Rounded.ErrorOutline
                            checking -> Icons.Rounded.Sync
                            else -> Icons.Rounded.Info
                        },
                        null,
                        tint = statusInk,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        when {
                            checking -> "Checking for updates"
                            downloading && transferPaused -> "Download paused"
                            downloading -> "Update downloading"
                            error?.startsWith("You are already running") == true -> "Already on latest version"
                            error?.startsWith("The latest update is downloaded") == true -> "Ready to install"
                            error?.startsWith("A newer build") == true || latestDiffersFromInstalled -> "Update available"
                            error != null -> "Update status"
                            latest != null -> "Latest release checked"
                            else -> "Check for updates"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusInk,
                    )
                    Text(
                        when {
                            checking -> "Looking for the latest $channel release."
                            downloading && transferPaused -> "The transfer is paused. Resume when you're ready."
                            downloading -> "Keep this app open or move to another screen while it downloads."
                            error != null -> error!!
                            latest != null -> "Version ${latest!!.version} is the newest $channel build."
                            else -> "Check GitHub for a newer version of the app."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = statusInk,
                    )
                }
            }
        }

        if (downloading) {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Downloading update", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Parallel GitHub connections are used when supported.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${(progress * 100).toInt()}%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${formatBytes(downloadedBytes)} / ${if (totalBytes > 0L) formatBytes(totalBytes) else "Calculating…"}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Text("${formatBytes(downloadSpeed)}/s · APK file", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        FilledTonalIconButton(onClick = { GithubUpdateTransfer.setPaused(!transferPaused) }, enabled = downloadId == -2L) {
                            Icon(if (transferPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = if (transferPaused) "Resume download" else "Pause download")
                        }
                    }
                }
            }
            OutlinedButton(onClick = { cancelDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Close, null); Spacer(Modifier.width(8.dp)); Text("Cancel download")
            }
        } else if (apk != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { discardDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.DeleteOutline, null); Spacer(Modifier.width(5.dp)); Text("Discard")
                }
                Button(onClick = { installDialog = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.SystemUpdate, null); Spacer(Modifier.width(5.dp)); Text("Install update")
                }
            }
            if (newerDownloaded) {
                Button(onClick = { startDownload() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp))
                    Text("Download latest build")
                }
            } else {
                FilledTonalButton(onClick = { checkUpdates() }, enabled = !checking, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Check again")
                }
            }
        } else if (latest != null && error == null && latestDiffersFromInstalled) {
            Button(onClick = { startDownload() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Download, null); Spacer(Modifier.width(8.dp))
                Text("Download update · ${latest!!.version}")
            }
            OutlinedButton(onClick = { checkUpdates() }, enabled = !checking, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(8.dp)); Text("Check again")
            }
        } else {
            Button(onClick = { checkUpdates() }, enabled = !checking && !downloading, modifier = Modifier.fillMaxWidth()) {
                if (checking) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Rounded.Refresh, null)
                Spacer(Modifier.width(8.dp))
                Text(if (checking) "Checking…" else "Check for updates")
            }
        }
    }
    if (cancelDialog) AlertDialog(
        onDismissRequest = { cancelDialog = false },
        title = { Text("Cancel download?") },
        text = { Text("The partial APK will be deleted.") },
        confirmButton = {
            Button(
                onClick = {
                    cancelDialog = false
                    val prefs = context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
                    val id = prefs.getLong("download_id", -1L)
                    GithubUpdateTransfer.cancel()
                    if (id >= 0L) runCatching { (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id) }
                    val target = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "expressive-island-update.apk")
                    target.delete()
                    File(target.parentFile, "expressive-island-update.apk.parts").deleteRecursively()
                    prefs.edit().clear().apply()
                    downloadId = -1L; downloading = false; progress = 0f; downloadSpeed = 0L
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
            ) { Text("Cancel") }
        },
        dismissButton = { OutlinedButton(onClick = { cancelDialog = false }) { Text("Keep") } },
    )
    if (discardDialog) AlertDialog(
        onDismissRequest = { discardDialog = false },
        title = { Text("Discard downloaded APK?") },
        text = { Text("The downloaded APK will be deleted. You can download it again later.") },
        confirmButton = {
            Button(
                onClick = { discardDialog = false; discardDownloadedApk() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
            ) { Text("Discard APK") }
        },
        dismissButton = { OutlinedButton(onClick = { discardDialog = false }) { Text("Keep") } },
    )
    if (installDialog) AlertDialog(
        onDismissRequest = {
            installDialog = false
            context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
                .edit().putBoolean("install_prompt_dismissed", true).apply()
        },
        title = { Text("Install update?") },
        text = { Text("The APK is ready. Android will ask you to confirm installation.") },
        confirmButton = {
            Button(onClick = {
                installDialog = false
                val file = apk ?: return@Button
                try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
                        error = "Allow installs from this source, then return and tap Install update again."
                        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                        return@Button
                    }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) { error = "Unable to open installer: ${e.message ?: "unknown error"}" }
            }) { Text("Install") }
        },
        dismissButton = {
            OutlinedButton(onClick = {
                installDialog = false
                context.getSharedPreferences("app_update_download", Context.MODE_PRIVATE)
                    .edit().putBoolean("install_prompt_dismissed", true).apply()
            }) { Text("Later") }
        },
    )
}


private data class GithubTransferUiState(
    val running: Boolean = false,
    val progress: Float = 0f,
    val speedBytesPerSecond: Long = 0L,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val paused: Boolean = false,
    val completed: Boolean = false,
)

private object GithubUpdateTransfer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var job: Job? = null
    private val _state = MutableStateFlow(GithubTransferUiState())
    val state = _state.asStateFlow()

    suspend fun awaitIfResumed() { _state.first { !it.paused } }

    fun setPaused(paused: Boolean) {
        if (!_state.value.running) return
        _state.value = _state.value.copy(paused = paused, speedBytesPerSecond = 0L)
    }

    fun start(
        url: String,
        target: File,
        onComplete: () -> Unit,
        onFailure: (String) -> Unit,
    ) {
        if (job?.isActive == true) return
        _state.value = GithubTransferUiState(running = true)
        job = scope.launch {
            var previousBytes = 0L
            var previousTime = SystemClock.elapsedRealtime()
            try {
                downloadGithubAssetParallel(url, target, awaitActive = { awaitIfResumed() }) { bytes, total ->
                    val now = SystemClock.elapsedRealtime()
                    val elapsed = now - previousTime
                    val current = _state.value
                    val speed = if (elapsed >= 500L && bytes >= previousBytes) {
                        (((bytes - previousBytes) * 1000L) / elapsed).also {
                            previousBytes = bytes
                            previousTime = now
                        }
                    } else current.speedBytesPerSecond
                    val reportedProgress = if (total > 0L) (bytes.toFloat() / total).coerceIn(0f, 1f) else 0f
                    _state.value = GithubTransferUiState(
                        running = true,
                        progress = maxOf(current.progress, reportedProgress),
                        speedBytesPerSecond = speed,
                        downloadedBytes = bytes,
                        totalBytes = total,
                        paused = current.paused,
                    )
                }
                _state.value = GithubTransferUiState(progress = 1f, completed = true)
                onComplete()
            } catch (cancelled: CancellationException) {
                _state.value = GithubTransferUiState()
                throw cancelled
            } catch (e: Exception) {
                _state.value = GithubTransferUiState()
                onFailure(e.message ?: "check your connection and retry")
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _state.value = GithubTransferUiState()
    }
}

/**
 * GitHub release assets are served by a CDN that supports HTTP byte ranges. Fetch a one-byte
 * range probe, then download independent ranges concurrently and join them in order. If the CDN
 * does not advertise range support, transparently fall back to one streaming request.
 */
private suspend fun downloadGithubAssetParallel(
    url: String,
    target: File,
    awaitActive: suspend () -> Unit,
    onProgress: suspend (downloaded: Long, total: Long) -> Unit,
) = withContext(Dispatchers.IO) {
    val partsDir = File(target.parentFile, "expressive-island-update.apk.parts")
    partsDir.deleteRecursively()
    partsDir.mkdirs()

    var totalBytes = -1L
    var supportsRanges = false
    runCatching {
        val probe = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 15_000
            instanceFollowRedirects = true
            requestMethod = "GET"
            setRequestProperty("Range", "bytes=0-0")
            setRequestProperty("User-Agent", "Expressive-Island-Android")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            if (probe.responseCode == HttpURLConnection.HTTP_PARTIAL) {
                val range = probe.getHeaderField("Content-Range").orEmpty()
                totalBytes = range.substringAfterLast('/', "").toLongOrNull() ?: -1L
                supportsRanges = totalBytes > 1L
                probe.inputStream.use { it.read() }
            }
        } finally {
            probe.disconnect()
        }
    }

    val completedBytes = AtomicLong(0L)
    suspend fun report(bytes: Long, total: Long) = onProgress(bytes, total)

    suspend fun downloadSingle() {
        val part = File(partsDir, "single.part")
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Expressive-Island-Android")
            setRequestProperty("Accept", "application/octet-stream")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("GitHub returned HTTP $code")
            val length = connection.contentLengthLong
            var copied = 0L
            connection.inputStream.use { input ->
                FileOutputStream(part).use { output ->
                    val buffer = ByteArray(128 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        awaitActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        copied += count
                        report(copied, length)
                    }
                }
            }
            if (length > 0L && copied != length) error("Incomplete APK download ($copied of $length bytes)")
            if (copied == 0L) error("GitHub returned an empty APK")
            if (target.exists()) target.delete()
            if (!part.renameTo(target)) part.copyTo(target, overwrite = true)
        } finally {
            connection.disconnect()
        }
    }

    if (supportsRanges) {
        val workerCount = 4
        val chunkSize = (totalBytes + workerCount - 1L) / workerCount
        try {
            coroutineScope {
                (0 until workerCount).map { index ->
                    async(Dispatchers.IO) {
                        val start = index * chunkSize
                        val end = minOf(totalBytes - 1L, start + chunkSize - 1L)
                        if (start > end) return@async
                        val part = File(partsDir, "part-$index")
                        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 20_000
                            readTimeout = 30_000
                            instanceFollowRedirects = true
                            setRequestProperty("Range", "bytes=$start-$end")
                            setRequestProperty("User-Agent", "Expressive-Island-Android")
                            setRequestProperty("Accept", "application/octet-stream")
                        }
                        try {
                            if (connection.responseCode != HttpURLConnection.HTTP_PARTIAL) {
                                error("GitHub CDN did not honour a ranged download")
                            }
                            var partBytes = 0L
                            connection.inputStream.use { input ->
                                FileOutputStream(part).use { output ->
                                    val buffer = ByteArray(128 * 1024)
                                    while (true) {
                                        currentCoroutineContext().ensureActive()
                                        awaitActive()
                                        val count = input.read(buffer)
                                        if (count < 0) break
                                        output.write(buffer, 0, count)
                                        partBytes += count
                                        val all = completedBytes.addAndGet(count.toLong())
                                        report(all, totalBytes)
                                    }
                                }
                            }
                            if (partBytes != end - start + 1L) {
                                error("A GitHub download segment was incomplete")
                            }
                        } finally {
                            connection.disconnect()
                        }
                    }
                }.awaitAll()
            }
            val assembled = File(partsDir, "assembled.apk")
            FileOutputStream(assembled).use { output ->
                for (index in 0 until workerCount) {
                    val part = File(partsDir, "part-$index")
                    if (part.exists()) FileInputStream(part).use { it.copyTo(output) }
                }
            }
            if (assembled.length() != totalBytes) error("The downloaded APK failed its size check")
            if (target.exists()) target.delete()
            if (!assembled.renameTo(target)) assembled.copyTo(target, overwrite = true)
            report(totalBytes, totalBytes)
        } catch (e: Exception) {
            // If the CDN accepted the probe but rejects concurrent ranges, retry as one stream.
            if (e.message?.contains("ranged download", ignoreCase = true) != true) throw e
            partsDir.deleteRecursively()
            partsDir.mkdirs()
            downloadSingle()
        }
    } else {
        downloadSingle()
    }
    partsDir.deleteRecursively()
}

private fun downloadFailureMessage(reason: Int): String = when (reason) {
    DownloadManager.ERROR_CANNOT_RESUME ->
        "The server interrupted the resumable transfer. Start the download again; the updater will keep active transfers across network changes."
    DownloadManager.ERROR_INSUFFICIENT_SPACE ->
        "Not enough storage space to download the update. Free up storage and retry."
    DownloadManager.ERROR_DEVICE_NOT_FOUND ->
        "Download storage is unavailable. Check your device storage and retry."
    DownloadManager.ERROR_FILE_ERROR ->
        "Android could not write the update file. Check available storage and retry."
    DownloadManager.ERROR_HTTP_DATA_ERROR ->
        "The update server connection was interrupted. Check your connection and retry."
    DownloadManager.ERROR_UNHANDLED_HTTP_CODE ->
        "GitHub rejected the APK download (HTTP error). Check that the release asset is still available."
    DownloadManager.ERROR_TOO_MANY_REDIRECTS ->
        "GitHub redirected the download too many times. Try again later."
    else -> "Download failed (Android error $reason). Check your connection and available storage, then retry."
}

private fun savedUpdateInfo(prefs: android.content.SharedPreferences, channel: String) = UpdateInfo(
    prefs.getString("download_version", "Unknown") ?: "Unknown",
    prefs.getString("download_notes", "") ?: "",
    prefs.getString("download_run_number", "") ?: "",
    prefs.getString("download_run_id", "") ?: "",
    prefs.getString("download_commit", "") ?: "",
    prefs.getString("download_branch", "") ?: "",
    prefs.getString("download_url", "") ?: "",
    prefs.getString("download_channel", channel) ?: channel
)

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val units = arrayOf("KB", "MB", "GB")
    var value = bytes.toDouble()
    var unit = -1
    do { value /= 1024.0; unit++ } while (value >= 1024.0 && unit < units.lastIndex)
    return String.format(Locale.getDefault(), "%.1f %s", value, units[unit])
}

@Composable
private fun BuildSummaryCard(title: String, branch: String, run: String, commit: String, modifier: Modifier = Modifier) {
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            BuildDetail("Branch", branch.takeIf { it.isNotBlank() && it != "local" } ?: "—")
            BuildDetail("Build", run.takeIf { it.isNotBlank() && it != "local" } ?: "—")
            BuildDetail("Commit", commit.takeIf { it.isNotBlank() }?.take(8) ?: "—")
        }
    }
}
@Composable
private fun BuildDetail(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

private fun compareVersions(left: String, right: String): Int {
    val leftParts = Regex("\\d+").findAll(left).mapNotNull { it.value.toIntOrNull() }.toList()
    val rightParts = Regex("\\d+").findAll(right).mapNotNull { it.value.toIntOrNull() }.toList()
    if (leftParts.isEmpty() || rightParts.isEmpty()) return 0
    for (index in 0 until maxOf(leftParts.size, rightParts.size)) {
        val comparison = (leftParts.getOrNull(index) ?: 0).compareTo(rightParts.getOrNull(index) ?: 0)
        if (comparison != 0) return comparison
    }
    return 0
}
private fun isSameBuild(info: UpdateInfo, installedRunId: String, installedCommit: String): Boolean {
    // A workflow rerun can create a new APK for the same commit; prefer run identity when available.
    if (info.runId.isNotBlank() && installedRunId.isNotBlank()) return info.runId == installedRunId
    return info.commit.isNotBlank() && installedCommit.isNotBlank() &&
        info.commit.equals(installedCommit, ignoreCase = true)
}

private fun fetchUpdate(debug:Boolean): UpdateInfo {
    val endpoint=if(debug) "$UPDATE_API/releases/tags/$DEBUG_RELEASE_TAG" else "$UPDATE_API/releases/latest"
    val conn=(URL(endpoint).openConnection() as HttpURLConnection).apply {
        connectTimeout=12000; readTimeout=12000
        setRequestProperty("Accept","application/vnd.github+json")
        setRequestProperty("User-Agent","Expressive-Island-Android")
    }
    val json=try {
        if(conn.responseCode !in 200..299) error("GitHub returned HTTP ${conn.responseCode}.")
        JSONObject(conn.inputStream.bufferedReader().use{it.readText()})
    } finally { conn.disconnect() }
    var apkUrl=""
    json.optJSONArray("assets")?.let { assets -> for(i in 0 until assets.length()) {
        val asset=assets.optJSONObject(i) ?: continue
        if(asset.optString("name").endsWith(".apk",true)) { apkUrl=asset.optString("browser_download_url"); break }
    } }
    val notes=json.optString("body")
    // Release notes use Markdown bold labels such as **Build:** #123.
    val run=Regex("(?i)(?:Run ID|Workflow run ID):\\*{0,2}\\s*`?([0-9]{5,})").find(notes)?.groupValues?.get(1).orEmpty()
    val runNumber=(Regex("(?i)(?:Build|Run number):\\*{0,2}\\s*#?([0-9]+)").find(notes)?.groupValues?.get(1)
        ?: Regex("(?i)Build\\s*#([0-9]+)").find(json.optString("name"))?.groupValues?.get(1)).orEmpty()
    val commit=(Regex("https://github.com/[^/]+/[^/]+/commit/([0-9a-f]{7,40})").find(notes)?.groupValues?.get(1)
        ?: Regex("(?i)Commit:?\\*{0,2}\\s*`?([0-9a-f]{7,40})").find(notes)?.groupValues?.get(1)
        ?: json.optString("target_commitish").takeIf { it.matches(Regex("[0-9a-fA-F]{7,40}")) }).orEmpty()
    val branch=if (!debug) "main" else (Regex("(?i)Branch:?\\*{0,2}\\s*`?([\\w./-]+)").find(notes)?.groupValues?.get(1) ?: "dev")
    val resolvedRunNumber = runNumber.ifBlank { if (debug) "—" else "Release" }
    val displayVersion = if (debug) "Build #${resolvedRunNumber}" else json.optString("tag_name").removePrefix("v").ifBlank{"Unknown"}
    return UpdateInfo(displayVersion,notes,resolvedRunNumber,run,commit,branch,apkUrl,if(debug)"Development" else "Production")
}
