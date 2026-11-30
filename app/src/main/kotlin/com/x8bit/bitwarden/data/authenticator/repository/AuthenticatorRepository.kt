package com.x8bit.bitwarden.data.authenticator.repository

import com.bitwarden.network.BitwardenServiceClient
import com.bitwarden.network.model.AuthenticatorEntryJson
import com.bitwarden.network.model.AuthenticatorEntryRequestJson
import com.bitwarden.network.model.McpEntryRequestJson
import com.bitwarden.network.model.McpEntrySummaryJson
import com.bitwarden.network.model.McpIssuedTokenJson
import com.bitwarden.network.util.httpStatusCode
import com.bitwarden.vault.CipherListViewType
import com.bitwarden.vault.Folder
import com.bitwarden.vault.FolderView
import com.x8bit.bitwarden.data.auth.repository.AuthRepository
import com.x8bit.bitwarden.data.authenticator.datasource.AuthenticatorDiskSource
import com.x8bit.bitwarden.data.authenticator.export.buildAuthenticatorExport
import com.x8bit.bitwarden.data.authenticator.importing.parseAuthenticatorImport
import com.x8bit.bitwarden.data.authenticator.match.bestAuthenticatorForUrl
import com.x8bit.bitwarden.data.authenticator.match.rememberRecentId
import com.x8bit.bitwarden.data.authenticator.mcp.deriveMcpKey
import com.x8bit.bitwarden.data.authenticator.mcp.mcpAad
import com.x8bit.bitwarden.data.authenticator.mcp.normalizeAlias
import com.x8bit.bitwarden.data.authenticator.mcp.sealField
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorMeta
import com.x8bit.bitwarden.data.authenticator.order.loginOrdersBySecret
import com.x8bit.bitwarden.data.authenticator.order.withCipherOrders
import com.x8bit.bitwarden.data.authenticator.order.writeLoginOrders
import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_NAME
import com.x8bit.bitwarden.data.authenticator.group.GROUP_CATALOG_SECRET
import com.x8bit.bitwarden.data.authenticator.group.AuthenticatorGroupRecord
import com.x8bit.bitwarden.data.authenticator.group.catalogExtras
import com.x8bit.bitwarden.data.authenticator.group.groupIdOf
import com.x8bit.bitwarden.data.authenticator.group.groupNameTaken
import com.x8bit.bitwarden.data.authenticator.group.isGroupCatalog
import com.x8bit.bitwarden.data.authenticator.group.nextGroupOrder
import com.x8bit.bitwarden.data.authenticator.group.normalizeGroupName
import com.x8bit.bitwarden.data.authenticator.group.notesExtrasWithGroup
import com.x8bit.bitwarden.data.authenticator.group.readGroupCatalog
import com.x8bit.bitwarden.data.authenticator.group.reorderGroupRecords
import com.x8bit.bitwarden.data.authenticator.link.LinkedLogin
import com.x8bit.bitwarden.data.authenticator.link.LoginTotpParts
import com.x8bit.bitwarden.data.authenticator.link.applyLinkWrite
import com.x8bit.bitwarden.data.authenticator.link.authenticatorUri
import com.x8bit.bitwarden.data.authenticator.link.canBindToLogin
import com.x8bit.bitwarden.data.authenticator.link.draftUri
import com.x8bit.bitwarden.data.authenticator.link.loginLink
import com.x8bit.bitwarden.data.authenticator.link.loginTotpParts
import com.x8bit.bitwarden.data.authenticator.link.planLinkWrites
import com.x8bit.bitwarden.data.authenticator.link.projectAuthenticatorEntries
import com.x8bit.bitwarden.data.authenticator.link.projectedCipherId
import com.x8bit.bitwarden.data.authenticator.link.withLoginLink
import com.x8bit.bitwarden.data.authenticator.otp.toOtpAuthUri
import com.x8bit.bitwarden.data.autofill.util.login
import com.x8bit.bitwarden.data.platform.util.isActive
import com.x8bit.bitwarden.data.platform.util.userFriendlyMessage
import com.x8bit.bitwarden.data.vault.manager.model.GetCipherResult
import com.x8bit.bitwarden.data.vault.repository.model.UpdateCipherResult
import kotlinx.serialization.json.JsonObject
import com.x8bit.bitwarden.data.authenticator.meta.joinAuthenticatorNotes
import com.x8bit.bitwarden.data.authenticator.meta.kindFromStored
import com.x8bit.bitwarden.data.authenticator.meta.splitAuthenticatorNotes
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorDraft
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorKind
import com.x8bit.bitwarden.data.authenticator.model.STEAM_DIGITS
import com.x8bit.bitwarden.data.authenticator.model.normalizeAlgorithm
import com.x8bit.bitwarden.data.authenticator.otp.currentCode
import com.x8bit.bitwarden.data.authenticator.otp.entryKind
import com.x8bit.bitwarden.data.authenticator.otp.normalizeTotpSecret
import com.x8bit.bitwarden.data.vault.datasource.sdk.VaultSdkSource
import com.x8bit.bitwarden.data.vault.manager.VaultLockManager
import com.x8bit.bitwarden.data.vault.repository.VaultRepository
import com.x8bit.bitwarden.data.vault.repository.model.VaultUnlockData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How fresh the authenticator list is.
 */
enum class AuthenticatorSyncStatus {
    LOADING,
    READY,
    OFFLINE,
    UNSUPPORTED,
    ERROR,
    LOCKED,
}

/**
 * Decrypted authenticator list plus sync status.
 */
data class AuthenticatorSnapshot(
    val status: AuthenticatorSyncStatus = AuthenticatorSyncStatus.LOADING,
    val entries: List<AuthenticatorEntryView> = emptyList(),
    val recentIds: List<String> = emptyList(),
    val mcpAliases: Map<String, String> = emptyMap(),
    val message: String? = null,
    val editable: Boolean = false,
    val syncedAtMillis: Long? = null,
)

/**
 * MCP access token state. [revealedToken] is set only immediately after create or rotate.
 */
