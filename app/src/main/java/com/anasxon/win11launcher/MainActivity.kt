package com.anasxon.win11launcher

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.anasxon.win11launcher.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repo: AppRepository
    private lateinit var sys: SystemControlHelper

    private lateinit var desktopAdapter: AppGridAdapter
    private lateinit var startAdapter: AppGridAdapter
    private lateinit var recentAdapter: AppGridAdapter
    private lateinit var taskbarAdapter: AppGridAdapter

    private var showingAllApps = false
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockRunnable = object : Runnable {
        override fun run() {
            updateClockAndTray()
            clockHandler.postDelayed(this, 15_000L)
        }
    }

    private val animInterpolator = DecelerateInterpolator(1.6f)

    companion object {
        private const val REQ_BT_CONNECT = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemStatusBar()

        repo = AppRepository(this)
        sys = SystemControlHelper(this)

        applySavedWallpaper()
        setupAdapters()
        setupTaskbarControls()
        setupStartMenu()
        setupQuickSettings()
        setupThisPcWindow()
        setupDesktopInteractions()
        setupBackNavigation()

        refreshAppsAsync(forceReload = false)
    }

    private fun hideSystemStatusBar() {
        val controller = WindowInsetsControllerCompat(window, binding.root)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    override fun onResume() {
        super.onResume()
        hideSystemStatusBar()
        clockHandler.removeCallbacks(clockRunnable)
        clockHandler.post(clockRunnable)
        refreshQuickSettingsState()
    }

    override fun onPause() {
        super.onPause()
        clockHandler.removeCallbacks(clockRunnable)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyResponsiveLayout()
    }

    private fun applyResponsiveLayout() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val screenWidthDp = resources.configuration.screenWidthDp

        (binding.desktopRecyclerView.layoutManager as? GridLayoutManager)?.spanCount =
            if (isLandscape) 6 else 8
        (binding.startAppsRecyclerView.layoutManager as? GridLayoutManager)?.spanCount =
            if (isLandscape) 6 else 4

        binding.txtTaskbarSearchLabel.visibility =
            if (screenWidthDp >= 700) View.VISIBLE else View.GONE

        val startLp = binding.startMenuPanel.layoutParams as FrameLayout.LayoutParams
        val density = resources.displayMetrics.density
        startLp.width = if (screenWidthDp >= 620) {
            (560 * density).toInt()
        } else {
            ViewGroup.LayoutParams.MATCH_PARENT
        }
        binding.startMenuPanel.layoutParams = startLp
    }

    private fun setupAdapters() {
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        desktopAdapter = AppGridAdapter(
            mode = GridMode.DESKTOP,
            onClick = { item -> launchItem(item) },
            onLongOrRightClick = { item, anchor -> showAppContextMenu(item, anchor, isDesktop = true) }
        )
        binding.desktopRecyclerView.apply {
            layoutManager = GridLayoutManager(
                this@MainActivity,
                if (isLandscape) 6 else 8,
                RecyclerView.HORIZONTAL,
                false
            )
            adapter = desktopAdapter
            setHasFixedSize(true)
            setItemViewCacheSize(32)
        }

        startAdapter = AppGridAdapter(
            mode = GridMode.START,
            onClick = { item ->
                closeAllFlyouts()
                launchItem(item)
            },
            onLongOrRightClick = { item, anchor -> showAppContextMenu(item, anchor, isDesktop = false) }
        )
        binding.startAppsRecyclerView.apply {
            layoutManager = GridLayoutManager(this@MainActivity, if (isLandscape) 6 else 4)
            adapter = startAdapter
            setHasFixedSize(true)
            setItemViewCacheSize(48)
        }

        recentAdapter = AppGridAdapter(
            mode = GridMode.RECENT,
            onClick = { item ->
                closeAllFlyouts()
                launchItem(item)
            },
            onLongOrRightClick = { item, anchor -> showAppContextMenu(item, anchor, isDesktop = false) }
        )
        binding.recentAppsRecyclerView.apply {
            layoutManager = GridLayoutManager(this@MainActivity, 2)
            adapter = recentAdapter
            setHasFixedSize(true)
        }

        taskbarAdapter = AppGridAdapter(
            mode = GridMode.TASKBAR,
            onClick = { item ->
                closeAllFlyouts()
                launchItem(item)
            },
            onLongOrRightClick = { item, anchor -> showAppContextMenu(item, anchor, isDesktop = false) }
        )
        binding.taskbarAppsRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity, LinearLayoutManager.HORIZONTAL, false)
            adapter = taskbarAdapter
            setHasFixedSize(true)
        }

        applyResponsiveLayout()
    }

    private fun refreshAppsAsync(forceReload: Boolean) {
        lifecycleScope.launch {
            repo.loadInstalledApps(forceReload)
            bindLists()
        }
    }

    private fun bindLists() {
        desktopAdapter.submitList(repo.getDesktopItems())
        taskbarAdapter.submitList(repo.getTaskbarPinnedItems())
        recentAdapter.submitList(repo.getRecentItems())
        updateStartAppsList(binding.startSearchInput.text?.toString().orEmpty())
    }

    private fun setupTaskbarControls() {
        binding.btnStart.setOnClickListener {
            toggleStartMenu(focusSearch = false)
        }

        binding.btnTaskbarSearch.setOnClickListener {
            if (binding.startMenuPanel.visibility == View.VISIBLE) {
                binding.startSearchInput.requestFocus()
                showKeyboard(binding.startSearchInput)
            } else {
                toggleStartMenu(focusSearch = true)
            }
        }

        binding.btnTaskView.setOnClickListener {
            closeAllFlyouts()
            sys.openRecentsOrAppSwitcher(this)
        }

        binding.btnQuickSettingsTray.setOnClickListener {
            togglePanel(binding.quickSettingsPanel)
            if (binding.quickSettingsPanel.visibility == View.VISIBLE) {
                refreshQuickSettingsState()
            }
        }

        binding.btnClockTray.setOnClickListener {
            updateCalendarHeader()
            togglePanel(binding.calendarPanel)
        }

        binding.btnShowDesktop.setOnClickListener {
            closeAllFlyouts()
            binding.thisPcWindow.visibility = View.GONE
        }

        binding.scrimDismiss.setOnClickListener {
            closeAllFlyouts()
        }
    }

    private fun setupStartMenu() {
        binding.btnToggleAllApps.setOnClickListener {
            showingAllApps = !showingAllApps
            binding.startSearchInput.setText("")
            updateStartAppsList("")
        }

        binding.startSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                updateStartAppsList(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnStartSettings.setOnClickListener {
            closeAllFlyouts()
            sys.openDeviceSettings()
        }

        binding.btnStartPower.setOnClickListener { view ->
            showPowerMenu(view)
        }
    }

    private fun updateStartAppsList(query: String) {
        val trimmed = query.trim().lowercase(Locale.getDefault())
        if (trimmed.isNotEmpty()) {
            binding.startSectionTitle.text = "Qidiruv natijalari"
            binding.recommendedSection.visibility = View.GONE
            binding.btnToggleAllApps.visibility = View.GONE
            val pool = (repo.getBuiltinShortcuts() + repo.allApps).distinctBy { it.id }
            val filtered = pool.filter {
                it.label.lowercase(Locale.getDefault()).contains(trimmed) ||
                    it.packageName.lowercase(Locale.getDefault()).contains(trimmed)
            }
            startAdapter.submitList(filtered)
            return
        }

        binding.btnToggleAllApps.visibility = View.VISIBLE
        if (showingAllApps) {
            binding.startSectionTitle.text = getString(R.string.all_apps)
            binding.btnToggleAllApps.text = "‹  Orqaga"
            binding.recommendedSection.visibility = View.GONE
            startAdapter.submitList(repo.allApps)
        } else {
            binding.startSectionTitle.text = getString(R.string.pinned)
            binding.btnToggleAllApps.text = "Barcha ilovalar  ›"
            binding.recommendedSection.visibility = View.VISIBLE
            startAdapter.submitList(repo.getStartPinnedItems())
        }
    }

    private fun setupQuickSettings() {
        binding.tileWifi.setOnClickListener {
            sys.openWifiPanel()
        }
        binding.tileWifi.setOnLongClickListener {
            sys.openWifiFullSettings()
            true
        }

        binding.tileBluetooth.setOnClickListener {
            sys.toggleOrOpenBluetooth(this, REQ_BT_CONNECT)
            clockHandler.postDelayed({ refreshQuickSettingsState() }, 350L)
        }
        binding.tileBluetooth.setOnLongClickListener {
            sys.openBluetoothSettings()
            true
        }

        binding.tileCast.setOnClickListener {
            closeAllFlyouts()
            sys.openScreenCast()
        }

        binding.tileAirplane.setOnClickListener {
            sys.openAirplaneSettings()
        }

        binding.tileRotate.setOnClickListener {
            if (sys.toggleAutoRotate()) {
                refreshQuickSettingsState()
            }
        }

        binding.tileSettings.setOnClickListener {
            closeAllFlyouts()
            sys.openDeviceSettings()
        }

        binding.btnGrantWriteSettings.setOnClickListener {
            sys.requestWriteSettingsPermission()
        }

        binding.seekBrightness.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    sys.setBrightnessPercent(this@MainActivity, progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        binding.seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    sys.setMediaVolumePercent(progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    private fun refreshQuickSettingsState() {
        val activeColor = android.graphics.Color.parseColor("#081422")
        val inactiveColor = android.graphics.Color.WHITE

        val wifiOn = sys.isWifiEnabled()
        val wifiConnected = sys.isWifiConnected()
        binding.tileWifi.setBackgroundResource(
            if (wifiOn) R.drawable.bg_quick_tile_active else R.drawable.bg_quick_tile_inactive
        )
        binding.iconWifiTile.setColorFilter(if (wifiOn) activeColor else inactiveColor)
        binding.txtWifiStatus.text = when {
            wifiConnected -> "Wi-Fi ulangan"
            wifiOn -> "Wi-Fi yoniq"
            else -> "Wi-Fi"
        }
        binding.trayWifiIcon.alpha = if (wifiOn) 1.0f else 0.4f

        val btOn = sys.isBluetoothEnabled()
        binding.tileBluetooth.setBackgroundResource(
            if (btOn) R.drawable.bg_quick_tile_active else R.drawable.bg_quick_tile_inactive
        )
        binding.iconBtTile.setColorFilter(if (btOn) activeColor else inactiveColor)
        binding.txtBtStatus.text = if (btOn) "Ulangan" else "Bluetooth"
        binding.trayBtIcon.alpha = if (btOn) 1.0f else 0.45f

        val airplaneOn = sys.isAirplaneModeOn()
        binding.tileAirplane.setBackgroundResource(
            if (airplaneOn) R.drawable.bg_quick_tile_active else R.drawable.bg_quick_tile_inactive
        )
        binding.iconAirplaneTile.setColorFilter(if (airplaneOn) activeColor else inactiveColor)

        val autoRotate = sys.isAutoRotateOn()
        binding.tileRotate.setBackgroundResource(
            if (autoRotate) R.drawable.bg_quick_tile_active else R.drawable.bg_quick_tile_inactive
        )
        binding.iconRotateTile.setColorFilter(if (autoRotate) activeColor else inactiveColor)
        binding.txtRotateStatus.text = if (autoRotate) "Avto-burilish" else "Qulflangan"

        binding.seekBrightness.progress = sys.getBrightnessPercent()
        binding.seekVolume.progress = sys.getMediaVolumePercent()

        val (batteryPct, charging) = sys.getBatteryInfo()
        val batteryText = if (charging) "⚡ $batteryPct%" else "$batteryPct%"
        binding.txtQuickBattery.text = if (charging) "Zaryadlanmoqda • $batteryPct%" else "Batareya • $batteryPct%"
        binding.trayBatteryText.text = batteryText

        binding.btnGrantWriteSettings.visibility =
            if (sys.canWriteSystemSettings()) View.GONE else View.VISIBLE
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupThisPcWindow() {
        binding.btnCloseThisPc.setOnClickListener {
            binding.thisPcWindow.visibility = View.GONE
        }

        var dX = 0f
        var dY = 0f
        binding.thisPcTitleBar.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    dX = binding.thisPcWindow.x - event.rawX
                    dY = binding.thisPcWindow.y - event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    binding.thisPcWindow.x = event.rawX + dX
                    binding.thisPcWindow.y = event.rawY + dY
                    true
                }
                else -> false
            }
        }

        val openFilesAction = View.OnClickListener {
            openSystemFileManager()
        }
        binding.btnOpenFilesFromPc.setOnClickListener(openFilesAction)
        binding.pcQuickFiles.setOnClickListener(openFilesAction)

        binding.pcQuickChrome.setOnClickListener {
            repo.getBuiltinShortcuts().firstOrNull { it.specialAction == SpecialAction.CHROME }
                ?.let { launchItem(it) }
        }
        binding.pcQuickWord.setOnClickListener {
            repo.getBuiltinShortcuts().firstOrNull { it.specialAction == SpecialAction.WORD }
                ?.let { launchItem(it) }
        }
        binding.pcQuickExcel.setOnClickListener {
            repo.getBuiltinShortcuts().firstOrNull { it.specialAction == SpecialAction.EXCEL }
                ?.let { launchItem(it) }
        }
    }

    private fun openThisPcWindow() {
        updateStorageStats()
        binding.thisPcWindow.apply {
            visibility = View.VISIBLE
            alpha = 0f
            scaleX = 0.95f
            scaleY = 0.95f
            animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(150L)
                .setInterpolator(animInterpolator)
                .start()
        }
    }

    private fun updateStorageStats() {
        try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val totalBytes = stat.blockCountLong * stat.blockSizeLong
            val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
            val usedBytes = totalBytes - freeBytes
            val totalGb = totalBytes / (1024.0 * 1024.0 * 1024.0)
            val freeGb = freeBytes / (1024.0 * 1024.0 * 1024.0)
            val pct = ((usedBytes * 100.0) / totalBytes.coerceAtLeast(1L)).toInt().coerceIn(0, 100)
            binding.storageProgress.progress = pct
            binding.storageInfoText.text = String.format(
                Locale.US,
                "%.1f GB bo'sh / %.1f GB jami",
                freeGb,
                totalGb
            )
        } catch (_: Throwable) {
            binding.storageInfoText.text = "Ichki xotira tayyor"
        }
    }

    private fun openSystemFileManager() {
        val candidates = listOf(
            "com.mi.android.globalFileexplorer",
            "com.android.fileexplorer",
            "com.google.android.documentsui",
            "com.android.documentsui"
        )
        for (pkg in candidates) {
            val intent = packageManager.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                return
            }
        }
        try {
            startActivity(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        } catch (_: Throwable) {
            Toast.makeText(this, "Fayl menejeri topilmadi", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupDesktopInteractions() {
        binding.desktopRecyclerView.setOnLongClickListener {
            showDesktopContextMenu(binding.desktopRecyclerView)
            true
        }
        binding.desktopRecyclerView.setOnGenericMotionListener { v, event ->
            if (event.actionMasked == MotionEvent.ACTION_BUTTON_PRESS &&
                event.isButtonPressed(MotionEvent.BUTTON_SECONDARY)
            ) {
                showDesktopContextMenu(v)
                true
            } else {
                false
            }
        }
    }

    private fun showAppContextMenu(item: AppItem, anchor: View, isDesktop: Boolean) {
        val options = ArrayList<Pair<String, () -> Unit>>()
        options.add("Ochish" to { launchItem(item) })

        val pinnedTaskbar = repo.isTaskbarPinned(item)
        options.add(
            (if (pinnedTaskbar) "Taskbardan olib tashlash" else "Taskbarga qadash") to {
                repo.toggleTaskbarPin(item)
                taskbarAdapter.submitList(repo.getTaskbarPinnedItems())
            }
        )

        if (isDesktop) {
            options.add("Ish stolidan olib tashlash" to {
                repo.removeFromDesktop(item)
                desktopAdapter.submitList(repo.getDesktopItems())
            })
        } else {
            options.add("Ish stoliga chiqarish" to {
                repo.pinToDesktop(item)
                desktopAdapter.submitList(repo.getDesktopItems())
            })
        }

        if (item.packageName.isNotBlank() && repo.isPackageInstalled(item.packageName)) {
            options.add("Ilova haqida" to { repo.openAppInfo(item.packageName) })
        }

        showCustomContextMenu(anchor, options)
    }

    private fun showDesktopContextMenu(anchor: View) {
        val options = listOf<Pair<String, () -> Unit>>(
            "Yangilash (Refresh)" to { refreshAppsAsync(forceReload = true) },
            "Fon rasmini almashtirish" to {
                repo.toggleWallpaper()
                applySavedWallpaper()
            },
            "Ekran uzatish (Cast)" to { sys.openScreenCast() },
            "Ekran sozlamalari" to { sys.openDisplaySettings() }
        )
        showCustomContextMenu(anchor, options)
    }

    private fun showPowerMenu(anchor: View) {
        val options = listOf<Pair<String, () -> Unit>>(
            "Qayta yuklash (Launcher)" to { refreshAppsAsync(forceReload = true) },
            "Ekran uzatish (Cast)" to { sys.openScreenCast() },
            "Qurilma sozlamalari" to { sys.openDeviceSettings() }
        )
        showCustomContextMenu(anchor, options)
    }

    private fun showCustomContextMenu(anchor: View, items: List<Pair<String, () -> Unit>>) {
        val menu = binding.contextMenuPanel
        menu.removeAllViews()

        for ((title, action) in items) {
            val tv = TextView(this).apply {
                text = title
                textSize = 13f
                setTextColor(getColor(R.color.win11_text_primary))
                setBackgroundResource(R.drawable.bg_transparent_item)
                setPadding(24, 20, 24, 20)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener {
                    menu.visibility = View.GONE
                    binding.scrimDismiss.visibility = View.GONE
                    action()
                }
            }
            menu.addView(tv)
        }

        val loc = IntArray(2)
        anchor.getLocationInWindow(loc)
        val lp = menu.layoutParams as FrameLayout.LayoutParams
        lp.gravity = Gravity.TOP or Gravity.START
        val maxX = (binding.root.width - 520).coerceAtLeast(16)
        val maxY = (binding.root.height - 460).coerceAtLeast(16)
        lp.leftMargin = loc[0].coerceIn(16, maxX)
        lp.topMargin = (loc[1] - 40).coerceIn(16, maxY)
        menu.layoutParams = lp

        binding.scrimDismiss.visibility = View.VISIBLE
        menu.visibility = View.VISIBLE
    }

    private fun applySavedWallpaper() {
        val variant = repo.getWallpaperIndex()
        val dm = resources.displayMetrics
        lifecycleScope.launch {
            val bmp = WallpaperRenderer.renderBloomWallpaper(dm.widthPixels, dm.heightPixels, variant)
            binding.wallpaperImageView.setImageBitmap(bmp)
        }
    }

    private fun launchItem(item: AppItem) {
        repo.launchApp(
            item = item,
            onOpenThisPc = { openThisPcWindow() },
            onOpenScreenCast = { sys.openScreenCast() }
        )
        recentAdapter.submitList(repo.getRecentItems())
    }

    private fun toggleStartMenu(focusSearch: Boolean) {
        if (binding.startMenuPanel.visibility == View.VISIBLE) {
            closeAllFlyouts()
            return
        }
        closeAllFlyouts()
        showingAllApps = false
        binding.startSearchInput.setText("")
        updateStartAppsList("")
        binding.scrimDismiss.visibility = View.VISIBLE
        animatePanelIn(binding.startMenuPanel)
        if (focusSearch) {
            binding.startSearchInput.requestFocus()
            showKeyboard(binding.startSearchInput)
        }
    }

    private fun togglePanel(panel: View) {
        val wasVisible = panel.visibility == View.VISIBLE
        closeAllFlyouts()
        if (!wasVisible) {
            binding.scrimDismiss.visibility = View.VISIBLE
            animatePanelIn(panel)
        }
    }

    private fun animatePanelIn(panel: View) {
        panel.visibility = View.VISIBLE
        panel.alpha = 0f
        panel.translationY = 28f
        panel.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(170L)
            .setInterpolator(animInterpolator)
            .start()
    }

    private fun closeAllFlyouts() {
        binding.startMenuPanel.visibility = View.GONE
        binding.quickSettingsPanel.visibility = View.GONE
        binding.calendarPanel.visibility = View.GONE
        binding.contextMenuPanel.visibility = View.GONE
        binding.scrimDismiss.visibility = View.GONE
        hideKeyboard()
    }

    private fun showKeyboard(target: View) {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        target.postDelayed({ imm?.showSoftInput(target, InputMethodManager.SHOW_IMPLICIT) }, 80L)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        currentFocus?.let { imm?.hideSoftInputFromWindow(it.windowToken, 0) }
    }

    private fun updateClockAndTray() {
        val now = Date()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
        binding.txtClockTime.text = timeFmt.format(now)
        binding.txtClockDate.text = dateFmt.format(now)

        val (batteryPct, charging) = sys.getBatteryInfo()
        binding.trayBatteryText.text = if (charging) "⚡ $batteryPct%" else "$batteryPct%"
        binding.trayWifiIcon.alpha = if (sys.isWifiEnabled()) 1.0f else 0.4f
        binding.trayBtIcon.alpha = if (sys.isBluetoothEnabled()) 1.0f else 0.45f
    }

    private fun updateCalendarHeader() {
        val fullFmt = SimpleDateFormat("EEEE, d-MMMM yyyy", Locale("uz", "UZ"))
        binding.txtCalendarFullDate.text = fullFmt.format(Date())
    }

    private fun setupBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    binding.contextMenuPanel.visibility == View.VISIBLE ||
                        binding.startMenuPanel.visibility == View.VISIBLE ||
                        binding.quickSettingsPanel.visibility == View.VISIBLE ||
                        binding.calendarPanel.visibility == View.VISIBLE -> closeAllFlyouts()
                    binding.thisPcWindow.visibility == View.VISIBLE ->
                        binding.thisPcWindow.visibility = View.GONE
                }
            }
        })
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_BT_CONNECT &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            sys.toggleOrOpenBluetooth(this, REQ_BT_CONNECT)
            refreshQuickSettingsState()
        }
    }
}
