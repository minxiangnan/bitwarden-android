package com.x8bit.bitwarden.ui.vault.generic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import com.bitwarden.network.model.CipherTypeJson
import com.bitwarden.network.model.SyncResponseJson
import com.bitwarden.vault.Cipher
import com.bitwarden.vault.CipherView
import com.x8bit.bitwarden.data.vault.repository.util.toEncryptedSdkCipher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.util.concurrent.ConcurrentHashMap

const val GENERIC_PASSWORD_SENTINEL: String = "[[bwmeta:1]]"
const val GENERIC_PASSWORD_KIND_KEY: String = "zh.kind"
const val GENERIC_PASSWORD_KIND: String = "generic"

private const val SUMMARY_LIMIT: Int = 80

private val json = Json { ignoreUnknownKeys = true }

/**
 * Visible text plus the trailer keys other than [GENERIC_PASSWORD_KIND_KEY].
 * A secure note is generic only when the trailer says `zh.kind` is `generic`.
 */
data class GenericPasswordNotes(
    val text: String,
    val isGeneric: Boolean,
    val extras: JsonObject = JsonObject(emptyMap()),
)

/**
 * Reads a secure-note body. Notes without this marker are returned unchanged.
 */
fun splitGenericPassword(notes: String): GenericPasswordNotes {
    val index = notes.indexOf(GENERIC_PASSWORD_SENTINEL)
    if (index < 0) return GenericPasswordNotes(text = notes, isGeneric = false)
    val raw = notes.substring(index + GENERIC_PASSWORD_SENTINEL.length).trim()
    val parsed = runCatching { json.parseToJsonElement(raw) }.getOrNull()
    if (parsed !is JsonObject) return GenericPasswordNotes(text = notes, isGeneric = false)
    val kind = (parsed[GENERIC_PASSWORD_KIND_KEY] as? JsonPrimitive)?.contentOrNull
    if (kind != GENERIC_PASSWORD_KIND) {
        return GenericPasswordNotes(text = notes, isGeneric = false)
    }
    return GenericPasswordNotes(
        text = notes.substring(0, index).trim(),
        isGeneric = true,
        extras = extrasWithoutKind(parsed),
    )
}

/**
 * Writes the visible text and keeps unknown trailer keys.
 */
fun joinGenericPassword(
    text: String,
    extras: JsonObject = JsonObject(emptyMap()),
): String {
    val body = text.trim()
    val merged = buildJsonObject {
        extrasWithoutKind(extras).forEach { (key, value) -> put(key, value) }
        put(GENERIC_PASSWORD_KIND_KEY, GENERIC_PASSWORD_KIND)
    }
    val trailer = GENERIC_PASSWORD_SENTINEL + merged.toString()
    return if (body.isEmpty()) trailer else "$body\n$trailer"
}

/**
 * First non-blank line, shortened for a list row.
 */
fun genericPasswordSummary(text: String): String {
    val line = text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().trim()
    return if (line.length <= SUMMARY_LIMIT) line else line.take(SUMMARY_LIMIT) + "…"
}

/**
 * In-memory plaintext for generic passwords. The vault list only has
 * [com.bitwarden.vault.CipherListView], which does not include notes, so the
 * sync path fills this after decrypting secure notes.
 */
object GenericPasswordMemory {
    private val texts = ConcurrentHashMap<String, String>()
    private val revisions = ConcurrentHashMap<String, String>()
    private val tickState = mutableIntStateOf(0)

    val tick: Int
        get() = tickState.intValue

    /**
     * Full text for [id], or null when this note is not a generic password.
     */
    fun text(id: String): String? = texts[id]

    /**
     * Whether [id] was already indexed at [revision].
     */
    fun isCurrent(id: String, revision: String): Boolean = revisions[id] == revision

    /**
     * Stores the visible text for [id].
     */
    fun remember(id: String, text: String, revision: String? = null) {
        texts[id] = text
        if (revision != null) revisions[id] = revision
        tickState.intValue++
    }

    /**
     * Drops [id] so a normal secure note keeps the note icon.
     */
    fun forget(id: String, revision: String? = null) {
        val removed = texts.remove(id) != null
        if (revision != null) revisions[id] = revision
        if (removed) tickState.intValue++
    }
}

/**
 * Reads the memory inside composition so a later decrypt refreshes the row.
 */
@Composable
fun genericPasswordText(id: String): String? {
    GenericPasswordMemory.tick
    return GenericPasswordMemory.text(id)
}

/**
 * Decrypts secure notes once per revision and records which ones are generic.
 * Failures are ignored so a vault that cannot decrypt one note still opens.
 */
suspend fun indexGenericPasswords(
    ciphers: List<SyncResponseJson.Cipher>,
    decrypt: suspend (Cipher) -> CipherView?,
) {
    ciphers.forEach { json ->
        if (json.type != CipherTypeJson.SECURE_NOTE) return@forEach
        val revision = json.revisionDate.toString()
        if (GenericPasswordMemory.isCurrent(json.id, revision)) return@forEach
        if (json.notes.isNullOrBlank()) {
            GenericPasswordMemory.forget(json.id, revision)
            return@forEach
        }
        val view = runCatching { decrypt(json.toEncryptedSdkCipher()) }.getOrNull()
        val split = view?.notes?.let(::splitGenericPassword)
        if (split != null && split.isGeneric) {
            GenericPasswordMemory.remember(json.id, split.text, revision)
        } else if (view != null) {
            GenericPasswordMemory.forget(json.id, revision)
        }
    }
}

private fun extrasWithoutKind(record: JsonObject): JsonObject = buildJsonObject {
    record.forEach { (key, value) ->
        if (key != GENERIC_PASSWORD_KIND_KEY && key != "__proto__" && key != "constructor") {
            put(key, value)
        }
    }
}
