package com.x8bit.bitwarden.ui.platform.feature.vaultunlockednavbar

import androidx.lifecycle.ViewModel
import com.x8bit.bitwarden.data.authenticator.repository.AuthenticatorRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * Watches for a login editor asking the authenticator tab to open an entry.
 */
@HiltViewModel
class AuthenticatorOpenRequestViewModel @Inject constructor(
    repository: AuthenticatorRepository,
) : ViewModel() {
    /**
     * Entry id to open, or null when nothing is waiting.
     */
    val pendingOpen: StateFlow<String?> = repository.pendingOpen
}
