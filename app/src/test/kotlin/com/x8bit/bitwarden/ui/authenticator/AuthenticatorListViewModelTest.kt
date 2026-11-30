package com.x8bit.bitwarden.ui.authenticator

import androidx.lifecycle.viewModelScope
import com.bitwarden.ui.platform.base.BaseViewModelTest
import com.x8bit.bitwarden.data.authenticator.group.AuthenticatorGroupRecord
import com.x8bit.bitwarden.data.authenticator.group.catalogExtras
import com.x8bit.bitwarden.data.authenticator.group.notesExtrasWithGroup
import com.x8bit.bitwarden.data.authenticator.match.AuthenticatorSort
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorAlgorithm
import com.x8bit.bitwarden.data.authenticator.model.AuthenticatorEntryView
import com.x8bit.bitwarden.data.authenticator.repository.AuthenticatorRepository
import com.x8bit.bitwarden.data.authenticator.repository.AuthenticatorSnapshot
import com.x8bit.bitwarden.data.authenticator.repository.AuthenticatorSyncStatus
import com.x8bit.bitwarden.data.platform.manager.clipboard.BitwardenClipboardManager
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import kotlinx.coroutines.cancel
import kotlinx.serialization.json.JsonObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AuthenticatorListViewModelTest : BaseViewModelTest() {
    private val repository: AuthenticatorRepository = mockk {
        every { entries } returns MutableStateFlow(AuthenticatorSnapshot())
        every { scanNotice } returns MutableStateFlow(null)
        every { pendingOpen } returns MutableStateFlow(null)
        every { consumeOpen() } returns null
        every { readSelectedGroup() } returns null
        every { writeSelectedGroup(null) } just runs
        every { writeSelectedGroup(any()) } just runs
    }
    private val clipboardManager: BitwardenClipboardManager = mockk {
        every {
            setText(
                text = any<String>(),
                isSensitive = any(),
                toastDescriptorOverride = any<String>(),
                showToast = any(),
            )
        } just runs
    }
    private val clock: Clock = Clock.fixed(
        Instant.parse("2026-01-01T00:00:00Z"),
        ZoneOffset.UTC,
    )

    @Test
    fun `repeated copies keep one inline confirmation and do not toast`() = runTest {
        coEvery { repository.consumeCode("a", any()) } returns "123456"
        coEvery { repository.consumeCode("b", any()) } returns "654321"
        val viewModel = viewModel()
        try {
            viewModel.trySendAction(AuthenticatorListAction.CopyClick("a"))
            val firstNonce = viewModel.stateFlow.value.copiedNonce
            assertEquals("a", viewModel.stateFlow.value.copiedId)

            viewModel.trySendAction(AuthenticatorListAction.CopyClick("b"))
            assertEquals("b", viewModel.stateFlow.value.copiedId)
            assertTrue(viewModel.stateFlow.value.copiedNonce > firstNonce)

            viewModel.trySendAction(AuthenticatorListAction.Internal.ClearCopied(firstNonce))
            assertEquals("b", viewModel.stateFlow.value.copiedId)

            viewModel.trySendAction(
                AuthenticatorListAction.Internal.ClearCopied(
                    viewModel.stateFlow.value.copiedNonce,
                ),
            )
            assertNull(viewModel.stateFlow.value.copiedId)
            verify(exactly = 1) {
                clipboardManager.setText(
                    text = "123456",
                    isSensitive = true,
                    toastDescriptorOverride = "验证码",
                    showToast = false,
                )
            }
            verify(exactly = 1) {
                clipboardManager.setText(
                    text = "654321",
                    isSensitive = true,
                    toastDescriptorOverride = "验证码",
                    showToast = false,
                )
            }
        } finally {
            // The list ticks forever. Cancel it so runTest can drain the scheduler.
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `moving a row saves the midpoint and shows the new order`() = runTest {
        coEvery { repository.applyOrders(any()) } returns Result.success(Unit)
        val viewModel = viewModel()
        try {
            viewModel.applySnapshot(
                AuthenticatorSnapshot(
                    status = AuthenticatorSyncStatus.READY,
                    editable = true,
                    entries = listOf(
                        entry("a", "0", "Alpha"),
                        entry("b", "1024", "Beta"),
                        entry("c", "2048", "Gamma"),
                    ),
                ),
            )
            viewModel.trySendAction(AuthenticatorListAction.MoveTo("c", 1))
            assertEquals(listOf("a", "c", "b"), viewModel.stateFlow.value.rows.map { it.id })
            coVerify { repository.applyOrders(mapOf("c" to "512")) }
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `pinning a row writes one smaller order and puts it first`() = runTest {
        coEvery { repository.applyOrders(any()) } returns Result.success(Unit)
        val viewModel = viewModel()
        try {
            viewModel.applySnapshot(
                AuthenticatorSnapshot(
                    status = AuthenticatorSyncStatus.READY,
                    editable = true,
                    entries = listOf(
                        entry("a", "0", "Alpha"),
                        entry("b", "1024", "Beta"),
                        entry("c", "2048", "Gamma"),
                    ),
                ),
            )
            viewModel.trySendAction(AuthenticatorListAction.MoveTo("c", 0))
            assertEquals(listOf("c", "a", "b"), viewModel.stateFlow.value.rows.map { it.id })
            coVerify { repository.applyOrders(mapOf("c" to "-1000")) }
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `a stored group is shown without reordering and a chip filters the list`() = runTest {
        coEvery { repository.applyOrders(any()) } returns Result.success(Unit)
        every { repository.readSelectedGroup() } returns "work"
        val viewModel = viewModel()
        try {
            viewModel.applySnapshot(groupedSnapshot())
            assertEquals(listOf("a", "c"), viewModel.stateFlow.value.rows.map { it.id })
            assertEquals("work", viewModel.stateFlow.value.selectedGroupId)
            assertEquals(
                listOf(null, "work", "empty", ""),
                viewModel.stateFlow.value.chips.map { it.id },
            )
            assertEquals(0, viewModel.stateFlow.value.chips.first { it.id == "empty" }.count)
            coVerify(exactly = 0) { repository.applyOrders(any()) }

            viewModel.trySendAction(AuthenticatorListAction.GroupSelected(null))
            assertEquals(listOf("a", "b", "c"), viewModel.stateFlow.value.rows.map { it.id })
            verify { repository.writeSelectedGroup(null) }

            viewModel.trySendAction(AuthenticatorListAction.GroupSelected("work"))
            viewModel.trySendAction(AuthenticatorListAction.MoveTo("c", 0))
            assertEquals(listOf("c", "a"), viewModel.stateFlow.value.rows.map { it.id })
            coVerify { repository.applyOrders(mapOf("c" to "0")) }
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `a name sort request keeps the custom order`() = runTest {
        val viewModel = viewModel()
        try {
            viewModel.applySnapshot(
                AuthenticatorSnapshot(
                    status = AuthenticatorSyncStatus.READY,
                    editable = true,
                    entries = listOf(
                        entry("a", "0", "Zeta"),
                        entry("b", "1024", "Alpha"),
                    ),
                ),
            )
            viewModel.trySendAction(
                AuthenticatorListAction.SortSelected(AuthenticatorSort.NAME),
            )
            assertEquals(listOf("a", "b"), viewModel.stateFlow.value.rows.map { it.id })
            assertEquals(AuthenticatorSort.MANUAL, viewModel.stateFlow.value.sort)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    private fun groupedSnapshot(): AuthenticatorSnapshot {
        val groups = listOf(
            AuthenticatorGroupRecord("work", "工作", 1000.0),
            AuthenticatorGroupRecord("empty", "空组", 2000.0),
        )
        return AuthenticatorSnapshot(
            status = AuthenticatorSyncStatus.READY,
            editable = true,
            entries = listOf(
                entry("catalog", "0", "目录", catalogExtras(groups)),
                entry("a", "1000", "甲", notesExtrasWithGroup(JsonObject(emptyMap()), "work")),
                entry("b", "2000", "乙", JsonObject(emptyMap())),
                entry("c", "3000", "丙", notesExtrasWithGroup(JsonObject(emptyMap()), "work")),
            ),
        )
    }

    private fun entry(
        id: String,
        order: String,
        name: String,
        extras: JsonObject = JsonObject(emptyMap()),
    ) = AuthenticatorEntryView(
        id = id,
        name = name,
        issuer = "",
        secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ",
        algorithm = AuthenticatorAlgorithm.SHA1,
        digits = 6,
        period = 30,
        notes = "",
        favorite = false,
        sortOrder = 0,
        revisionDate = "",
        creationDate = "",
        order = order,
        extras = extras,
    )

    private fun viewModel() = AuthenticatorListViewModel(
        trash = false,
        repository = repository,
        clipboardManager = clipboardManager,
        clock = clock,
    )
}
