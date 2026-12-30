package com.shibmagit.origintoggle

import com.shibmagit.origintoggle.core.redact.ReportRedactor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportRedactorTest {

    @Test
    fun redactsPrivateVivoAndAccountFields() {
        val raw = """
            com.vivo.pushservice.back_up=jw9WDxh+YiVSPDnw9cBHiA==
            com.vivo.pushservice.client_id=509060033
            com.vivo.pushservice.secure.settings.uuid=f6381905-f6ba-44d8-94e9-b38d82339dfe
            faceunlock_ids_for_software_lock=;1901565078;1080136218
            disable_window_blurs=0
            [ro.system.vivo.tierlevel]: [3]
        """.trimIndent()

        val cleaned = ReportRedactor.redactReport(raw)
        assertFalse(cleaned.contains("jw9WDxh"))
        assertFalse(cleaned.contains("509060033"))
        assertFalse(cleaned.contains("f6381905-f6ba-44d8-94e9-b38d82339dfe"))
        assertFalse(cleaned.contains("1901565078"))
        assertTrue(cleaned.contains("disable_window_blurs=0"))
        assertTrue(cleaned.contains("[ro.system.vivo.tierlevel]: [3]"))
    }
}
