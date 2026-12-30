package com.shibmagit.origintoggle

import com.shibmagit.origintoggle.core.model.BackupEntry
import com.shibmagit.origintoggle.core.model.PersistenceStatus
import com.shibmagit.origintoggle.core.vault.VaultLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultLogicTest {

    @Test
    fun deletesUnsetKeysOnRevert() {
        val unset = BackupEntry("id1", "Blur", "system", "realtime_blur_state", null, "1", 0L, true)
        val set = BackupEntry("id2", "Back", "global", "enable_back_animation", "0", "1", 0L, false)
        assertTrue(VaultLogic.shouldDeleteOnRevert(unset))
        assertFalse(VaultLogic.shouldDeleteOnRevert(set))
    }

    @Test
    fun classifiesRebootPersistenceCorrectly() {
        val rebootEntry = BackupEntry("id1", "Blur", "system", "realtime_blur_state", null, "1", 0L, true)
        assertEquals(PersistenceStatus.PENDING_REBOOT, VaultLogic.classifyPersistence(rebootEntry, "1", rebootSeen = false))
        assertEquals(PersistenceStatus.VERIFIED, VaultLogic.classifyPersistence(rebootEntry, "1", rebootSeen = true))
        assertEquals(PersistenceStatus.RESET_BY_OS, VaultLogic.classifyPersistence(rebootEntry, "0", rebootSeen = true))
        assertEquals(PersistenceStatus.MODIFIED_EXTERNALLY, VaultLogic.classifyPersistence(rebootEntry, "0", rebootSeen = false))
    }
}
