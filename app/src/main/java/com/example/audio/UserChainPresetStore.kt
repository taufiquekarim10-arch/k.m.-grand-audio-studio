package com.example.audio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class SavedUserChainPreset(
    val id: String,
    val name: String,
    val fx: TrackFxChain
)

/**
 * Lightweight ProGuard-safe local store for user-saved custom FX chain presets,
 * reusing FxStateCodec so all 63 effect parameters survive app restarts.
 */
object UserChainPresetStore {
    private const val PREFS_NAME = "best_classic_user_chains"
    private const val KEY_LIST = "saved_chain_list_v1"

    fun loadAll(context: Context): List<SavedUserChainPreset> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val name = o.optString("name").ifBlank { continue }
                    val fxObj = o.optJSONObject("fx") ?: continue
                    add(SavedUserChainPreset(id = id, name = name, fx = FxStateCodec.decodeTrackFx(fxObj)))
                }
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, name: String, fx: TrackFxChain): List<SavedUserChainPreset> {
        val trimmed = name.trim().take(24).ifBlank { "My Chain" }
        val existing = loadAll(context).toMutableList()
        val entry = SavedUserChainPreset(
            id = "uc_${System.currentTimeMillis()}",
            name = trimmed,
            fx = fx
        )
        existing.add(0, entry)
        persist(context, existing.take(16))
        return existing.take(16)
    }

    fun delete(context: Context, id: String): List<SavedUserChainPreset> {
        val updated = loadAll(context).filterNot { it.id == id }
        persist(context, updated)
        return updated
    }

    private fun persist(context: Context, items: List<SavedUserChainPreset>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("fx", FxStateCodec.encodeTrackFx(item.fx))
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }
}
