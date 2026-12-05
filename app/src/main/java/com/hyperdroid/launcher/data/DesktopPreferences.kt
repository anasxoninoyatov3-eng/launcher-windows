package com.hyperdroid.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class DesktopPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGridPositions(): Map<String, Pair<Int, Int>> {
        val raw = prefs.getString(KEY_GRID_POSITIONS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Pair<Int, Int>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val cell = obj.getJSONObject(id)
                result[id] = cell.getInt("col") to cell.getInt("row")
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveGridPositions(positions: Map<String, Pair<Int, Int>>) {
        val obj = JSONObject()
        positions.forEach { (id, pos) ->
            obj.put(id, JSONObject().apply {
                put("col", pos.first)
                put("row", pos.second)
            })
        }
        prefs.edit().putString(KEY_GRID_POSITIONS, obj.toString()).apply()
    }

    fun loadFolders(): List<FolderRecord> {
        val raw = prefs.getString(KEY_FOLDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    add(FolderRecord(id = item.getString("id"), name = item.getString("name")))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveFolders(folders: List<FolderRecord>) {
        val arr = JSONArray()
        folders.forEach { folder ->
            arr.put(JSONObject().apply {
                put("id", folder.id)
                put("name", folder.name)
            })
        }
        prefs.edit().putString(KEY_FOLDERS, arr.toString()).apply()
    }

    fun loadHiddenDesktopIds(): Set<String> {
        return prefs.getStringSet(KEY_HIDDEN_IDS, emptySet())?.toSet() ?: emptySet()
    }

    fun saveHiddenDesktopIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_HIDDEN_IDS, ids).apply()
    }

    fun loadPinnedAppIds(): List<String> {
        val raw = prefs.getString(KEY_PINNED_APPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    add(arr.getString(i))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePinnedAppIds(ids: List<String>) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        prefs.edit().putString(KEY_PINNED_APPS, arr.toString()).apply()
    }

    fun loadIconSize(): DesktopIconSize {
        val name = prefs.getString(KEY_ICON_SIZE, DesktopIconSize.MEDIUM.name)
        return runCatching { DesktopIconSize.valueOf(name ?: DesktopIconSize.MEDIUM.name) }
            .getOrDefault(DesktopIconSize.MEDIUM)
    }

    fun saveIconSize(size: DesktopIconSize) {
        prefs.edit().putString(KEY_ICON_SIZE, size.name).apply()
    }

    fun loadWallpaper(): WallpaperPreset {
        val name = prefs.getString(KEY_WALLPAPER, WallpaperPreset.WIN11_BLOOM_DARK.name)
        return runCatching { WallpaperPreset.valueOf(name ?: WallpaperPreset.WIN11_BLOOM_DARK.name) }
            .getOrDefault(WallpaperPreset.WIN11_BLOOM_DARK)
    }

    fun saveWallpaper(preset: WallpaperPreset) {
        prefs.edit().putString(KEY_WALLPAPER, preset.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "hyperdroid_desktop_prefs"
        private const val KEY_GRID_POSITIONS = "grid_positions"
        private const val KEY_FOLDERS = "desktop_folders"
        private const val KEY_HIDDEN_IDS = "hidden_desktop_ids"
        private const val KEY_PINNED_APPS = "pinned_taskbar_apps"
        private const val KEY_ICON_SIZE = "icon_size"
        private const val KEY_WALLPAPER = "wallpaper_preset"
    }
}
