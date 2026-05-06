package org.sergiomc.chess.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import org.json.JSONArray
import org.json.JSONObject
import org.sergiomc.chess.domain.model.EloEntry
import org.sergiomc.chess.domain.repository.EloRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EloRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : EloRepository {

    private val PREFS_NAME = "votechess_elo_prefs"
    private val KEY_ELO_ENTRIES = "elo_entries"

    override fun getEntries(): List<EloEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_ELO_ENTRIES, null) ?: return emptyList()
        return try {
            val array = JSONArray(json)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                EloEntry(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    elo = obj.getInt("elo")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun saveEntries(entries: List<EloEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("name", entry.name)
            obj.put("elo", entry.elo)
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ELO_ENTRIES, array.toString()).apply()
    }

    override fun addEntry(entry: EloEntry) {
        val entries = getEntries().toMutableList()
        entries.add(entry)
        saveEntries(entries)
    }

    override fun updateEntry(entry: EloEntry) {
        val entries = getEntries().map { if (it.id == entry.id) entry else it }
        saveEntries(entries)
    }

    override fun deleteEntry(id: String) {
        val entries = getEntries().filter { it.id != id }
        saveEntries(entries)
    }
}

