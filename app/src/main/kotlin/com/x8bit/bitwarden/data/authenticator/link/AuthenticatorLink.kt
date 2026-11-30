@file:Suppress("TooManyFunctions")

package com.x8bit.bitwarden.data.authenticator.link

import com.x8bit.bitwarden.data.authenticator.group.isGroupCatalog
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorAlgorithm
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorDraft
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorKind
import com.x8bit.bitwarden.data.authenticator.model.DEFAULT_DIGITS
import com.x8bit.bitwarden.data.authenticator.model.DEFAULT_PERIOD
import com.x8bit.bitwarden.data.authenticator.model.STEAM_DIGITS
import com.x8bit.bitwarden.data.authenticator.order.totpSecretKey
import com.x8bit.bitwarden.data.authenticator.otp.normalizeTotpSecret
import com.x8bit.bitwarden.data.authenticator.otp.parseOtpAuthUri
import com.x8bit.bitwarden.data.authenticator.otp.toOtpAuthUri
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull

/** Trailer key shared with the browser extension. */
const val LOGIN_LINK_KEY: String = "zh.totp.login"

/** Prefix for a projected login row. This id is never sent to `/api/authenticator`. */
const val PROJECTED_PREFIX: String = "cipher-"

/**
 * A login cipher that may contribute a verification code.
 */
data class LinkedLogin(
    val id: String,
    val name: String,
    val username: String,
    val totp: String,
)

/**
 * Secret and display fields parsed from [LinkedLogin.totp].
 */
data class LoginTotpParts(
    val secret: String,
    val account: String,
    val issuer: String,
    val algorithm: AuthenticatorAlgorithm,
    val digits: Int,
    val period: Int,
    val kind: AuthenticatorKind,
    val counter: Long,
    val uri: String,
)

/**
 * One planned write to a standalone authenticator row. Null fields stay as they are.
 */
data class LinkWrite(
    val id: String,
    val extras: JsonObject,
    val secret: String? = null,
    val name: String? = null,
    val issuer: String? = null,
    val algorithm: AuthenticatorAlgorithm? = null,
    val digits: Int? = null,
    val period: Int? = null,
    val kind: AuthenticatorKind? = null,
)

/**
 * Cipher id carried by a projected row, or null for a real authenticator id.
 */
fun projectedCipherId(entryId: String): String? =
    entryId
        .takeIf { it.startsWith(PROJECTED_PREFIX) }
        ?.removePrefix(PROJECTED_PREFIX)
        ?.takeIf { it.isNotEmpty() }

/**
 * Row id for a login that is shown in the authenticator list.
 */
fun projectedEntryId(cipherId: String): String = PROJECTED_PREFIX + cipherId

/**
 * `zh.totp.login` on a standalone row, when it names a cipher.
 */
