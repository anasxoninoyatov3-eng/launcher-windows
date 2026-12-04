package com.anasxon.win11launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.LruCache
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("win11_launcher_prefs", Context.MODE_PRIVATE)
    private val iconCache = LruCache<String, Drawable>(160)

    @Volatile
    var allApps: List<AppItem> = emptyList()
        private set

    companion object {
        private const val KEY_DESKTOP_IDS = "desktop_ids"
        private const val KEY_TASKBAR_IDS = "taskbar_ids"
        private const val KEY_RECENT_IDS = "recent_ids"
        private const val KEY_WALLPAPER = "wallpaper_index"

        val CHROME_PACKAGES = listOf(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.microsoft.emmx",
            "com.android.browser"
        )
        val WORD_PACKAGES = listOf(
            "com.microsoft.office.word",
            "com.microsoft.office.officehubrow",
            "cn.wps.moffice_eng",
            "com.google.android.apps.docs.editors.docs"
        )
        val EXCEL_PACKAGES = listOf(
            "com.microsoft.office.excel",
            "com.microsoft.office.officehubrow",
            "cn.wps.moffice_eng",
            "com.google.android.apps.docs.editors.sheets"
        )
    }

    suspend fun loadInstalledApps(forceReload: Boolean = false): List<AppItem> =
        withContext(Dispatchers.IO) {
            if (!forceReload && allApps.isNotEmpty()) return@withContext allApps

            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolved = pm.queryIntentActivities(intent, 0)
            val selfPackage = context.packageName
            val list = ArrayList<AppItem>(resolved.size)

            for (ri in resolved) {
                val pkg = ri.activityInfo.packageName ?: continue
                if (pkg == selfPackage) continue
                val cls = ri.activityInfo.name ?: continue
                val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                val id = "$pkg/$cls"

                val icon = iconCache.get(id) ?: run {
                    val raw = try {
                        ri.loadIcon(pm)
                    } catch (_: Throwable) {
                        null
                    }
                    val normalized = normalizeIcon(raw)
                    if (normalized != null) {
                        iconCache.put(id, normalized)
                    }
                    normalized
                }

                val item = AppItem(
                    id = id,
                    label = label,
                    packageName = pkg,
                    activityName = cls
                ).apply {
                    cachedIcon = icon
                }
                list.add(item)
            }

            list.sortBy { it.label.lowercase(Locale.getDefault()) }
            allApps = list
            list
        }

    private fun normalizeIcon(drawable: Drawable?): Drawable? {
        if (drawable == null) return null
        val targetSizePx = (52 * context.resources.displayMetrics.density).toInt().coerceIn(64, 144)
        return try {
            val bitmap = Bitmap.createBitmap(targetSizePx, targetSizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, targetSizePx, targetSizePx)
            drawable.draw(canvas)
            BitmapDrawable(context.resources, bitmap)
        } catch (_: Throwable) {
            drawable
        }
    }

    fun getBuiltinShortcuts(): List<AppItem> {
        return listOf(
            AppItem(
                id = "builtin:this_pc",
                label = "Kompyuterim",
                packageName = "",
                specialAction = SpecialAction.THIS_PC,
                fallbackResIcon = R.drawable.ic_this_pc,
                isSystemApp = true
            ).apply { cachedIcon = ContextCompat.getDrawable(context, R.drawable.ic_this_pc) },
            resolveSuiteApp("builtin:chrome", "Google Chrome", CHROME_PACKAGES, SpecialAction.CHROME, R.drawable.ic_chrome),
            resolveSuiteApp("builtin:word", "Word", WORD_PACKAGES, SpecialAction.WORD, R.drawable.ic_word),
            resolveSuiteApp("builtin:excel", "Excel", EXCEL_PACKAGES, SpecialAction.EXCEL, R.drawable.ic_excel),
            AppItem(
                id = "builtin:cast",
                label = "Ekran uzatish",
                packageName = "",
                specialAction = SpecialAction.SCREEN_CAST,
                fallbackResIcon = R.drawable.ic_cast,
                isSystemApp = true
            ).apply { cachedIcon = ContextCompat.getDrawable(context, R.drawable.ic_cast) },
            AppItem(
                id = "builtin:settings",
                label = "Sozlamalar",
                packageName = "com.android.settings",
                specialAction = SpecialAction.SETTINGS,
                fallbackResIcon = R.drawable.ic_settings,
                isSystemApp = true
            ).apply { cachedIcon = ContextCompat.getDrawable(context, R.drawable.ic_settings) }
        )
    }

    private fun resolveSuiteApp(
        builtinId: String,
        title: String,
        candidates: List<String>,
        action: SpecialAction,
        fallbackIcon: Int
    ): AppItem {
        val installed = allApps.firstOrNull { it.packageName in candidates }
        return AppItem(
            id = builtinId,
            label = title,
            packageName = installed?.packageName ?: candidates.first(),
            activityName = installed?.activityName ?: "",
            specialAction = action,
            fallbackResIcon = fallbackIcon
        ).apply {
            cachedIcon = ContextCompat.getDrawable(context, fallbackIcon) ?: installed?.cachedIcon
        }
    }

    fun getDesktopItems(): List<AppItem> {
        val builtins = getBuiltinShortcuts().associateBy { it.id }
        val saved = prefs.getString(KEY_DESKTOP_IDS, null)
        val ids = if (saved == null) {
            listOf(
                "builtin:this_pc",
                "builtin:chrome",
                "builtin:word",
                "builtin:excel",
                "builtin:cast",
                "builtin:settings"
            )
        } else {
            saved.split("|").filter { it.isNotBlank() }
        }

        val extras = allApps.associateBy { it.id }
        val result = ArrayList<AppItem>()
        for (id in ids) {
            builtins[id]?.let { result.add(it); continue }
            extras[id]?.let { result.add(it) }
        }

        // Also surface Play Store & Files on first run if present
        if (saved == null) {
            val extraPackages = listOf("com.android.vending", "com.mi.android.globalFileexplorer", "com.google.android.apps.docs")
            for (pkg in extraPackages) {
                val found = allApps.firstOrNull { it.packageName == pkg }
                if (found != null && result.none { it.id == found.id }) {
                    result.add(found)
                }
            }
        }
        return result
    }

    fun getTaskbarPinnedItems(): List<AppItem> {
        val builtins = getBuiltinShortcuts().associateBy { it.id }
        val saved = prefs.getString(KEY_TASKBAR_IDS, null)
        val ids = if (saved == null) {
            listOf("builtin:chrome", "builtin:word", "builtin:excel", "builtin:this_pc", "builtin:settings")
        } else {
            saved.split("|").filter { it.isNotBlank() }
        }
        val extras = allApps.associateBy { it.id }
        return ids.mapNotNull { builtins[it] ?: extras[it] }
    }

    fun getStartPinnedItems(): List<AppItem> {
        val list = ArrayList<AppItem>()
        list.addAll(getBuiltinShortcuts())
        val priorityPackages = listOf(
            "com.android.vending",
            "com.google.android.youtube",
            "com.miui.gallery",
            "com.android.camera",
            "com.miui.calculator",
            "com.miui.notes",
            "com.mi.android.globalFileexplorer",
            "org.telegram.messenger",
            "com.whatsapp"
        )
        for (pkg in priorityPackages) {
            val match = allApps.firstOrNull { it.packageName == pkg }
            if (match != null && list.none { it.packageName == match.packageName }) {
                list.add(match)
            }
        }
        for (app in allApps) {
            if (list.size >= 18) break
            if (list.none { it.id == app.id }) {
                list.add(app)
            }
        }
        return list
    }

    fun getRecentItems(): List<AppItem> {
        val raw = prefs.getString(KEY_RECENT_IDS, "").orEmpty()
        val ids = raw.split("|").filter { it.isNotBlank() }
        val byId = (getBuiltinShortcuts() + allApps).associateBy { it.id }
        val recent = ids.mapNotNull { byId[it] }.take(6)
        if (recent.isNotEmpty()) return recent
        return getBuiltinShortcuts().take(4)
    }

    fun recordLaunch(item: AppItem) {
        val raw = prefs.getString(KEY_RECENT_IDS, "").orEmpty()
        val list = raw.split("|").filter { it.isNotBlank() && it != item.id }.toMutableList()
        list.add(0, item.id)
        prefs.edit().putString(KEY_RECENT_IDS, list.take(8).joinToString("|")).apply()
    }

    fun pinToDesktop(item: AppItem) {
        val current = getDesktopItems().map { it.id }.toMutableList()
        if (!current.contains(item.id)) {
            current.add(item.id)
            prefs.edit().putString(KEY_DESKTOP_IDS, current.joinToString("|")).apply()
        }
    }

    fun removeFromDesktop(item: AppItem) {
        val current = getDesktopItems().map { it.id }.filter { it != item.id }
        prefs.edit().putString(KEY_DESKTOP_IDS, current.joinToString("|")).apply()
    }

    fun toggleTaskbarPin(item: AppItem): Boolean {
        val current = getTaskbarPinnedItems().map { it.id }.toMutableList()
        val pinned = if (current.contains(item.id)) {
            current.remove(item.id)
            false
        } else {
            current.add(item.id)
            true
        }
        prefs.edit().putString(KEY_TASKBAR_IDS, current.joinToString("|")).apply()
        return pinned
    }

    fun isTaskbarPinned(item: AppItem): Boolean {
        return getTaskbarPinnedItems().any { it.id == item.id }
    }

    fun getWallpaperIndex(): Int = prefs.getInt(KEY_WALLPAPER, 0)

    fun toggleWallpaper(): Int {
        val next = (getWallpaperIndex() + 1) % 2
        prefs.edit().putInt(KEY_WALLPAPER, next).apply()
        return next
    }

    fun launchApp(
        item: AppItem,
        onOpenThisPc: () -> Unit,
        onOpenScreenCast: () -> Unit
    ) {
        recordLaunch(item)
        when (item.specialAction) {
            SpecialAction.THIS_PC -> {
                onOpenThisPc()
                return
            }
            SpecialAction.SCREEN_CAST -> {
                onOpenScreenCast()
                return
            }
            SpecialAction.SETTINGS -> {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                } catch (_: Throwable) {
                    Toast.makeText(context, "Sozlamalarni ochib bo'lmadi", Toast.LENGTH_SHORT).show()
                }
                return
            }
            SpecialAction.CHROME -> {
                launchCandidateOrStore(CHROME_PACKAGES, "com.android.chrome", "Google Chrome")
                return
            }
            SpecialAction.WORD -> {
                launchCandidateOrStore(WORD_PACKAGES, "com.microsoft.office.word", "Microsoft Word")
                return
            }
            SpecialAction.EXCEL -> {
                launchCandidateOrStore(EXCEL_PACKAGES, "com.microsoft.office.excel", "Microsoft Excel")
                return
            }
            SpecialAction.NONE -> Unit
        }

        try {
            val launchIntent = if (item.activityName.isNotBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(item.packageName, item.activityName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(item.packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            if (launchIntent != null) {
                context.startActivity(launchIntent)
            } else {
                openPlayStore(item.packageName)
            }
        } catch (_: Throwable) {
            Toast.makeText(context, "${item.label} ochilmadi", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchCandidateOrStore(
        candidates: List<String>,
        storePackage: String,
        displayName: String
    ) {
        val pm = context.packageManager
        for (pkg in candidates) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            }
        }
        Toast.makeText(
            context,
            "$displayName o'rnatilmagan — Play Market ochilmoqda",
            Toast.LENGTH_SHORT
        ).show()
        openPlayStore(storePackage)
    }

    private fun openPlayStore(pkg: String) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Throwable) {
            try {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Throwable) {
                Toast.makeText(context, "Play Market topilmadi", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openAppInfo(packageName: String) {
        if (packageName.isBlank()) return
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun isPackageInstalled(pkg: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkg, 0)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }
}
