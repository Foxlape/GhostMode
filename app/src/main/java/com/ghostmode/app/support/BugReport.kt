package com.ghostmode.app.support

import org.json.JSONObject

/**
 * The report behind "Send report" (#7). It holds what the command log can't show: why the phone
 * restarted, and what the phone and IMS services logged while a call still came through. It is
 * built and cleaned by [LogSanitizer] on the phone, and leaves it only when the user taps Send.
 */
object BugReport {

    data class Section(val title: String, val body: String)

    /** One shell command and how much of its output (the newest part) goes into the report. */
    data class Source(val title: String, val command: String, val maxChars: Int, val filter: (String) -> String = { it })

    /**
     * Android writes these when the phone or a system service restarts or crashes and keeps them
     * for about three days, across restarts. Third-party apps are left out on purpose.
     */
    val DROPBOX_TAGS = listOf(
        "SYSTEM_RESTART",
        "system_server_watchdog",
        "system_server_crash",
        "system_server_native_crash",
        "system_server_anr",
        "system_app_crash",
        "system_app_native_crash",
        "system_app_anr",
        "SYSTEM_LAST_KMSG"
    )
    private const val BOOT_TAG = "SYSTEM_BOOT"
    private const val OWN_CRASH_TAG = "data_app_crash"

    /** The phone and IMS processes whose own log lines are worth reading. */
    val PHONE_PROCESSES = listOf(
        "com.sec.imsservice",
        "com.samsung.android.imsservice",
        "org.codeaurora.ims",
        "com.mediatek.ims",
        "com.android.phone"
    )

    const val MAX_TEXT_CHARS = 480_000
    const val COMMAND_LOG_CHARS = 100_000
    private const val DROPBOX_ENTRY_CHARS = 20_000
    private const val OVERVIEW_CHARS = 15_000
    private const val PHONE_LOG_CHARS = 120_000
    private const val SYSTEM_SERVER_CHARS = 30_000
    private const val OWN_LOG_CHARS = 20_000

    private val DROPBOX_HEADER = Regex("^\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2} (\\S+) \\(")
    private const val DROPBOX_SEPARATOR = "========================================"
    private val REPORT_ID = Regex("\"id\"\\s*:\\s*\"(GM-[A-Z0-9]{4,12})\"")

    fun sources(appPackage: String): List<Source> = buildList {
        add(
            Source("Restarts and crashes (overview)", "dumpsys dropbox", OVERVIEW_CHARS) { output ->
                filterOverview(output, DROPBOX_TAGS.toSet() + BOOT_TAG)
            }
        )
        DROPBOX_TAGS.forEach { tag ->
            add(Source("dropbox $tag", "dumpsys dropbox --print $tag | tail -c $DROPBOX_ENTRY_CHARS", DROPBOX_ENTRY_CHARS) { output ->
                entriesOnly(output)
            })
        }
        add(
            Source("Ghost Mode crashes", "dumpsys dropbox --print $OWN_CRASH_TAG | tail -c 200000", DROPBOX_ENTRY_CHARS) { output ->
                entriesOnly(output) { entry -> "Process: $appPackage" in entry }
            }
        )
        add(
            Source(
                "Phone and IMS logs",
                "for p in ${PHONE_PROCESSES.joinToString(" ")}; do pid=\$(pidof -s \$p) || continue; " +
                    "echo \"===== \$p\"; logcat -d -b main,system,radio,crash --pid=\$pid -t 2000 2>&1 | tail -c 40000; done",
                PHONE_LOG_CHARS
            )
        )
        add(
            Source(
                "System server: phone, IMS and restarts",
                "pid=\$(pidof -s system_server) && logcat -d -b main,system,crash --pid=\$pid -t 8000 2>&1 | " +
                    "grep -i -E \"ims|telephony|phone|died|watchdog|reboot|shutdown|crash\" | tail -c $SYSTEM_SERVER_CHARS",
                SYSTEM_SERVER_CHARS
            )
        )
        add(
            Source(
                "Ghost Mode log",
                "pid=\$(pidof -s $appPackage) && logcat -d --pid=\$pid -t 1500 2>&1 | tail -c $OWN_LOG_CHARS",
                OWN_LOG_CHARS
            )
        )
    }

    /** Keeps the entry lines of `dumpsys dropbox` for [tags] and the preview lines under them. */
    fun filterOverview(output: String, tags: Set<String>): String {
        var keep = false
        return output.lineSequence().filter { line ->
            val tag = DROPBOX_HEADER.find(line)?.groupValues?.get(1)
            when {
                tag != null -> keep = tag in tags
                line.isNotEmpty() && !line[0].isWhitespace() -> keep = false
            }
            keep
        }.joinToString("\n")
    }

    /** The entries of `dumpsys dropbox --print`, without its header, that pass [keep]. */
    fun entriesOnly(output: String, keep: (String) -> Boolean = { true }): String =
        output.split(DROPBOX_SEPARATOR)
            .map { it.trim('\n', '\r') }
            .filter { DROPBOX_HEADER.containsMatchIn(it.lineSequence().firstOrNull().orEmpty()) && keep(it) }
            .joinToString("\n$DROPBOX_SEPARATOR\n")

    fun section(source: Source, stdout: String, stderr: String): Section {
        val output = listOf(stdout.trimEnd(), stderr.trimEnd()).filter { it.isNotEmpty() }.joinToString("\n")
        return Section(source.title, source.filter(output).takeLast(source.maxChars))
    }

    /**
     * The text that gets sent. [sections] is `null` when Shizuku or root wasn't ready, so only
     * the command log goes. Everything passes through [LogSanitizer] here, in one place.
     */
    fun assemble(header: String, commandLog: String, sections: List<Section>?): String {
        val parts = buildList {
            add(header.trimEnd())
            add(block("Command log", commandLog.takeLast(COMMAND_LOG_CHARS)))
            if (sections == null) {
                add(block("System logs", "Not collected: Shizuku or root wasn't ready."))
            } else {
                sections.forEach { add(block(it.title, it.body)) }
            }
        }
        return LogSanitizer.sanitize(parts.joinToString("\n\n")).take(MAX_TEXT_CHARS)
    }

    private fun block(title: String, body: String): String =
        "===== $title =====\n" + body.trimEnd().ifEmpty { "(empty)" }

    fun requestJson(
        text: String,
        comment: String,
        versionName: String,
        versionCode: Int,
        device: String,
        sdk: Int,
        preset: String
    ): String = JSONObject()
        .put("app", "ghostmode")
        .put("version", versionName)
        .put("versionCode", versionCode)
        .put("device", device)
        .put("sdk", sdk)
        .put("preset", preset)
        .put("comment", LogSanitizer.sanitize(comment.trim()))
        .put("text", text)
        .toString()

    /** The report code from the server's answer, such as `GM-4F2K7Q`. */
    fun parseReportId(response: String): String? = REPORT_ID.find(response)?.groupValues?.get(1)
}