fun JsonObject.loginLink(): String? =
    (this[LOGIN_LINK_KEY] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

/**
 * Copies every trailer key and sets or clears [LOGIN_LINK_KEY].
 */
fun JsonObject.withLoginLink(cipherId: String?): JsonObject = buildJsonObject {
    for ((key, value) in this@withLoginLink) {
        if (key != LOGIN_LINK_KEY) put(key, value)
    }
    if (!cipherId.isNullOrBlank()) put(LOGIN_LINK_KEY, JsonPrimitive(cipherId))
}

/**
 * Parses a login TOTP into the fields the authenticator list shows.
 * Accepts an otpauth URI, a steam URI, or raw Base32 of at least 8 characters.
 */
fun loginTotpParts(login: LinkedLogin): LoginTotpParts? {
    val raw = login.totp.trim()
    if (raw.isEmpty()) return null
    parseOtpAuthUri(raw)?.let { parsed ->
        return LoginTotpParts(
            secret = parsed.secret,
            account = parsed.name.ifBlank { login.username.ifBlank { login.name } },
            issuer = parsed.issuer.ifBlank { login.name },
            algorithm = parsed.algorithm,
            digits = parsed.digits,
            period = parsed.period,
            kind = parsed.kind,
            counter = parsed.counter,
            uri = raw,
        )
    }
    val secret = totpSecretKey(raw) ?: return null
    val kind = if (raw.startsWith("steam://", ignoreCase = true)) {
        AuthenticatorKind.STEAM
    } else {
        AuthenticatorKind.TOTP
    }
    val account = login.username.ifBlank { login.name }.ifBlank { "验证码" }
    val issuer = login.name
    val digits = if (kind == AuthenticatorKind.STEAM) STEAM_DIGITS else DEFAULT_DIGITS
    val view = shellEntry(
        name = account,
        issuer = issuer,
        secret = secret,
        kind = kind,
        digits = digits,
    )
    return LoginTotpParts(
        secret = secret,
        account = account,
        issuer = issuer,
        algorithm = AuthenticatorAlgorithm.SHA1,
        digits = digits,
        period = DEFAULT_PERIOD,
        kind = kind,
        counter = 0,
        uri = toOtpAuthUri(view),
    )
}

/**
 * otpauth URI for a draft. An otpauth value pasted by the user keeps its own account.
 */
fun authenticatorUri(
    raw: String,
    account: String,
    issuer: String,
): String? = loginTotpParts(
    LinkedLogin(id = "", name = issuer, username = account, totp = raw),
)?.uri

/**
 * otpauth URI for an edited authenticator row.
 */
fun draftUri(draft: AuthenticatorDraft): String = toOtpAuthUri(
    shellEntry(
        name = draft.name.ifBlank { draft.issuer.ifBlank { "验证码" } },
        issuer = draft.issuer,
        secret = normalizeTotpSecret(draft.secret),
        kind = draft.kind,
        digits = draft.digits,
        algorithm = draft.algorithm,
        period = draft.period,
        counter = draft.counter,
    ),
)

/**
 * Writes planned for this refresh. Rows are not deleted.
 * A secret shared by two logins hides the standalone row and does not stamp it.
 */
@Suppress("CyclomaticComplexMethod", "LongMethod")
fun planLinkWrites(
    rows: List<AuthenticatorEntryView>,
    logins: List<LinkedLogin>,
): List<LinkWrite> {
    val shown = logins.mapNotNull { login -> loginTotpParts(login)?.let { login to it } }
    val byId = shown.associateBy { it.first.id }
    val bySecret = shown.groupBy { it.second.secret }
    return rows.mapNotNull { row ->
        if (row.undecryptable || isGroupCatalog(row)) return@mapNotNull null
        val link = row.extras.loginLink()
        val secret = normalizeTotpSecret(row.secret)
        val linked = link?.let { byId[it] }
        if (!link.isNullOrBlank() && linked == null) {
            clearedOrStamped(row, secret, bySecret)
        } else if (linked != null) {
            rewriteFromLogin(row, secret, linked.second)
        } else if (row.deletedAt != null) {
            null
        } else {
            stampSingleMatch(row, secret, bySecret)
        }
    }
}

/**
 * Applies [write] onto [entry].
 */
fun applyLinkWrite(entry: AuthenticatorEntryView, write: LinkWrite): AuthenticatorEntryView =
    entry.copy(
        extras = write.extras,
        secret = write.secret ?: entry.secret,
        name = write.name ?: entry.name,
        issuer = write.issuer ?: entry.issuer,
        algorithm = write.algorithm ?: entry.algorithm,
        digits = write.digits ?: entry.digits,
        period = write.period ?: entry.period,
        kind = write.kind ?: entry.kind,
    )

/**
 * Rows the list shows: catalog, undecryptable, standalone codes that are not
 * covered by a login, and one projected row per login that has a usable TOTP.
 */
fun projectAuthenticatorEntries(
    rows: List<AuthenticatorEntryView>,
    logins: List<LinkedLogin>,
): List<AuthenticatorEntryView> {
    val shown = logins.mapNotNull { login -> loginTotpParts(login)?.let { login to it } }
    val shownIds = shown.map { it.first.id }.toSet()
    val shownSecrets = shown.map { it.second.secret }.toSet()
    val hidden = rows.filter { hidesStandalone(it, shownIds, shownSecrets) }
    val projected = shown.map { (login, parts) ->
        val donor = hidden.firstOrNull { it.extras.loginLink() == login.id && it.deletedAt == null }
            ?: hidden.firstOrNull {
                it.deletedAt == null && normalizeTotpSecret(it.secret) == parts.secret
            }
            ?: hidden.firstOrNull { normalizeTotpSecret(it.secret) == parts.secret }
        projectLogin(login, parts, donor)
    }
    return rows.filterNot { hidesStandalone(it, shownIds, shownSecrets) } + projected
}

/**
 * True when this standalone row would repeat a login that is already shown.
 */
fun hidesStandalone(
    row: AuthenticatorEntryView,
    shownIds: Set<String>,
    shownSecrets: Set<String>,
): Boolean {
    if (row.undecryptable || isGroupCatalog(row)) return false
    val link = row.extras.loginLink()
    if (link != null && link in shownIds) return true
    val secret = normalizeTotpSecret(row.secret)
    return secret.isNotEmpty() && secret in shownSecrets
}

/**
 * A row may be bound to [cipherId] when it is not already bound to a different login
 * and its secret is not already the TOTP of a different login.
 */
fun canBindToLogin(
    row: AuthenticatorEntryView,
    cipherId: String?,
    logins: List<LinkedLogin>,
): Boolean {
    if (row.undecryptable || isGroupCatalog(row) || row.deletedAt != null) return false
    if (projectedCipherId(row.id) != null) return false
    val link = row.extras.loginLink()
    if (!link.isNullOrBlank() && link != cipherId) return false
    val secret = normalizeTotpSecret(row.secret)
    val taken = logins.any { login ->
        login.id != cipherId && loginTotpParts(login)?.secret == secret
    }
    return !taken
}

private fun clearedOrStamped(
    row: AuthenticatorEntryView,
    secret: String,
    bySecret: Map<String, List<Pair<LinkedLogin, LoginTotpParts>>>,
): LinkWrite {
    val cleared = row.extras.withLoginLink(null)
    val matches = bySecret[secret].orEmpty()
    return if (row.deletedAt == null && matches.size == 1) {
        LinkWrite(id = row.id, extras = cleared.withLoginLink(matches.first().first.id))
    } else {
        LinkWrite(id = row.id, extras = cleared)
    }
}

private fun rewriteFromLogin(
    row: AuthenticatorEntryView,
    secret: String,
    parts: LoginTotpParts,
): LinkWrite? {
    val same = parts.secret == secret &&
        row.name == parts.account &&
        row.issuer == parts.issuer &&
        row.digits == parts.digits &&
        row.period == parts.period &&
        row.kind == parts.kind &&
        row.algorithm == parts.algorithm
    if (same) return null
    return LinkWrite(
        id = row.id,
        extras = row.extras,
        secret = parts.secret,
        name = parts.account,
        issuer = parts.issuer,
        algorithm = parts.algorithm,
        digits = parts.digits,
        period = parts.period,
        kind = parts.kind,
    )
}

private fun stampSingleMatch(
    row: AuthenticatorEntryView,
    secret: String,
    bySecret: Map<String, List<Pair<LinkedLogin, LoginTotpParts>>>,
): LinkWrite? {
    val matches = bySecret[secret].orEmpty()
    if (matches.size != 1 || !row.extras.loginLink().isNullOrBlank()) return null
    return LinkWrite(id = row.id, extras = row.extras.withLoginLink(matches.first().first.id))
}

private fun projectLogin(
    login: LinkedLogin,
    parts: LoginTotpParts,
    donor: AuthenticatorEntryView?,
): AuthenticatorEntryView {
    val base = donor ?: shellEntry(
        name = parts.account,
        issuer = parts.issuer,
        secret = parts.secret,
        kind = parts.kind,
        digits = parts.digits,
        algorithm = parts.algorithm,
        period = parts.period,
        counter = parts.counter,
    )
    return base.copy(
        id = projectedEntryId(login.id),
        name = parts.account,
        issuer = parts.issuer,
        secret = parts.secret,
        algorithm = parts.algorithm,
        digits = parts.digits,
        period = parts.period,
        kind = parts.kind,
        counter = parts.counter,
        deletedAt = null,
        undecryptable = false,
        notes = donor?.notes.orEmpty(),
        favorite = donor?.favorite ?: false,
        order = donor?.order,
        extras = donor?.extras ?: JsonObject(emptyMap()),
    )
}

@Suppress("LongParameterList")
private fun shellEntry(
    name: String,
    issuer: String,
    secret: String,
    kind: AuthenticatorKind,
    digits: Int,
    algorithm: AuthenticatorAlgorithm = AuthenticatorAlgorithm.SHA1,
    period: Int = DEFAULT_PERIOD,
    counter: Long = 0,
): AuthenticatorEntryView = AuthenticatorEntryView(
    id = "",
    name = name,
    issuer = issuer,
    secret = secret,
    algorithm = algorithm,
    digits = digits,
    period = period,
    notes = "",
    favorite = false,
    sortOrder = 0,
    revisionDate = "",
    creationDate = "",
    kind = kind,
    counter = counter,
)
