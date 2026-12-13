package com.ghostmode.app.shell

import android.content.Context
import android.os.IBinder
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream

class ShizukuManagerTest {

    private object HelperService : IUserService {
        override fun runCommand(command: String): String = """{"out":"helper","err":"","code":0}"""
        override fun destroy() = Unit
        override fun asBinder(): IBinder = throw UnsupportedOperationException()
    }

    private class TestShizuku(private val helperStarts: Boolean, private val bindRefused: Boolean = false) :
        ShizukuManager(null as Context?, bindTimeoutMs = TEST_BIND_TIMEOUT_MS) {
        var bindCalls = 0

        init {
            statusFlow.value = ShizukuStatus.READY
        }

        fun connectHelperLate() = onUserServiceConnected(HelperService)

        override fun refresh() = Unit
        override fun shizukuVersion(): Int = 13
        override fun isServiceAlive(service: IUserService): Boolean = true

        override fun bindUserService() {
            bindCalls++
            if (bindRefused) throw IllegalArgumentException("Illegal characters in tag: test")
            if (helperStarts) onUserServiceConnected(HelperService)
        }

        override fun runDirectly(command: String): CommandResult = CommandResult(command, "direct", "", 0)
    }

    @Test
    fun autoStartIsUnavailableWithoutAnApplicationContext() {
        val shizuku = ShizukuManager()

        assertFalse(shizuku.supportsAutoStart())
        assertEquals(ShizukuAutoStartRequest.UNSUPPORTED, shizuku.requestAutoStart())
        assertFalse(shizuku.hasAutoStartAuth())
        assertFalse(shizuku.saveAutoStartAuth("test-auth"))
        shizuku.clearAutoStartAuth()
    }

    @Test
    fun commandsRunInTheHelperWhenItStarts() = runTest {
        val shizuku = TestShizuku(helperStarts = true)

        assertEquals("helper", shizuku.execute("id").stdout)
        assertFalse(shizuku.runsCommandsDirectly)
    }

    @Test
    fun commandsRunDirectlyWhenTheHelperNeverStarts_andOnlyTheFirstOneWaits() = runTest {
        val shizuku = TestShizuku(helperStarts = false)

        assertEquals("direct", shizuku.execute("id").stdout)
        val startedAt = System.nanoTime()
        assertEquals("direct", shizuku.execute("id").stdout)
        val secondCallMs = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(shizuku.runsCommandsDirectly)
        assertEquals(1, shizuku.bindCalls)
        assertTrue("second command waited $secondCallMs ms", secondCallMs < TEST_BIND_TIMEOUT_MS / 2)
    }

    @Test
    fun commandsRunDirectlyRightAwayWhenShizukuRefusesTheHelper() = runTest {
        val shizuku = TestShizuku(helperStarts = false, bindRefused = true)

        val startedAt = System.nanoTime()
        assertEquals("direct", shizuku.execute("id").stdout)
        assertEquals("direct", shizuku.execute("id").stdout)
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000

        assertTrue(shizuku.runsCommandsDirectly)
        assertEquals(1, shizuku.bindCalls)
        assertTrue("commands waited $elapsedMs ms", elapsedMs < TEST_BIND_TIMEOUT_MS / 2)
    }

    @Test
    fun helperNamesPassTheStrictestForkCheck() {
        // OmniShizuku accepts only these characters in the tag and the process name suffix.
        val allowed = Regex("^[a-zA-Z0-9_.]+$")
        assertTrue(ShizukuManager.USER_SERVICE_TAG.matches(allowed))
        assertTrue(ShizukuManager.PROCESS_NAME_SUFFIX.matches(allowed))
    }

    @Test
    fun aHelperThatConnectsLateIsUsedFromThenOn() = runTest {
        val shizuku = TestShizuku(helperStarts = false)
        assertEquals("direct", shizuku.execute("id").stdout)

        shizuku.connectHelperLate()

        assertEquals("helper", shizuku.execute("id").stdout)
        assertFalse(shizuku.runsCommandsDirectly)
    }

    @Test
    fun directProcess_collectsOutputAndExitCode() {
        val handle = FakeHandle(stdout = "out", stderr = "err", exits = true, exitCode = 3)

        val result = ShizukuDirectProcess.collect("cmd", handle)

        assertEquals(CommandResult("cmd", "out", "err", 3), result)
        assertTrue(handle.stdinClosed)
    }

    @Test
    fun directProcess_killsACommandThatDoesNotFinish() {
        val handle = FakeHandle(stdout = "", stderr = "", exits = false, exitCode = 0)

        val result = ShizukuDirectProcess.collect("cmd", handle, timeoutMs = 10)

        assertEquals(UserService.EXIT_PROCESS_KILLED, result.exitCode)
        assertTrue(handle.destroyed)
    }

    private class FakeHandle(
        stdout: String,
        stderr: String,
        private val exits: Boolean,
        private val exitCode: Int
    ) : ShizukuDirectProcess.Handle {
        var stdinClosed = false
        var destroyed = false
        override val stdout: InputStream = ByteArrayInputStream(stdout.toByteArray())
        override val stderr: InputStream = ByteArrayInputStream(stderr.toByteArray())
        override fun closeStdin() {
            stdinClosed = true
        }
        override fun waitFor(timeoutMs: Long): Boolean = exits
        override fun exitValue(): Int = exitCode
        override fun destroy() {
            destroyed = true
        }
    }

    private companion object {
        const val TEST_BIND_TIMEOUT_MS = 400L
    }
}
