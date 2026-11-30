package com.x8bit.bitwarden.ui.platform.composition

import androidx.compose.runtime.compositionLocalOf

/**
 * Whether vault item view and edit screens start with secrets in plain text.
 * The vault setting defaults to on. Screens that know the stored value provide it.
 */
val LocalShowPasswordsByDefault = compositionLocalOf { true }
