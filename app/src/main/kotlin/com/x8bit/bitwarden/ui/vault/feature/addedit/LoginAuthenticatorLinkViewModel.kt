package com.x8bit.bitwarden.ui.vault.feature.addedit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.x8bit.bitwarden.data.authenticator.link.LinkedLogin
import com.x8bit.bitwarden.data.authenticator.link.authenticatorUri
import com.x8bit.bitwarden.data.authenticator.link.loginTotpParts
import com.x8bit.bitwarden.data.authenticator.link.projectedEntryId
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorDraft
import com.x8bit.bitwarden.data.authenticator.otp.toOtpAuthUri
import com.x8bit.bitwarden.data.authenticator.repository.AuthenticatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Binds a login's TOTP to the authenticator without a second visible code.
 */
@HiltViewModel
class LoginAuthenticatorLinkViewModel @Inject constructor(
    private val repository: AuthenticatorRepository,
) : ViewModel() {

    /**
     * Authenticator rows that can still be tied to [cipherId].
     */
    fun choices(cipherId: String?): List<Pair<String, String>> =
        repository.bindableAuthenticators(cipherId).map { entry ->
            entry.id to entry.name.ifBlank { entry.issuer.ifBlank { "验证码" } }
        }

    /**
     * Stores [raw] on the login when it already exists. Returns the otpauth URI.
     */
    fun write(
        cipherId: String?,
        raw: String,
        account: String,
        issuer: String,
        onResult: (String?, String?) -> Unit,
    ) {
        viewModelScope.launch {
            val uri = authenticatorUri(raw, account, issuer)
            if (uri == null) {
                onResult(null, "密钥无效")
                return@launch
            }
            if (cipherId != null) {
                val saved = repository.writeLoginTotp(cipherId, raw, account, issuer)
                if (saved.isFailure) {
                    onResult(null, saved.exceptionOrNull()?.message ?: "没有保存")
                    return@launch
                }
            }
            onResult(uri, null)
        }
    }

    /**
     * Points the login at an existing authenticator row.
     */
    fun bind(
        cipherId: String?,
        entryId: String,
        onResult: (String?, String?) -> Unit,
    ) {
        viewModelScope.launch {
            val entry = repository.bindableAuthenticators(cipherId)
                .firstOrNull { it.id == entryId }
            if (entry == null) {
                onResult(null, "找不到这条验证码")
                return@launch
            }
            if (cipherId != null) {
                val saved = repository.bindAuthenticator(cipherId, entryId)
                if (saved.isFailure) {
                    onResult(null, saved.exceptionOrNull()?.message ?: "没有关联")
                    return@launch
                }
            }
            onResult(toOtpAuthUri(entry), null)
        }
    }

    /**
     * Clears the login key and keeps the authenticator row.
     */
    fun unlink(
        cipherId: String?,
        totp: String,
        account: String,
        issuer: String,
        onDone: (Boolean, String?) -> Unit,
    ) {
        viewModelScope.launch {
            if (cipherId == null) {
                onDone(saveUnlinkedDraft(account, issuer, totp), null)
                return@launch
            }
            val result = repository.unlinkLogin(cipherId, totp)
            onDone(result.isSuccess, result.getOrNull() ?: result.exceptionOrNull()?.message)
        }
    }

    private suspend fun saveUnlinkedDraft(
        account: String,
        issuer: String,
        totp: String,
    ): Boolean {
        val parts = loginTotpParts(LinkedLogin("", issuer, account, totp)) ?: return true
        return repository.save(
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
            ),
        ).isSuccess
    }

    /**
     * Opens this login's row in the authenticator tab.
     */
    fun openInAuthenticator(cipherId: String) {
        repository.requestOpen(projectedEntryId(cipherId))
    }
}