data class McpAccessState(
    val supported: Boolean = true,
    val configured: Boolean = false,
    val revoked: Boolean = false,
    val label: String? = null,
    val revealedToken: String? = null,
    val message: String? = null,
    val busy: Boolean = false,
)

/**
 * Syncs authenticator entries with the zh-authenticator server and keeps an encrypted disk cache.
 */
@Suppress("TooManyFunctions", "LongParameterList", "LargeClass")
@Singleton
class AuthenticatorRepository @Inject constructor(
    private val authRepository: AuthRepository,
    private val vaultLockManager: VaultLockManager,
    private val vaultSdkSource: VaultSdkSource,
    private val vaultRepository: VaultRepository,
    private val diskSource: AuthenticatorDiskSource,
    private val json: Json,
    serviceClient: BitwardenServiceClient,
) {
    private val service = serviceClient.authenticatorService
    private val scope = CoroutineScope(Dispatchers.Default)
    private val mutex = Mutex()
    private val mutableEntries = MutableStateFlow(AuthenticatorSnapshot())
    private val mutableMcp = MutableStateFlow(McpAccessState())
    private var mcpToken: String? = null
    private var mcpSalt: String? = null
    private var stashedDraft: AuthenticatorDraft? = null
    private val mutableScanNotice = MutableStateFlow<String?>(null)
    private val mutableOpen = MutableStateFlow<String?>(null)
    private var lastRows: List<AuthenticatorEntryJson>? = null
    private var serverEntries: List<AuthenticatorEntryView> = emptyList()
    private var applyingLinks: Boolean = false

    /**
     * Decrypted entries for the active unlocked user.
     */
    val entries: StateFlow<AuthenticatorSnapshot> = mutableEntries.asStateFlow()

    /**
     * One-shot notice after a scan is saved. The list shows it once, including
     * when the scanner is still covering the list.
     */
    val scanNotice: StateFlow<String?> = mutableScanNotice.asStateFlow()

    /**
     * Entry the login editor asked the authenticator tab to open. Consumed once.
     */
    val pendingOpen: StateFlow<String?> = mutableOpen.asStateFlow()

    /**
     * MCP token status for the active user.
     */
    val mcp: StateFlow<McpAccessState> = mutableMcp.asStateFlow()

    init {
        combine(
            authRepository.userStateFlow,
            vaultLockManager.vaultUnlockDataStateFlow,
        ) { user, unlocks ->
            val userId = user?.activeUserId
            val unlocked = userId != null && unlocks.any {
                it.userId == userId && it.status == VaultUnlockData.Status.UNLOCKED
            }
            userId to unlocked
        }
            .onEach { (userId, unlocked) ->
                if (userId == null || !unlocked) {
                    clearSecrets()
                } else {
                    refresh()
                }
            }
            .launchIn(scope)
        vaultRepository.decryptCipherListResultStateFlow
            .onEach { republishLinks() }
            .launchIn(scope)
    }

    /**
     * Reloads entries and MCP status from the server, falling back to the ciphertext cache.
     */
    @Suppress("LongMethod", "TooGenericExceptionCaught")
    suspend fun refresh() {
        val userId = activeUnlockedUserId() ?: return
        val drop = mutex.withLock {
            if (mutableEntries.value.entries.isEmpty()) {
                mutableEntries.value = mutableEntries.value.copy(
                    status = AuthenticatorSyncStatus.LOADING,
                    editable = false,
                )
            }
            val listed = runCatching { service.listEntries() }.getOrElse { error ->
                mutableEntries.value = mutableEntries.value.copy(
                    status = AuthenticatorSyncStatus.ERROR,
                    message = error.message ?: "同步失败。",
                    editable = false,
                )
                return@withLock emptyList()
            }
            try {
                listed.fold(
                onSuccess = { rows ->
                    diskSource.writeCache(userId, json.encodeToString(rows))
                    publishRows(userId, rows, AuthenticatorSyncStatus.READY, null)
                },
                onFailure = { error ->
                    if (error.httpStatusCode() == NOT_FOUND) {
                        mutableEntries.value = AuthenticatorSnapshot(
                            status = AuthenticatorSyncStatus.UNSUPPORTED,
                            message = "这台服务器还没有验证器同步。",
                        )
                    } else {
                        val cached = diskSource.readCache(userId)
                        if (cached != null) {
                            val rows = runCatching {
                                json.decodeFromString<List<AuthenticatorEntryJson>>(cached)
                            }.getOrDefault(emptyList())
                            publishRows(
                                userId,
                                rows,
                                AuthenticatorSyncStatus.OFFLINE,
                                "当前离线，只能查看，不能修改。",
                            )
                        } else {
                            mutableEntries.value = AuthenticatorSnapshot(
                                status = AuthenticatorSyncStatus.ERROR,
                                message = "同步失败。",
                            )
                        }
                    }
                },
            )
            refreshMcpLocked(userId)
            val ids = if (mutableEntries.value.status == AuthenticatorSyncStatus.READY) {
                duplicateAuthenticatorIds(mutableEntries.value.entries)
            } else {
                emptyList()
            }
            if (ids.isNotEmpty()) {
                val kept = mutableEntries.value.entries.filter { it.id !in ids }
                mutableEntries.value = mutableEntries.value.copy(entries = kept)
            }
            ids
            } catch (error: Throwable) {
                mutableEntries.value = mutableEntries.value.copy(
                    status = AuthenticatorSyncStatus.ERROR,
                    message = error.message ?: "同步失败。",
                    editable = false,
                )
                emptyList()
            }
        }
        drop.forEach { id -> service.deleteEntry(id) }
    }

    /**
     * Creates or replaces an entry. Trash and restore go through the same path.
     */
    suspend fun save(entryId: String?, draft: AuthenticatorDraft): Result<Unit> {
        val cipherId = entryId?.let { projectedCipherId(it) }
        if (cipherId != null) return saveProjected(cipherId, draft)
        return mutate(entryId, draft, draft.sortOrderOrZero(entryId))
    }

    /**
     * Asks the authenticator tab to open the projected row for [cipherId].
     */
    fun requestOpen(entryId: String) {
        mutableOpen.value = entryId
    }

    /**
     * Takes the pending open request, if the list has not already handled it.
     */
    fun consumeOpen(): String? {
        val id = mutableOpen.value
        mutableOpen.value = null
        return id
    }

    /**
     * Standalone rows the login editor can bind. A row already bound to another login is omitted.
     */
    fun bindableAuthenticators(cipherId: String?): List<AuthenticatorEntryView> {
        val logins = currentLogins()
        return serverEntries.filter { canBindToLogin(it, cipherId, logins) }
    }

    /**
     * Writes [raw] onto the login as an otpauth URI. Does not create an authenticator row.
     */
    suspend fun writeLoginTotp(
        cipherId: String,
        raw: String,
        account: String,
        issuer: String,
    ): Result<Unit> {
        val uri = authenticatorUri(raw, account, issuer)
            ?: return Result.failure(IllegalArgumentException("密钥无效"))
        return storeLoginTotp(cipherId, uri).onSuccess { republishLinks() }
    }

    /**
     * Points [cipherId] at an existing authenticator row. The previous code is kept as its own row.
     */
    suspend fun bindAuthenticator(cipherId: String, entryId: String): Result<Unit> {
        val entry = serverEntries.firstOrNull { it.id == entryId }
            ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        if (!canBindToLogin(entry, cipherId, currentLogins())) {
            return Result.failure(IllegalStateException("这条验证码已经关联了别的登录"))
        }
        val current = currentLogins().firstOrNull { it.id == cipherId }
        if (current != null && loginTotpParts(current) != null) {
            val detached = unlinkLogin(cipherId, current.totp)
            if (detached.isFailure) {
                return Result.failure(
                    detached.exceptionOrNull() ?: IllegalStateException("没有解除关联"),
                )
            }
        }
        val stored = storeLoginTotp(cipherId, toOtpAuthUri(entry))
        if (stored.isFailure) return stored
        val stamped = mutate(
            entryId = entry.id,
            draft = entry.toDraft().copy(
                extras = entry.extras.withLoginLink(cipherId),
                extrasProvided = true,
                baseRevision = entry.revisionDate,
            ),
            sortOrder = entry.sortOrder,
            refreshAfter = true,
        )
        return stamped
    }

    /**
     * Clears the login TOTP and keeps a standalone row without [LOGIN_LINK_KEY].
     * The authenticator entry is not deleted.
     *
     * When the server has no authenticator API, the standalone copy cannot be stored.
     * The login code is still removed, and the success value explains that.
     */
    suspend fun unlinkLogin(cipherId: String, totp: String): Result<String?> {
        val parts = loginTotpParts(LinkedLogin(cipherId, name = "", username = "", totp = totp))
        val donor = donorFor(cipherId, parts?.secret)
        val notice = when {
            donor != null -> {
                val cleared = clearDonorLink(donor)
                if (cleared.isFailure) return failureOf(cleared)
                null
            }
            parts != null -> {
                val copied = standaloneCopy(parts)
                if (copied.isFailure) return failureOf(copied)
                copied.getOrNull()
            }
            else -> null
        }
        val clearedLogin = storeLoginTotp(cipherId, null)
        if (clearedLogin.isFailure) return failureOf(clearedLogin)
        refresh()
        return Result.success(notice)
    }

    /**
     * Moves an entry to the trash by setting the notes trailer.
     */
    suspend fun moveToTrash(entryId: String): Result<Unit> {
        if (projectedCipherId(entryId) != null) {
            return Result.failure(IllegalStateException("这是登录上的验证码，请在登录里解除关联"))
        }
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        val saved = save(entryId, entry.toDraft(deletedAt = Instant.now().toString()))
        if (saved.isSuccess) {
            service.deleteMcpEntry(SOURCE, entryId)
        }
        return saved
    }

    /**
     * Restores an entry from the trash.
     */
    suspend fun restore(entryId: String): Result<Unit> {
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        return save(entryId, entry.toDraft(deletedAt = null))
    }

    /**
     * Permanently deletes an entry.
     */
    suspend fun deleteForever(entryId: String): Result<Unit> {
        if (projectedCipherId(entryId) != null) {
            return Result.failure(IllegalStateException("这是登录上的验证码，请在登录里解除关联"))
        }
        if (!mutableEntries.value.editable) {
            return Result.failure(IllegalStateException("离线时不能删除"))
        }
        return service.deleteEntry(entryId).onSuccess { refresh() }
    }

    /**
     * Toggles favorite.
     */
    suspend fun setFavorite(entryId: String, favorite: Boolean): Result<Unit> {
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        return save(entryId, entry.toDraft().copy(favorite = favorite))
    }

    /**
     * Saves decimal order strings. Login ciphers with the same TOTP secret get the
     * hidden field first, so a refresh does not put the previous cipher value back.
     */
    suspend fun applyOrders(orders: Map<String, String>): Result<Unit> {
        if (orders.isEmpty()) return Result.success(Unit)
        val bySecret = orders.mapNotNull { (id, order) ->
            find(id)?.secret?.let { secret -> normalizeTotpSecret(secret) to order }
        }.toMap()
        writeLoginOrders(vaultRepository, bySecret)
        for ((id, order) in orders) {
            val entry = find(id)
            if (entry != null && entry.order != order) {
                val saved = save(id, entry.toDraft().copy(order = order))
                if (saved.isFailure) return saved
            }
        }
        return Result.success(Unit)
    }

    /**
     * Selected group chip on this device. Null is 全部. An empty string is 未分组.
     */
    fun readSelectedGroup(): String? {
        val userId = activeUnlockedUserId() ?: return null
        return diskSource.readSelectedGroup(userId)
    }

    /**
     * Stores the selected group chip on this device. Nothing is uploaded.
     */
    fun writeSelectedGroup(id: String?) {
        val userId = activeUnlockedUserId() ?: return
        diskSource.writeSelectedGroup(userId, id)
    }

    /**
     * Adds a group to the hidden catalog entry.
     */
    suspend fun createGroup(name: String): Result<Unit> {
        val cleaned = normalizeGroupName(name) ?: return groupNameFailure()
        val (catalog, groups) = readGroupCatalog(mutableEntries.value.entries)
        if (groupNameTaken(groups, cleaned)) return groupNameFailure()
        val created = AuthenticatorGroupRecord(
            id = java.util.UUID.randomUUID().toString(),
            name = cleaned,
            order = nextGroupOrder(groups),
        )
        return writeCatalog(catalog, groups + created)
    }

    /**
     * Renames a group. Unknown keys on that group stay.
     */
    suspend fun renameGroup(id: String, name: String): Result<Unit> {
        val cleaned = normalizeGroupName(name) ?: return groupNameFailure()
        val (catalog, groups) = readGroupCatalog(mutableEntries.value.entries)
        if (catalog == null || groups.none { it.id == id }) {
            return Result.failure(IllegalStateException("找不到这个分组"))
        }
        if (groupNameTaken(groups, cleaned, id)) return groupNameFailure()
        return writeCatalog(
            catalog,
            groups.map { group -> if (group.id == id) group.copy(name = cleaned) else group },
        )
    }

    /**
     * Reorders groups with the same midpoint rules as entry order.
     */
    suspend fun moveGroup(id: String, destinationIndex: Int): Result<Unit> {
        val (catalog, groups) = readGroupCatalog(mutableEntries.value.entries)
        val next = reorderGroupRecords(groups, id, destinationIndex) ?: return Result.success(Unit)
        if (catalog == null) return Result.success(Unit)
        return writeCatalog(catalog, next)
    }

    /**
     * Removes the group. Its entries stay and show under 未分组.
     */
    suspend fun deleteGroup(id: String): Result<Unit> {
        val probe = listOf(AuthenticatorGroupRecord(id, id, 0.0))
        val members = mutableEntries.value.entries.filter { entry ->
            !isGroupCatalog(entry) && groupIdOf(entry, probe) == id
        }
        for (member in members) {
            val cleared = setEntryGroup(member.id, null)
            if (cleared.isFailure) return cleared
        }
        val (catalog, groups) = readGroupCatalog(mutableEntries.value.entries)
        if (catalog == null) return Result.success(Unit)
        return writeCatalog(catalog, groups.filter { it.id != id })
    }

    /**
     * Sets [groupId], or clears it when null or unknown. Order is left alone.
     */
    suspend fun setEntryGroup(entryId: String, groupId: String?): Result<Unit> {
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        if (entry.undecryptable || isGroupCatalog(entry)) return Result.success(Unit)
        val groups = readGroupCatalog(mutableEntries.value.entries).second
        val next = groupId?.takeIf { id -> groups.any { it.id == id } }
        if (groupIdOf(entry, groups) == next) return Result.success(Unit)
        return save(
            entryId,
            entry.toDraft().copy(
                extras = notesExtrasWithGroup(entry.extras, next),
                extrasProvided = true,
            ),
        )
    }

    /**
     * Moves one entry into a group and writes the order values from that drop.
     */
    suspend fun placeInGroup(
        entryId: String,
        groupId: String?,
        orders: Map<String, String>,
    ): Result<Unit> {
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        val groups = readGroupCatalog(mutableEntries.value.entries).second
        val next = groupId?.takeIf { id -> groups.any { it.id == id } }
        val saved = save(
            entryId,
            entry.toDraft().copy(
                order = orders[entryId] ?: entry.order,
                extras = notesExtrasWithGroup(entry.extras, next),
                extrasProvided = true,
            ),
        )
        if (saved.isFailure) return saved
        return applyOrders(orders.filterKeys { it != entryId })
    }

    /**
     * Imports a supported export or otpauth text and saves each new entry.
     */
    suspend fun importText(text: String): Result<Int> {
        val parsed = parseAuthenticatorImport(text)
        if (parsed.encrypted) {
            return Result.failure(IllegalArgumentException("这份备份是加密的，请先导出未加密文件"))
        }
        if (parsed.entries.isEmpty()) {
            return Result.failure(IllegalArgumentException("没有可导入的验证码"))
        }
        parsed.entries.forEach { draft ->
            val saved = save(entryId = null, draft = draft)
            if (saved.isFailure) {
                return Result.failure(
                    saved.exceptionOrNull() ?: IllegalStateException("没有导入"),
                )
            }
        }
        return Result.success(parsed.entries.size)
    }

    /**
     * Plaintext export of the live, non-trashed entries.
     */
    fun exportJson(): String = buildAuthenticatorExport(mutableEntries.value.entries)

    /**
     * Current code for the single authenticator that matches [url], if there is one.
     */
    fun codeForUrl(url: String, nowMs: Long): String? {
        val entry = bestAuthenticatorForUrl(mutableEntries.value.entries, url) ?: return null
        return currentCode(entry, nowMs)
    }

    /**
     * Copies the current code and, for HOTP, advances the counter when online.
     */
    suspend fun consumeCode(entryId: String, nowMs: Long): String? {
        val entry = find(entryId) ?: return null
        val code = currentCode(entry, nowMs) ?: return null
        val userId = activeUnlockedUserId()
        if (userId != null) {
            val recent = rememberRecentId(diskSource.readRecent(userId), entryId)
            diskSource.writeRecent(userId, recent)
            mutableEntries.value = mutableEntries.value.copy(recentIds = recent)
        }
        if (entryKind(entry.kind, entry.digits) == AuthenticatorKind.HOTP &&
            mutableEntries.value.editable
        ) {
            save(entryId, entry.toDraft().copy(counter = entry.counter + 1))
        }
        return code
    }

    /**
     * Asks the list to show [message] after a scan is saved.
     */
    fun publishScanNotice(message: String) {
        mutableScanNotice.value = message
    }

    /**
     * Clears the scan notice so it is not shown again.
     */
    fun consumeScanNotice() {
        mutableScanNotice.value = null
    }

    /**
     * Holds a draft produced by the scanner until the edit screen reads it.
     */
    fun stashDraft(draft: AuthenticatorDraft) {
        stashedDraft = draft
    }

    /**
     * Returns and clears the stashed draft.
     */
    fun consumeStash(): AuthenticatorDraft? = stashedDraft.also { stashedDraft = null }

    /**
     * Creates an MCP token, wraps it with the user key, and returns the plaintext once.
     */
    suspend fun createMcpToken(): Result<String> = issueToken(rotate = false)

    /**
     * Rotates the MCP token and rewraps opted-in entries when the old token is still known.
     */
    suspend fun rotateMcpToken(): Result<String> = issueToken(rotate = true)

    /**
     * Revokes the MCP token.
     */
    suspend fun revokeMcpToken(): Result<Unit> {
        mutableMcp.value = mutableMcp.value.copy(busy = true, revealedToken = null)
        val result = service.revokeMcpToken()
        mcpToken = null
        mcpSalt = null
        refresh()
        return result
    }

    /**
     * Opts an authenticator entry into MCP, or removes it when [enabled] is false.
     */
    suspend fun setMcp(entryId: String, enabled: Boolean, alias: String): Result<Unit> {
        val userId = activeUnlockedUserId()
            ?: return Result.failure(IllegalStateException("请先解锁"))
        if (!enabled) {
            return service.deleteMcpEntry(SOURCE, entryId).onSuccess { refresh() }
        }
        val entry = find(entryId) ?: return Result.failure(IllegalStateException("找不到这条验证码"))
        if (entryKind(entry.kind, entry.digits) == AuthenticatorKind.HOTP) {
            return Result.failure(IllegalArgumentException("计数型验证码不能交给 MCP"))
        }
        val normalized = normalizeAlias(alias)
            ?: return Result.failure(IllegalArgumentException("别名使用小写字母、数字、点、下划线或短横线"))
        val token = mcpToken ?: return Result.failure(IllegalStateException("请先生成访问令牌"))
        val salt = mcpSalt ?: return Result.failure(IllegalStateException("请先生成访问令牌"))
        val key = deriveMcpKey(token, salt)
        val body = McpEntryRequestJson(
            alias = normalized,
            secretCt = seal(key, userId, entryId, normalized, "secret", entry.secret),
            issuerCt = entry.issuer.takeIf { it.isNotBlank() }?.let {
                seal(key, userId, entryId, normalized, "issuer", it)
            },
            accountCt = entry.name.takeIf { it.isNotBlank() }?.let {
                seal(key, userId, entryId, normalized, "account", it)
            },
            hostCt = entry.host.takeIf { it.isNotBlank() }?.let {
                seal(key, userId, entryId, normalized, "host", it)
            },
            algorithm = entry.algorithm.name,
            digits = entry.digits,
            period = entry.period,
            steam = entryKind(entry.kind, entry.digits) == AuthenticatorKind.STEAM,
        )
        return service.putMcpEntry(SOURCE, entryId, body).onSuccess { refresh() }.map { }
    }

    /**
     * Clears the one-time token from the screen state. The plaintext is not stored.
     */
    fun dismissRevealedToken() {
        mutableMcp.value = mutableMcp.value.copy(revealedToken = null)
    }

    private suspend fun issueToken(rotate: Boolean): Result<String> {
        val userId = activeUnlockedUserId()
            ?: return Result.failure(IllegalStateException("请先解锁"))
        mutableMcp.value = mutableMcp.value.copy(busy = true, message = null)
        val previousToken = mcpToken
        val previousSalt = mcpSalt
        val issued = if (rotate) {
            service.rotateMcpToken(LABEL)
        } else {
            service.createMcpToken(LABEL)
        }
        return issued.fold(
            onSuccess = { token ->
                storeIssuedToken(userId, token)
                if (rotate && previousToken != null && previousSalt != null) {
                    rewrap(userId, token)
                }
                refresh()
                Result.success(token.token)
            },
            onFailure = { error ->
                mutableMcp.value = mutableMcp.value.copy(
                    busy = false,
                    message = if (error.httpStatusCode() == NOT_FOUND) {
                        "服务器没有打开 MCP。"
                    } else {
                        "访问令牌没有生成。"
                    },
                )
                Result.failure(error)
            },
        )
    }

    private suspend fun storeIssuedToken(userId: String, issued: McpIssuedTokenJson) {
        mcpToken = issued.token
        mcpSalt = issued.keySalt
        val wrapped = encryptText(userId, issued.token)
        service.putMcpTokenEnc(wrapped.text)
        mutableMcp.value = mutableMcp.value.copy(
            configured = true,
            revealedToken = issued.token,
            busy = false,
            message = null,
        )
    }

    private suspend fun rewrap(
        userId: String,
        issued: McpIssuedTokenJson,
    ) {
        val summaries = service.listMcpEntries().getOrNull().orEmpty()
        if (summaries.isEmpty()) return
        val newKey = deriveMcpKey(issued.token, issued.keySalt)
        summaries.forEach { summary ->
            rewrapOne(userId, newKey, summary)
        }
    }

    private suspend fun rewrapOne(
        userId: String,
        newKey: ByteArray,
        summary: McpEntrySummaryJson,
    ) {
        val entry = find(summary.sourceId) ?: return
        val alias = summary.alias
        val body = McpEntryRequestJson(
            alias = alias,
            secretCt = seal(newKey, userId, summary.sourceId, alias, "secret", entry.secret),
            issuerCt = entry.issuer.takeIf { it.isNotBlank() }?.let {
                seal(newKey, userId, summary.sourceId, alias, "issuer", it)
            },
            accountCt = entry.name.takeIf { it.isNotBlank() }?.let {
                seal(newKey, userId, summary.sourceId, alias, "account", it)
            },
            hostCt = entry.host.takeIf { it.isNotBlank() }?.let {
                seal(newKey, userId, summary.sourceId, alias, "host", it)
            },
            algorithm = summary.algorithm,
            digits = summary.digits,
            period = summary.period,
            steam = summary.steam,
        )
        service.putMcpEntry(summary.source, summary.sourceId, body)
    }

    private fun seal(
        key: ByteArray,
        userId: String,
        sourceId: String,
        alias: String,
        field: String,
        value: String,
    ): String {
        val nonce = ByteArray(NONCE_SIZE).also { SecureRandom().nextBytes(it) }
        return sealField(
            key = key,
            aad = mcpAad(userId, SOURCE, sourceId, alias, field),
            plaintext = value,
            nonce = nonce,
        )
    }

    private suspend fun refreshMcpLocked(userId: String) {
        val status = service.mcpStatus()
        status.fold(
            onSuccess = { body ->
                mcpSalt = body.keySalt
                mcpToken = body.tokenEnc?.let {
                    decryptText(userId, it).text.takeIf { text -> text.isNotEmpty() }
                }
                val aliases = service.listMcpEntries().getOrNull().orEmpty()
                    .filter { it.source == SOURCE }
                    .associate { it.sourceId to it.alias }
                mutableMcp.value = mutableMcp.value.copy(
                    supported = true,
                    configured = body.configured,
                    revoked = body.revoked,
                    label = body.label,
                    busy = false,
                    message = null,
                )
                mutableEntries.value = mutableEntries.value.copy(mcpAliases = aliases)
            },
            onFailure = { error ->
                mutableMcp.value = if (error.httpStatusCode() == NOT_FOUND) {
                    McpAccessState(supported = false, message = "服务器没有打开 MCP。")
                } else {
                    mutableMcp.value.copy(busy = false, message = "MCP 状态没有读到。")
                }
            },
        )
    }

    private suspend fun mutate(
        entryId: String?,
        draft: AuthenticatorDraft,
        sortOrder: Int,
        refreshAfter: Boolean = true,
    ): Result<Unit> {
        val userId = activeUnlockedUserId()
            ?: return Result.failure(IllegalStateException("请先解锁"))
        if (!mutableEntries.value.editable && mutableEntries.value.entries.isNotEmpty()) {
            return Result.failure(IllegalStateException("离线时不能修改"))
        }
        val existing = entryId?.let { find(it) }
        val body = toRequest(
            userId = userId,
            draft = draft,
            sortOrder = sortOrder,
            clientId = if (entryId.isNullOrBlank()) {
                java.util.UUID.randomUUID().toString()
            } else {
                null
            },
            revisionDate = draft.baseRevision ?: existing?.revisionDate,
            keptOrder = draft.order ?: existing?.order,
            extras = if (draft.extrasProvided) {
                draft.extras
            } else {
                existing?.extras ?: JsonObject(emptyMap())
            },
        )
        val result = if (entryId.isNullOrBlank()) {
            service.createEntry(body)
        } else {
            service.updateEntry(entryId, body)
        }
        return result.fold(
            onSuccess = {
                if (refreshAfter) refresh()
                Result.success(Unit)
            },
            onFailure = { error -> saveFailure(error) },
        )
    }

    private suspend fun saveFailure(error: Throwable): Result<Unit> {
        if (error.httpStatusCode() == NOT_FOUND) {
            return Result.failure(IllegalStateException("这台服务器还没有验证器同步。"))
        }
        if (error.httpStatusCode() == CONFLICT) {
            refresh()
            return Result.failure(
                IllegalStateException("这条验证码刚在别的设备上改过，已重新加载，没有覆盖。"),
            )
        }
        if (isOffline(error)) {
            return Result.failure(IllegalStateException("当前离线，没有保存。"))
        }
        val text = error.userFriendlyMessage
        return Result.failure(
            if (text.isNullOrBlank()) error else IllegalStateException(text, error),
        )
    }

    private suspend fun publishRows(
        userId: String,
        rows: List<AuthenticatorEntryJson>,
        status: AuthenticatorSyncStatus,
        message: String?,
    ) {
        lastRows = rows
        val orders = loginOrdersBySecret(vaultRepository)
        val views = rows.map { decryptRow(userId, it) }.withCipherOrders(orders)
        val logins = currentLogins()
        serverEntries = views
        val prepared = syncLinks(views, logins, status)
        serverEntries = prepared
        val visible = projectAuthenticatorEntries(prepared, logins).withCipherOrders(orders)
        val syncedAt = if (status == AuthenticatorSyncStatus.READY) {
            System.currentTimeMillis()
        } else {
            mutableEntries.value.syncedAtMillis
        }
        mutableEntries.value = AuthenticatorSnapshot(
            status = status,
            entries = visible,
            recentIds = diskSource.readRecent(userId),
            mcpAliases = mutableEntries.value.mcpAliases,
            message = message,
            editable = status == AuthenticatorSyncStatus.READY,
            syncedAtMillis = syncedAt,
        )
    }

    private suspend fun republishLinks() {
        if (applyingLinks) return
        val userId = activeUnlockedUserId() ?: return
        val rows = lastRows ?: return
        val snapshot = mutableEntries.value
        if (
            snapshot.status != AuthenticatorSyncStatus.READY &&
            snapshot.status != AuthenticatorSyncStatus.OFFLINE
        ) {
            return
        }
        mutex.withLock {
            publishRows(userId, rows, snapshot.status, snapshot.message)
        }
    }

    private suspend fun syncLinks(
        views: List<AuthenticatorEntryView>,
        logins: List<LinkedLogin>,
        status: AuthenticatorSyncStatus,
    ): List<AuthenticatorEntryView> {
        if (status != AuthenticatorSyncStatus.READY || applyingLinks) return views
        val writes = planLinkWrites(views, logins)
        if (writes.isEmpty()) return views
        applyingLinks = true
        var working = views
        try {
            for (write in writes) {
                val entry = working.firstOrNull { it.id == write.id } ?: continue
                val updated = applyLinkWrite(entry, write)
                val pushed = mutate(
                    entryId = entry.id,
                    draft = entry.toDraft().copy(
                        name = updated.name,
                        issuer = updated.issuer,
                        secret = updated.secret,
                        algorithm = updated.algorithm,
                        digits = updated.digits,
                        period = updated.period,
                        kind = updated.kind,
                        extras = updated.extras,
                        extrasProvided = true,
                        baseRevision = entry.revisionDate,
                    ),
                    sortOrder = entry.sortOrder,
                    refreshAfter = false,
                )
                if (pushed.isSuccess) {
                    working = working.map { if (it.id == entry.id) updated else it }
                    serverEntries = working
                }
            }
            activeUnlockedUserId()?.let { userId -> relist(userId) }?.let { fresh ->
                working = fresh
            }
        } finally {
            applyingLinks = false
        }
        return working
    }

    private suspend fun relist(userId: String): List<AuthenticatorEntryView>? {
        val listed = service.listEntries().getOrNull() ?: return null
        diskSource.writeCache(userId, json.encodeToString(listed))
        lastRows = listed
        return listed
            .map { decryptRow(userId, it) }
            .withCipherOrders(loginOrdersBySecret(vaultRepository))
    }

    private fun currentLogins(): List<LinkedLogin> {
        val data = vaultRepository.decryptCipherListResultStateFlow.value.data ?: return emptyList()
        return data.successes.mapNotNull { cipher ->
            if (cipher.type !is CipherListViewType.Login || !cipher.isActive) return@mapNotNull null
            val id = cipher.id ?: return@mapNotNull null
            val totp = cipher.login?.totp?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            LinkedLogin(
                id = id,
                name = cipher.name,
                username = cipher.login?.username.orEmpty(),
                totp = totp,
            )
        }
    }

    private suspend fun storeLoginTotp(cipherId: String, uri: String?): Result<Unit> {
        val loaded = vaultRepository.getCipher(cipherId)
        val cipher = (loaded as? GetCipherResult.Success)?.cipherView
            ?: return Result.failure(IllegalStateException("找不到这条登录"))
        val login = cipher.login ?: return Result.failure(IllegalStateException("找不到这条登录"))
        if (login.totp == uri) return Result.success(Unit)
        val updated = cipher.copy(login = login.copy(totp = uri))
        return when (val result = vaultRepository.updateCipher(cipherId, updated)) {
            UpdateCipherResult.Success -> Result.success(Unit)
            is UpdateCipherResult.Error -> Result.failure(
                IllegalStateException(
                    result.errorMessage ?: "没有写回登录",
                    result.error,
                ),
            )
        }
    }

    private suspend fun saveProjected(cipherId: String, draft: AuthenticatorDraft): Result<Unit> {
        val uri = draftUri(draft)
        val stored = storeLoginTotp(cipherId, uri)
        if (stored.isFailure) return stored
        val donor = donorFor(cipherId, normalizeTotpSecret(draft.secret))
        if (donor != null) {
            val extras = (if (draft.extrasProvided) draft.extras else donor.extras)
                .withLoginLink(cipherId)
            val pushed = mutate(
                entryId = donor.id,
                draft = draft.copy(
                    extras = extras,
                    extrasProvided = true,
                    baseRevision = donor.revisionDate,
                    deletedAt = donor.deletedAt,
                ),
                sortOrder = donor.sortOrder,
                refreshAfter = false,
            )
            if (pushed.isFailure) return pushed
        }
        refresh()
        return Result.success(Unit)
    }

    private suspend fun clearDonorLink(donor: AuthenticatorEntryView): Result<Unit> =
        mutate(
            entryId = donor.id,
            draft = donor.toDraft().copy(
                extras = donor.extras.withLoginLink(null),
                extrasProvided = true,
                baseRevision = donor.revisionDate,
            ),
            sortOrder = donor.sortOrder,
            refreshAfter = false,
        )

    /**
     * Stores a copy that is no longer tied to the login.
     *
     * A missing authenticator API is success with an explanation,
     * so the login can still be cleared.
     */
    private suspend fun standaloneCopy(parts: LoginTotpParts): Result<String?> {
        val created = mutate(
            entryId = null,
            draft = AuthenticatorDraft(
                name = parts.account,
                issuer = parts.issuer,
                secret = parts.secret,
                algorithm = parts.algorithm,
                digits = parts.digits,
                period = parts.period,
                kind = parts.kind,
                counter = parts.counter,
                extras = JsonObject(emptyMap()),
                extrasProvided = true,
            ),
            sortOrder = serverEntries.size,
            refreshAfter = false,
        )
        if (created.isSuccess) return Result.success(null)
        val error = created.exceptionOrNull() ?: IllegalStateException("没有留下验证码")
        if (error.message == "这台服务器还没有验证器同步。") {
            return Result.success("这台服务器还没有验证器同步，验证码已从登录上移除。")
        }
        return Result.failure(error)
    }

    private fun failureOf(result: Result<*>): Result<String?> {
        val error = result.exceptionOrNull() ?: IllegalStateException("没有解除关联")
        return Result.failure(error)
    }

    private fun donorFor(cipherId: String, secret: String?): AuthenticatorEntryView? {
        val linked = serverEntries.firstOrNull {
            projectedCipherId(it.id) == null && it.extras.loginLink() == cipherId
        }
        if (linked != null) return linked
        val normalized = secret?.let { normalizeTotpSecret(it) }.orEmpty()
        if (normalized.isEmpty()) return null
        return serverEntries.firstOrNull {
            projectedCipherId(it.id) == null &&
                !isGroupCatalog(it) &&
                normalizeTotpSecret(it.secret) == normalized
        }
    }

    private suspend fun decryptRow(
        userId: String,
        row: AuthenticatorEntryJson,
    ): AuthenticatorEntryView {
        val name = decryptText(userId, row.name)
        val secret = decryptText(userId, row.secret)
        val issuer = decryptText(userId, row.issuer)
        val notes = decryptText(userId, row.notes)
        val failed = name.failed || secret.failed
        val split = splitAuthenticatorNotes(notes.text)
        val kind = kindFromStored(split.meta, split.hasTrailer, row.digits)
        return AuthenticatorEntryView(
            id = row.id,
            name = if (failed) "无法解密" else name.text,
            issuer = issuer.text,
            secret = secret.text,
            algorithm = normalizeAlgorithm(row.algorithm),
            digits = row.digits,
            period = row.period,
            notes = split.text,
            favorite = row.favorite,
            sortOrder = row.sortOrder,
            revisionDate = row.revisionDate,
            creationDate = row.creationDate,
            undecryptable = failed,
            kind = kind,
            host = split.meta.host,
            tags = split.meta.tags,
            counter = split.meta.counter,
            deletedAt = split.meta.deletedAt,
            order = split.meta.order,
            extras = split.extras,
        )
    }

    private suspend fun toRequest(
        userId: String,
        draft: AuthenticatorDraft,
        sortOrder: Int,
        clientId: String?,
        revisionDate: String?,
        keptOrder: String?,
        extras: JsonObject,
    ): AuthenticatorEntryRequestJson {
        val kind = entryKind(draft.kind, draft.digits)
        val digits = if (kind == AuthenticatorKind.STEAM) STEAM_DIGITS else draft.digits
        val meta = AuthenticatorMeta(
            kind = kind,
            host = draft.host.trim(),
            tags = draft.tags,
            counter = draft.counter,
            deletedAt = draft.deletedAt,
            order = keptOrder,
        )
        val notes = joinAuthenticatorNotes(draft.notes, meta, digits, extras)
        val name = draft.name.ifBlank { draft.issuer.ifBlank { "验证码" } }
        return AuthenticatorEntryRequestJson(
            name = encryptText(userId, name).text,
            issuer = draft.issuer.trim().takeIf { it.isNotEmpty() }
                ?.let { encryptText(userId, it).text },
            secret = encryptText(userId, normalizeTotpSecret(draft.secret)).text,
            algorithm = draft.algorithm.name,
            digits = digits,
            period = draft.period.coerceAtLeast(1),
            notes = notes.takeIf { it.isNotEmpty() }?.let { encryptText(userId, it).text },
            favorite = draft.favorite,
            sortOrder = sortOrder,
            id = clientId,
            revisionDate = revisionDate?.takeIf { it.isNotBlank() },
        )
    }

    private suspend fun writeCatalog(
        existing: AuthenticatorEntryView?,
        groups: List<AuthenticatorGroupRecord>,
    ): Result<Unit> {
        val extras = catalogExtras(groups, existing?.extras ?: JsonObject(emptyMap()))
        val draft = if (existing == null) {
            AuthenticatorDraft(
                name = GROUP_CATALOG_NAME,
                issuer = "",
                secret = GROUP_CATALOG_SECRET,
                notes = "",
                extras = extras,
                extrasProvided = true,
            )
        } else {
            existing.toDraft().copy(notes = "", extras = extras, extrasProvided = true)
        }
        return save(existing?.id, draft)
    }

    private fun groupNameFailure(): Result<Unit> =
        Result.failure(IllegalArgumentException("分组名称不能重复，并且要在 1 到 40 个字以内"))

    private fun isOffline(error: Throwable): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is java.io.IOException) return true
            current = current.cause
        }
        return false
    }

    private suspend fun encryptText(userId: String, value: String): DecryptedText {
        if (value.isEmpty()) return DecryptedText("", false)
        val encrypted = vaultSdkSource.encryptFolder(
            userId = userId,
            folder = FolderView(id = null, name = value, revisionDate = Instant.EPOCH),
        )
        return encrypted.fold(
            onSuccess = { DecryptedText(it.name, false) },
            onFailure = { throw it },
        )
    }

    private suspend fun decryptText(userId: String, value: String?): DecryptedText {
        if (value.isNullOrBlank()) return DecryptedText("", false)
        return vaultSdkSource.decryptFolder(
            userId = userId,
            folder = Folder(id = null, name = value, revisionDate = Instant.EPOCH),
        ).fold(
            onSuccess = { DecryptedText(it.name, false) },
            onFailure = { DecryptedText("", true) },
        )
    }

    private fun find(entryId: String): AuthenticatorEntryView? =
        mutableEntries.value.entries.firstOrNull { it.id == entryId }
            ?: serverEntries.firstOrNull { it.id == entryId }

    private fun activeUnlockedUserId(): String? {
        val userId = authRepository.userStateFlow.value?.activeUserId ?: return null
        return userId.takeIf { vaultLockManager.isVaultUnlocked(userId) }
    }

    private fun clearSecrets() {
        mcpToken = null
        mcpSalt = null
        lastRows = null
        serverEntries = emptyList()
        mutableOpen.value = null
        mutableEntries.value = AuthenticatorSnapshot(status = AuthenticatorSyncStatus.LOCKED)
        mutableMcp.value = McpAccessState()
    }

    private fun AuthenticatorDraft.sortOrderOrZero(entryId: String?): Int {
        if (entryId.isNullOrBlank()) return mutableEntries.value.entries.size
        return find(entryId)?.sortOrder ?: 0
    }

    private fun AuthenticatorEntryView.toDraft(
        deletedAt: String? = this.deletedAt,
    ): AuthenticatorDraft =
        AuthenticatorDraft(
            name = name,
            issuer = issuer,
            secret = secret,
            algorithm = algorithm,
            digits = digits,
            period = period,
            notes = notes,
            favorite = favorite,
            kind = kind,
            host = host,
            tags = tags,
            counter = counter,
            deletedAt = deletedAt,
            order = order,
            extras = extras,
        )

    private data class DecryptedText(val text: String, val failed: Boolean)

    private companion object {
        const val SOURCE: String = "authenticator"
        const val LABEL: String = "android"
        const val NOT_FOUND: Int = 404
        const val CONFLICT: Int = 409
        const val NONCE_SIZE: Int = 12
    }
}
