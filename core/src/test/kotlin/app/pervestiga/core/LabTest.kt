package app.pervestiga.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Advanced Lab's rules match the web's (lab.json, from src/lib/lab/models.ts and src/lib/run/live.ts). */
class LabTest {
    private val f = Fixtures.json("lab.json").jsonObject

    @Test
    fun labelsMatchTheWeb() {
        assertEquals(f["labels"]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }, LAB_KIND_LABEL)
    }

    @Test
    fun loadCodeTryAndNamesMatchTheWeb() {
        for (e in f["entries"]!!.jsonArray.map { it.jsonObject }) {
            val entry = LabEntry(e["path"]!!.jsonPrimitive.content, e["kind"]!!.jsonPrimitive.content, base = e["base"]?.jsonPrimitive?.content, generates = e["generates"]?.jsonPrimitive?.booleanOrNull)
            assertEquals(entry.path, e["loadCode"]!!.jsonPrimitive.content, loadCode(entry))
            assertEquals(entry.path, e["canTry"]!!.jsonPrimitive.boolean, canTry(entry))
            assertEquals(e["name"]!!.jsonPrimitive.content, labName(entry.path))
            assertEquals(e["folder"]!!.jsonPrimitive.content, labFolder(entry.path))
        }
    }

    @Test
    fun progressMatchesTheWeb() {
        for (c in f["progress"]!!.jsonArray.map { it.jsonObject }) {
            val line = c["line"]!!.jsonPrimitive.content
            val want = c["progress"]!!.takeIf { it != JsonNull }?.jsonObject
            val got = progressOf(line)
            assertEquals(line, want?.let { RunProgress(it["done"]!!.jsonPrimitive.int, it["total"]!!.jsonPrimitive.int, it["left"]!!.takeIf { l -> l != JsonNull }?.jsonPrimitive?.content) }, got)
        }
    }

    @Test
    fun firstSeriesMatchesTheWeb() {
        for (c in f["firstSeries"]!!.jsonArray.map { it.jsonObject }) {
            val names = c["names"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(c["first"]!!.takeIf { it != JsonNull }?.jsonPrimitive?.content, firstSeries(names))
        }
    }

    @Test
    fun aLiveStatusWithSeriesAndGpuReads() {
        val run = Json { ignoreUnknownKeys = true }.decodeFromString(
            BackgroundRun.serializer(),
            """{"id":"r","status":"running","startedAt":"2026-11-29T10:00:00Z","live":{"phase":"running","elapsedSec":4,"line":"","series":{"loss":[[0,2.3],[1,2.1]]},"gpu":{"util":91,"memUsedMiB":9000,"memTotalMiB":15360}}}""",
        )
        assertEquals(listOf(listOf(0.0, 2.3), listOf(1.0, 2.1)), run.live!!.series!!["loss"])
        assertEquals(91.0, run.live!!.gpu!!.util, 0.0)
    }

    @Test
    fun repoNamesMatchTheWeb() {
        for (c in f["repoNames"]!!.jsonArray.map { it.jsonObject }) assertEquals(c["name"]!!.jsonPrimitive.content, repoNameFor(c["path"]!!.jsonPrimitive.content))
        for (c in f["validRepo"]!!.jsonArray.map { it.jsonObject }) assertEquals(c["name"]!!.jsonPrimitive.content, c["valid"]!!.jsonPrimitive.boolean, validRepoName(c["name"]!!.jsonPrimitive.content))
    }

    @Test
    fun tasksAndHubCodeMatchTheWeb() {
        assertEquals(f["tasks"]!!.jsonArray.map { it.jsonObject["task"]!!.jsonPrimitive.content }, MODEL_TASKS)
        for (t in f["tasks"]!!.jsonArray.map { it.jsonObject }) assertEquals(t["name"]!!.jsonPrimitive.content, taskName(t["task"]!!.jsonPrimitive.content))
        for (m in f["hubLoad"]!!.jsonArray.map { it.jsonObject }) {
            val opt = { k: String -> m[k]?.takeIf { it != JsonNull }?.jsonPrimitive?.content }
            assertEquals(m["id"]!!.jsonPrimitive.content, m["code"]!!.jsonPrimitive.content, hubLoad(m["id"]!!.jsonPrimitive.content, opt("task"), opt("library")))
        }
    }

    @Test
    fun sizesReadLikeTheWeb() {
        assertEquals("80 MB", labSize(84_000_000))
        assertEquals("2.3 MB", labSize(2_400_000))
        assertEquals("1.0 GB", labSize(1_100_000_000))
        assertEquals("12 KB", labSize(12_000))
    }
}
