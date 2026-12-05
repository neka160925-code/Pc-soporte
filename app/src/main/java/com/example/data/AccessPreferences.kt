package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.accessDataStore: DataStore<Preferences> by preferencesDataStore(name = "techsoporte_access_prefs")

class AccessPreferences(private val context: Context) {
    private val accessCodeKey = stringPreferencesKey("saved_access_code")
    private val acknowledgedReleaseTagKey = stringPreferencesKey("acknowledged_release_tag")
    private val savedClientChatsKey = stringPreferencesKey("saved_client_chats_json")

    val savedAccessCode: Flow<String?> = context.accessDataStore.data.map { prefs ->
        prefs[accessCodeKey]?.takeIf { it.isNotBlank() }
    }

    val acknowledgedReleaseTag: Flow<String?> = context.accessDataStore.data.map { prefs ->
        prefs[acknowledgedReleaseTagKey]?.takeIf { it.isNotBlank() }
    }

    val savedClientChats: Flow<List<SavedClientChat>> = context.accessDataStore.data.map { prefs ->
        decodeSavedChats(prefs[savedClientChatsKey])
    }

    suspend fun saveAccessCode(code: String) {
        val trimmed = code.trim()
        val normalized = if (trimmed.equals(TECH_MASTER_CODE, ignoreCase = true)) {
            TECH_MASTER_CODE
        } else {
            trimmed.uppercase()
        }
        context.accessDataStore.edit { prefs ->
            prefs[accessCodeKey] = normalized
        }
    }

    suspend fun clearAccessCode() {
        context.accessDataStore.edit { prefs ->
            prefs.remove(accessCodeKey)
        }
    }

    suspend fun upsertSavedClientChat(chat: SavedClientChat) {
        val normalizedCode = chat.orderCode.trim().uppercase()
        val normalizedDocId = chat.documentId.trim().uppercase().ifEmpty { normalizedCode }
        if (normalizedCode.isEmpty() || normalizedCode.equals(TECH_MASTER_CODE, ignoreCase = true)) {
            return
        }
        val cleanChat = chat.copy(orderCode = normalizedCode, documentId = normalizedDocId)
        context.accessDataStore.edit { prefs ->
            val current = decodeSavedChats(prefs[savedClientChatsKey])
                .associateBy { it.documentId }
                .toMutableMap()
            current[normalizedDocId] = cleanChat
            val sorted = current.values
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_SAVED_CHATS)
            prefs[savedClientChatsKey] = encodeSavedChats(sorted)
        }
    }

    suspend fun mergeRemoteClientChats(remoteChats: List<SavedClientChat>) {
        context.accessDataStore.edit { prefs ->
            val current = decodeSavedChats(prefs[savedClientChatsKey])
                .associateBy { it.documentId }
                .toMutableMap()
            for (remote in remoteChats) {
                val code = remote.orderCode.trim().uppercase()
                val docId = remote.documentId.trim().uppercase().ifEmpty { code }
                if (code.isNotEmpty()) {
                    current[docId] = remote.copy(orderCode = code, documentId = docId)
                }
            }
            val sorted = current.values
                .sortedByDescending { it.updatedAtMillis }
                .take(MAX_SAVED_CHATS)
            prefs[savedClientChatsKey] = encodeSavedChats(sorted)
        }
    }

    suspend fun removeSavedClientChat(codeOrDocId: String) {
        val normalized = codeOrDocId.trim().uppercase()
        if (normalized.isEmpty()) return
        context.accessDataStore.edit { prefs ->
            val filtered = decodeSavedChats(prefs[savedClientChatsKey])
                .filterNot { it.documentId == normalized || it.orderCode == normalized }
            prefs[savedClientChatsKey] = encodeSavedChats(filtered)
        }
    }

    suspend fun clearSavedClientChats() {
        context.accessDataStore.edit { prefs ->
            prefs.remove(savedClientChatsKey)
        }
    }

    suspend fun saveAcknowledgedReleaseTag(tagName: String) {
        val normalized = tagName.trim()
        if (normalized.isEmpty()) return
        context.accessDataStore.edit { prefs ->
            prefs[acknowledgedReleaseTagKey] = normalized
        }
    }

    private fun encodeSavedChats(chats: List<SavedClientChat>): String {
        val array = JSONArray()
        for (chat in chats) {
            val obj = JSONObject().apply {
                put("orderCode", chat.orderCode)
                put("documentId", chat.documentId)
                put("deviceModel", chat.deviceModel)
                put("lastMessage", chat.lastMessage)
                put("isInquiry", chat.isInquiry)
                put("serviceStatus", chat.serviceStatus)
                put("updatedAtMillis", chat.updatedAtMillis)
            }
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeSavedChats(raw: String?): List<SavedClientChat> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = mutableListOf<SavedClientChat>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val code = obj.optString("orderCode").trim().uppercase()
                if (code.isEmpty()) continue
                val docId = obj.optString("documentId", code).trim().uppercase().ifEmpty { code }
                result.add(
                    SavedClientChat(
                        orderCode = code,
                        documentId = docId,
                        deviceModel = obj.optString("deviceModel"),
                        lastMessage = obj.optString("lastMessage"),
                        isInquiry = obj.optBoolean("isInquiry", code.startsWith("CONS-")),
                        serviceStatus = obj.optString("serviceStatus", ServiceStatus.EN_DIAGNOSTICO.key),
                        updatedAtMillis = obj.optLong("updatedAtMillis", 0L)
                    )
                )
            }
            result.sortedByDescending { it.updatedAtMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val MAX_SAVED_CHATS = 30
    }
}
