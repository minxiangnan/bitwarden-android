package com.x8bit.bitwarden.data.auth.repository.util

import com.bitwarden.data.datasource.disk.model.EnvironmentUrlDataJson
import com.bitwarden.network.model.GetTokenResponseJson
import com.bitwarden.network.model.KdfJson
import com.bitwarden.network.model.MasterPasswordUnlockDataJson
import com.bitwarden.network.model.UserDecryptionOptionsJson
import com.bitwarden.network.util.parseJwtTokenDataOrNull
import com.x8bit.bitwarden.data.auth.datasource.disk.model.AccountJson
import com.x8bit.bitwarden.data.auth.datasource.disk.model.ForcePasswordResetReason
import com.x8bit.bitwarden.data.auth.datasource.disk.model.UserStateJson

/**
 * Converts the given [GetTokenResponseJson.Success] to a [UserStateJson], given the following
 * additional information:
 *
 * - the [previousUserState]
 * - the current [environmentUrlData]
 */
fun GetTokenResponseJson.Success.toUserState(
    previousUserState: UserStateJson?,
    environmentUrlData: EnvironmentUrlDataJson,
    passwordPassesPolicy: Boolean,
): UserStateJson {
    val jwtTokenData = requireNotNull(parseJwtTokenDataOrNull(jwtToken = this.accessToken))
    val userId = jwtTokenData.userId

    val account = AccountJson(
        profile = AccountJson.Profile(
            userId = userId,
            email = jwtTokenData.email,
            isEmailVerified = jwtTokenData.isEmailVerified,
            isTwoFactorEnabled = null,
            name = jwtTokenData.name,
            stamp = null,
            organizationId = null,
            avatarColorHex = null,
            hasPremiumPersonally = jwtTokenData.hasPremium,
            hasPremiumFromOrganization = null,
            forcePasswordResetReason = this.toForcePasswordResetReason(
                passwordPassesPolicy = passwordPassesPolicy,
            ),
            kdfType = this.kdfType,
            kdfIterations = this.kdfIterations,
            kdfMemory = this.kdfMemory,
            kdfParallelism = this.kdfParallelism,
            userDecryptionOptions = this.resolvedUserDecryptionOptions(),
            creationDate = null,
        ),
        settings = AccountJson.Settings(
            environmentUrlData = environmentUrlData,
        ),
    )

    // Create a new UserState with the updated info or update the existing one.
    return previousUserState
        ?.copy(
            activeUserId = userId,
            accounts = previousUserState
                .accounts
                .toMutableMap()
                .apply {
                    put(userId, account)
                },
        )
        ?: UserStateJson(
            activeUserId = userId,
            accounts = mapOf(userId to account),
        )
}

/**
 * Decryption options from the login token, with a master-password unlock filled in when a server
 * such as Vaultwarden says the account has a master password but omits `MasterPasswordUnlock`.
 *
 * The legacy token `Key` is that wrapped user key, and the salt is the normalized email. Options
 * that already include an unlock blob, and accounts without a master password, are unchanged.
 */
fun GetTokenResponseJson.Success.resolvedUserDecryptionOptions(): UserDecryptionOptionsJson? {
    val existing = userDecryptionOptions ?: return null
    if (existing.masterPasswordUnlock != null || !existing.hasMasterPassword) {
        return existing
    }
    val wrappedUserKey = key ?: return existing
    val iterations = kdfIterations ?: return existing
    val salt = parseJwtTokenDataOrNull(jwtToken = accessToken)
        ?.email
        ?.trim()
        ?.lowercase()
        ?: return existing
    return existing.copy(
        masterPasswordUnlock = MasterPasswordUnlockDataJson(
            salt = salt,
            kdf = KdfJson(
                kdfType = kdfType,
                iterations = iterations,
                memory = kdfMemory,
                parallelism = kdfParallelism,
            ),
            masterKeyWrappedUserKey = wrappedUserKey,
        ),
    )
}

/**
 * Determines the [ForcePasswordResetReason] from the [GetTokenResponseJson.Success].
 */
private fun GetTokenResponseJson.Success.toForcePasswordResetReason(
    passwordPassesPolicy: Boolean,
): ForcePasswordResetReason? =
    this
        .userDecryptionOptions
        ?.let { decryptionOptionsJson ->
            decryptionOptionsJson
                .trustedDeviceUserDecryptionOptions
                ?.let { options ->
                    ForcePasswordResetReason.TDE_USER_WITHOUT_PASSWORD_HAS_PASSWORD_RESET_PERMISSION
                        .takeIf {
                            !decryptionOptionsJson.hasMasterPassword &&
                                options.hasManageResetPasswordPermission
                        }
                }
                ?: ForcePasswordResetReason.ADMIN_FORCE_PASSWORD_RESET
                    .takeIf { this.shouldForcePasswordReset }
        }
        ?: ForcePasswordResetReason.WEAK_MASTER_PASSWORD_ON_LOGIN
            .takeUnless { passwordPassesPolicy }
