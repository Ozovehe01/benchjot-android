package app.pervestiga.core

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

/** The Assistant's model tools say what the web's say (agent_models.json, made by the web's makeCall on the same fake lab). */
class AgentModelsTest {
    private val f = Fixtures.json("agent_models.json").jsonObject
    private val lora = LabEntry("models/qwen-lora", "lora", 84_000_000, "2026-11-29T10:00:00Z", "Qwen/Qwen3-1.7B", true)
    private val clf = LabEntry("clf.joblib", "sklearn", 2_400_000, "2026-11-28T10:00:00Z")

    private val lab = object : AgentModels {
        override suspend fun find(query: String, task: String?) = listOf(
            FoundModel("Qwen/Qwen3-0.6B", "text-generation", "transformers", 751632384.0, 13, 2, false),
            FoundModel("meta/llama", "text-generation", "transformers", 1.2e9, 4, 1, true),
        )
        override suspend fun list() = listOf(lora, clf, LabEntry("checkpoints", "folder", 1, ""))
        override suspend fun get(repo: String) = "models/Qwen3-0.6B" to 1_500_000_000L
        override suspend fun tryModel(e: LabEntry, prompt: String) = "Hello." to null
        override suspend fun download(e: LabEntry) = "https://x.modal.run/tok/qwen-lora.zip"
        override suspend fun push(e: LabEntry, repo: String, private: Boolean) = "ada/$repo" to "https://huggingface.co/ada/$repo"
    }
    private val note = object : AgentNote {
        override suspend fun read() = Triple("T", "", emptyList<Cell>())
        override suspend fun add(language: String, code: String) = "c"
        override suspend fun setCode(id: String, code: String) {}
        override suspend fun run(id: String, where: String?, gpuOk: Boolean) {}
        override suspend fun remove(id: String) {}
        override suspend fun setBody(text: String) {}
        override val models: AgentModels get() = lab
    }

    @Test
    fun eachCallSaysWhatTheWebSays() = runBlocking {
        for (c in f["calls"]!!.jsonArray.map { it.jsonObject }) {
            val call = Json { ignoreUnknownKeys = true }.decodeFromJsonElement(AgentCall.serializer(), c["call"]!!)
            val (result, action) = makeCall(call, note, AgentUndo(), gpuOk = true)
            assertEquals(call.tool, c["result"]!!.jsonPrimitive.content, result)
            assertEquals(call.tool, c["text"]!!.jsonPrimitive.content, action.text)
            assertEquals(call.tool, c["tone"]!!.jsonPrimitive.content, action.tone)
        }
    }

    @Test
    fun tryingWithoutAgreementToGpuUseIsRefusedAndAsks() = runBlocking {
        assertEquals(f["gpuAsk"]!!.jsonPrimitive.content, GPU_ASK)
        val (result, action) = makeCall(AgentCall("try_model", model = "models/qwen-lora", prompt = "hi"), note, AgentUndo(), gpuOk = false)
        assertEquals("Couldn't try the model: $GPU_ASK", result)
        assertEquals("fail", action.tone)
    }

    @Test
    fun paramsReadLikeTheWeb() {
        assertEquals(listOf("752M", "1.7B", "15B", "66M", null), listOf(751632384.0, 1.72e9, 14.7e9, 66e6, null).map(::formatParams))
    }
}
