package com.ghostmode.app.support

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BugReportTest {

    private val overview = """
        Drop box contents: 4 entries
        Max entries: 1000

        2026-12-13 20:40:01 SYSTEM_BOOT (text, 120 bytes)
            Build: samsung/f2qsqw/f2q:17/CP2A
        2026-12-13 20:41:12 data_app_crash (compressed text, 900 bytes)
            Process: com.example.chat/java.lang.IllegalStateException
        2026-12-13 20:42:30 system_app_crash (compressed text, 2345 bytes)
            Process: com.sec.imsservice/java.lang.NullPointerException
        2026-12-13 20:43:00 SYSTEM_RESTART (text, 300 bytes)
            Restart: watchdog
    """.trimIndent()

    private val printed = """
        Drop box contents: 3 entries
        Max entries: 1000

        Searching for: data_app_crash

        ========================================
        2026-12-13 20:41:12 data_app_crash (compressed text, 900 bytes)
        Process: com.example.chat
        java.lang.IllegalStateException: chat
        ========================================
        2026-12-13 20:44:37 data_app_crash (compressed text, 1200 bytes)
        Process: com.ghostmode.app
        java.lang.IllegalStateException: ghost
    """.trimIndent()

    @Test
    fun overviewKeepsOnlyRestartsAndSystemCrashes() {
        val kept = BugReport.filterOverview(overview, BugReport.DROPBOX_TAGS.toSet() + "SYSTEM_BOOT")
        assertTrue("SYSTEM_BOOT" in kept)
        assertTrue("com.sec.imsservice" in kept)
        assertTrue("Restart: watchdog" in kept)
        assertFalse("com.example.chat" in kept)
        assertFalse("Drop box contents" in kept)
    }

    @Test
    fun printedEntriesDropTheHeaderAndOtherApps() {
        val ours = BugReport.entriesOnly(printed) { "Process: com.ghostmode.app" in it }
        assertTrue("ghost" in ours)
        assertFalse("com.example.chat" in ours)
        assertFalse("Searching for" in ours)

        val all = BugReport.entriesOnly(printed)
        assertTrue("com.example.chat" in all && "com.ghostmode.app" in all)
    }

    @Test
    fun ownCrashSourceKeepsOnlyThisApp() {
        val source = BugReport.sources("com.ghostmode.app").single { it.title == "Ghost Mode crashes" }
        val section = BugReport.section(source, printed, "")
        assertTrue("Process: com.ghostmode.app" in section.body)
        assertFalse("com.example.chat" in section.body)
    }

    @Test
    fun sectionKeepsTheNewestPart() {
        val source = BugReport.Source("Logs", "logcat -d", maxChars = 10)
        assertEquals("0123456789", BugReport.section(source, "old lines\n0123456789", "").body)
    }

    @Test
    fun everySourceIsOneLineAndCapped() {
        BugReport.sources("com.ghostmode.app").forEach { source ->
            assertFalse(source.command, '\n' in source.command)
            assertTrue(source.command, source.maxChars in 1..BugReport.MAX_TEXT_CHARS)
            // Binder replies are limited to about 1 MB, so big outputs are cut on the phone already.
            if (source.command.startsWith("dumpsys dropbox --print") || "logcat" in source.command) {
                assertTrue(source.command, "tail -c" in source.command)
            }
        }
    }

    @Test
    fun assembleCleansEverythingAndSaysWhenSystemLogsAreMissing() {
        val text = BugReport.assemble(
            header = "# Ghost Mode 0.3.8",
            commandLog = "$ cmd phone ims get-ims-service -s 0 -c  [exit 0]\nfrom +79991234567",
            sections = null
        )
        assertTrue(text.startsWith("# Ghost Mode 0.3.8"))
        assertTrue("===== Command log =====" in text)
        assertTrue("<number>" in text)
        assertFalse("79991234567" in text)
        assertTrue("Not collected" in text)
    }

    @Test
    fun assembleIncludesSectionsAndStaysUnderTheLimit() {
        val huge = "imei 356938035643809 ".repeat(40_000)
        val text = BugReport.assemble(
            header = "# header",
            commandLog = "",
            sections = listOf(BugReport.Section("Phone and IMS logs", huge), BugReport.Section("Empty", ""))
        )
        assertTrue(text.length <= BugReport.MAX_TEXT_CHARS)
        assertTrue("===== Phone and IMS logs =====" in text)
        assertFalse("356938035643809" in text)
    }

    @Test
    fun requestJsonCarriesTheFieldsTheServerKeeps() {
        val json = JSONObject(
            BugReport.requestJson(
                text = "report",
                comment = "  rings anyway, call me at +79991234567 ",
                versionName = "0.3.8",
                versionCode = 308,
                device = "samsung SM-F971U",
                sdk = 37,
                preset = "builtin_samsung_one_ui"
            )
        )
        assertEquals("ghostmode", json.getString("app"))
        assertEquals("0.3.8", json.getString("version"))
        assertEquals(308, json.getInt("versionCode"))
        assertEquals(37, json.getInt("sdk"))
        assertEquals("rings anyway, call me at <number>", json.getString("comment"))
        assertEquals("report", json.getString("text"))
    }

    @Test
    fun parsesTheReportCode() {
        assertEquals("GM-4F2K7Q", BugReport.parseReportId("""{"id":"GM-4F2K7Q"}"""))
        assertEquals("GM-4F2K7Q", BugReport.parseReportId("""{ "id" : "GM-4F2K7Q" }"""))
        assertNull(BugReport.parseReportId("""{"error":"rate_limited"}"""))
        assertNull(BugReport.parseReportId("<html>"))
    }
}
