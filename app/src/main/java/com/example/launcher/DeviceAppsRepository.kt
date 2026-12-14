package com.example.launcher

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.ZacOsApplication
import com.example.windowmanager.WindowLayoutEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class InstalledAndroidApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isSystemApp: Boolean,
    val categoryLabel: String,
    val userHandle: UserHandle? = null
) {
    val stableKey: String get() = "$packageName/$activityName"
}

class DeviceAppsRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    private val _installedApps = MutableStateFlow<List<InstalledAndroidApp>>(emptyList())
    val installedApps: StateFlow<List<InstalledAndroidApp>> = _installedApps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isDefaultHome = MutableStateFlow(checkIsDefaultHome(context))
    val isDefaultHome: StateFlow<Boolean> = _isDefaultHome.asStateFlow()

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private var registered = false

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            packageName?.let { evictIconsForPackage(it) }
            refreshApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            refreshApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            packageName?.let { evictIconsForPackage(it) }
            refreshApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            refreshApps()
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            if (!pkg.isNullOrBlank()) evictIconsForPackage(pkg)
            refreshApps()
        }
    }

    fun startObserving() {
        if (!registered) {
            registered = true
            runCatching {
                launcherApps?.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            }
            runCatching {
                ContextCompat.registerReceiver(context, packageReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
            }
        }
        refreshDefaultHomeStatus()
        refreshApps()
    }

    fun refreshDefaultHomeStatus() {
        _isDefaultHome.value = checkIsDefaultHome(context)
    }

    fun refreshApps() {
        scope.launch {
            _isLoading.value = _installedApps.value.isEmpty()
            val loaded = loadInstalledAppsSync()
            _installedApps.value = loaded
            _isLoading.value = false
        }
    }

    private fun evictIconsForPackage(packageName: String) {
        iconCache.keys.filter { it.startsWith("$packageName/") }.forEach { iconCache.remove(it) }
    }

    private fun loadInstalledAppsSync(): List<InstalledAndroidApp> {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val densityDpi = context.resources.displayMetrics.densityDpi

        val viaLauncherApps = runCatching {
            launcherApps?.getActivityList(null, Process.myUserHandle()).orEmpty().mapNotNull { info ->
                val comp = info.componentName
                val pkg = comp.packageName
                if (pkg == selfPkg) return@mapNotNull null
                val cacheKey = "$pkg/${comp.className}"
                val bitmap = iconCache[cacheKey] ?: run {
                    val drawable = runCatching { info.getBadgedIcon(densityDpi) }.getOrNull()
                        ?: runCatching { info.getIcon(densityDpi) }.getOrNull()
                    drawableToImageBitmap(drawable)?.also { iconCache[cacheKey] = it }
                }
                val appInfo = info.applicationInfo
                val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                InstalledAndroidApp(
                    packageName = pkg,
                    activityName = comp.className,
                    label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg,
                    icon = bitmap,
                    isSystemApp = isSys,
                    categoryLabel = resolveCategoryLabel(appInfo, isSys),
                    userHandle = info.user
                )
            }
        }.getOrDefault(emptyList())

        if (viaLauncherApps.isNotEmpty()) {
            return viaLauncherApps
                .distinctBy { it.stableKey }
                .sortedWith(compareBy<InstalledAndroidApp> { it.label.lowercase() }.thenBy { it.packageName })
        }

        // Fallback to PackageManager queryIntentActivities
        return runCatching {
            val queryIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(queryIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            resolved.mapNotNull { ri ->
                val act = ri.activityInfo ?: return@mapNotNull null
                val pkg = act.packageName ?: return@mapNotNull null
                if (pkg == selfPkg) return@mapNotNull null
                val cacheKey = "$pkg/${act.name}"
                val bitmap = iconCache[cacheKey] ?: run {
                    val drawable = runCatching { ri.loadIcon(pm) }.getOrNull()
                    drawableToImageBitmap(drawable)?.also { iconCache[cacheKey] = it }
                }
                val appInfo = act.applicationInfo
                val isSys = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrNull().orEmpty().ifBlank { pkg }
                InstalledAndroidApp(
                    packageName = pkg,
                    activityName = act.name.orEmpty(),
                    label = label,
                    icon = bitmap,
                    isSystemApp = isSys,
                    categoryLabel = resolveCategoryLabel(appInfo, isSys),
                    userHandle = Process.myUserHandle()
                )
            }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
        }.getOrDefault(emptyList())
    }

    private fun resolveCategoryLabel(appInfo: ApplicationInfo?, isSys: Boolean): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            return when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> "Games"
                ApplicationInfo.CATEGORY_AUDIO -> "Media"
                ApplicationInfo.CATEGORY_VIDEO -> "Media"
                ApplicationInfo.CATEGORY_IMAGE -> "Media"
                ApplicationInfo.CATEGORY_SOCIAL -> "Social"
                ApplicationInfo.CATEGORY_NEWS -> "News"
                ApplicationInfo.CATEGORY_MAPS -> "Maps"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
                else -> if (isSys) "System" else "Apps"
            }
        }
        return if (isSys) "System" else "Apps"
    }

    private fun drawableToImageBitmap(drawable: Drawable?, sizePx: Int = 112): ImageBitmap? {
        if (drawable == null) return null
        return runCatching {
            if (drawable is BitmapDrawable && drawable.bitmap != null && drawable.bitmap.width > 0) {
                val bmp = drawable.bitmap
                if (bmp.width <= 192 && bmp.height <= 192) {
                    return@runCatching bmp.asImageBitmap()
                }
                return@runCatching Bitmap.createScaledBitmap(bmp, sizePx, sizePx, true).asImageBitmap()
            }
            val w = drawable.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val h = drawable.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(sizePx) ?: sizePx
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap.asImageBitmap()
        }.getOrNull()
    }

    companion object {
        fun checkIsDefaultHome(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleMgr = context.getSystemService(RoleManager::class.java)
                if (roleMgr != null && roleMgr.isRoleHeld(RoleManager.ROLE_HOME)) return true
            }
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.resolveActivity(
                    homeIntent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            }
            return resolveInfo?.activityInfo?.packageName == context.packageName
        }

        fun createDefaultHomeIntent(context: Context): Intent {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleMgr = context.getSystemService(RoleManager::class.java)
                if (roleMgr != null && roleMgr.isRoleAvailable(RoleManager.ROLE_HOME) && !roleMgr.isRoleHeld(RoleManager.ROLE_HOME)) {
                    return roleMgr.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }
            }
            return Intent(Settings.ACTION_HOME_SETTINGS)
        }

        fun launchApp(context: Context, app: InstalledAndroidApp): Boolean {
            (context.applicationContext as? ZacOsApplication)?.markLaunchingExternalApp()
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            if (launcherApps != null && app.activityName.isNotBlank()) {
                val started = runCatching {
                    launcherApps.startMainActivity(
                        ComponentName(app.packageName, app.activityName),
                        app.userHandle ?: Process.myUserHandle(),
                        null,
                        null
                    )
                    true
                }.getOrDefault(false)
                if (started) return true
            }
            return launchByPackage(context, app.packageName)
        }

        fun launchByPackage(context: Context, packageName: String): Boolean {
            (context.applicationContext as? ZacOsApplication)?.markLaunchingExternalApp()
            return runCatching {
                val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }

        fun launchInSplitScreen(context: Context, packageName: String): Boolean {
            (context.applicationContext as? ZacOsApplication)?.markLaunchingExternalApp()
            return WindowLayoutEngine.launchExternalAppAdjacent(context, packageName)
        }

        fun openAppInfo(context: Context, packageName: String): Boolean {
            (context.applicationContext as? ZacOsApplication)?.markLaunchingExternalApp()
            return runCatching {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }

        fun requestUninstall(context: Context, packageName: String): Boolean {
            (context.applicationContext as? ZacOsApplication)?.markLaunchingExternalApp()
            return runCatching {
                val intent = Intent(Intent.ACTION_DELETE).apply {
                    data = Uri.fromParts("package", packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
        }
    }
}

fun queryInstalledLauncherApps(context: Context): List<InstalledAndroidApp> {
    return runCatching {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        resolved.mapNotNull { info ->
            val act = info.activityInfo ?: return@mapNotNull null
            val pkg = act.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            val isSys = act.applicationInfo != null && (act.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = runCatching { info.loadLabel(pm).toString() }.getOrNull().orEmpty().ifBlank { pkg }
            InstalledAndroidApp(
                packageName = pkg,
                activityName = act.name.orEmpty(),
                label = label,
                icon = null,
                isSystemApp = isSys,
                categoryLabel = if (isSys) "System" else "Apps"
            )
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }.getOrDefault(emptyList())
}
