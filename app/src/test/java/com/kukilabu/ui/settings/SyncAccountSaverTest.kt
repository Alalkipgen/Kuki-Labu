package com.kukilabu.ui.settings

import androidx.compose.runtime.saveable.SaverScope
import com.kukilabu.data.sync.SyncAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Merge or Replace question survives a rotation: its account is saved and comes back. */
class SyncAccountSaverTest {
    private val scope = SaverScope { true }

    private fun roundTrip(account: SyncAccount?): SyncAccount? {
        val saved = with(SyncAccountSaver) { scope.save(account) } ?: return null
        return SyncAccountSaver.restore(saved)
    }

    @Test
    fun anAccountComesBackWhole() {
        val account = SyncAccount("perm-1", "lal@example.com", "Lal Thang")
        assertEquals(account, roundTrip(account))
    }

    @Test
    fun noQuestionStaysNone() {
        assertNull(roundTrip(null))
    }
}
