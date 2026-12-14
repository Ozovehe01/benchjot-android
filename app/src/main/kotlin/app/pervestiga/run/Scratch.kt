package app.pervestiga.run

import android.content.Context
import app.pervestiga.core.RunEvents
import app.pervestiga.core.RunOutcome
import app.pervestiga.core.ScratchRun
import app.pervestiga.core.Stream
import app.pervestiga.core.toRunResult
import app.pervestiga.data.Accounts
import app.pervestiga.data.WebApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope

/**
 * The Assistant's try_code (the web's lib/run/scratch.ts): throwaway code run outside the note, its
 * output collected and handed back. Python runs on the phone; every other language, or Python the
 * phone can't run, runs once on the server (/api/run, up to its 4-minute cap) without a GPU.
 * Nothing is saved anywhere.
 */
object Scratch {
    /** The most of each stream kept (the agent reads the end of it). */
    private const val KEEP = 60_000
    private const val DEVICE_LIMIT_MS = 4 * 60_000L

    suspend fun run(context: Context, language: String, code: String, where: String): ScratchRun {
        if (where == "device" && language == "python") {
            val device = onDevice(context, code)
            // A library the phone hasn't got: tried on the server instead, as a cell would be.
            if (device.outcome != RunOutcome.Error || !Regex("ModuleNotFoundError|No module named").containsMatchIn(device.stderr)) return device
        }
        return onServer(language, code)
    }

    private suspend fun onDevice(context: Context, code: String): ScratchRun = coroutineScope {
        val out = StringBuilder()
        val err = StringBuilder()
        val events = object : RunEvents {
            override fun onOutput(stream: Stream, text: String) {
                val b = if (stream == Stream.Stderr) err else out
                synchronized(b) {
                    b.append(text)
                    if (b.length > KEEP) b.delete(0, b.length - KEEP)
                }
            }
        }
        val handle = PythonRunner.run(context, this, code, events, DEVICE_LIMIT_MS)
        val r = try {
            handle.done.await()
        } catch (e: CancellationException) {
            handle.stop()
            throw e
        }
        val stderr = synchronized(err) { err.toString() }
        val error = r.error?.text?.takeIf { r.outcome != RunOutcome.Ok && it !in stderr }
        ScratchRun(r.outcome, synchronized(out) { out.toString() }, listOfNotNull(stderr.ifEmpty { null }, error).joinToString("\n"), r.ms, "device")
    }

    private suspend fun onServer(language: String, code: String): ScratchRun {
        val started = System.currentTimeMillis()
        return try {
            val response = WebApi.scratchOnServer(language, app.pervestiga.core.withNetwork(language, code))
            val (_, r) = toRunResult(response)
            val stderr = listOfNotNull(response.stderr.ifEmpty { null }, r.error?.text?.takeIf { it !in response.stderr }).joinToString("\n")
            ScratchRun(r.outcome, response.stdout.takeLast(KEEP), stderr.takeLast(KEEP), r.ms, "server")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ScratchRun(RunOutcome.Error, "", Accounts.message(e, "run_server"), System.currentTimeMillis() - started, "server")
        }
    }
}
