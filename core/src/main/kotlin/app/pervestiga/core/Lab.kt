package app.pervestiga.core

import kotlinx.serialization.Serializable

// The Advanced Lab's shared rules, as the web keeps them (src/lib/lab/models.ts and src/lib/run/live.ts;
// checked against core/src/test/resources/web/lab.json): what a saved model in the user's lab storage
// (/lab on the server) is, the code that loads each kind in a cell, and how the live training view
// reads a run's progress. Nothing here touches the network.

/** One thing in the lab, as GET /api/lab lists it. [kind]: lora, transformers, sentence-transformers, gguf, onnx, sklearn, pytorch, keras or folder. */
@Serializable
data class LabEntry(
    val path: String,
    val kind: String,
    val size: Long = 0,
    val modified: String = "",
    /** A LoRA adapter's base model, or a transformers model's architecture. */
    val base: String? = null,
    /** A text-generation model (can be tried with a prompt). */
    val generates: Boolean? = null,
)

@Serializable
data class LabList(val entries: List<LabEntry> = emptyList())

/** A model on Hugging Face, as Find models lists it (the web's FoundModel). */
@Serializable
data class FoundModel(
    val id: String,
    val task: String? = null,
    val library: String? = null,
    val params: Double? = null,
    val downloads: Long = 0,
    val likes: Long = 0,
    val gated: Boolean = false,
    val modified: String? = null,
)

@Serializable
data class FoundModels(val models: List<FoundModel> = emptyList())

/** A parameter count as people say it: 752M, 1.7B, 15B (the web's formatParams). */
fun formatParams(n: Double?): String? {
    if (n == null || !n.isFinite() || n <= 0) return null
    if (n >= 1e9) return String.format(java.util.Locale.US, if (n >= 1e10) "%.0f" else "%.1f", n / 1e9).removeSuffix(".0") + "B"
    if (n >= 1e6) return "${Math.round(n / 1e6)}M"
    return "${Math.round(n / 1e3)}K"
}

val LAB_KIND_LABEL = mapOf(
    "lora" to "LoRA adapter",
    "transformers" to "Transformers model",
    "sentence-transformers" to "Embedding model",
    "gguf" to "GGUF (llama.cpp)",
    "onnx" to "ONNX",
    "sklearn" to "scikit-learn / joblib",
    "pytorch" to "PyTorch weights",
    "keras" to "Keras model",
    "folder" to "Folder",
)

/** A model's own name (the last part of its path). */
fun labName(path: String): String = path.substringAfterLast('/')

/** The folder a model is in ("" at the top of the lab). */
fun labFolder(path: String): String = if ('/' in path) path.substringBeforeLast('/') else ""

/** Whether the Models screen can try [e] with a prompt: a LoRA adapter or a causal LM. */
fun canTry(e: LabEntry): Boolean = (e.kind == "lora" || e.kind == "transformers") && e.generates == true

private fun pyString(s: String): String = kotlinx.serialization.json.JsonPrimitive(s).toString()

/** The lines that load [e] in a server cell (the path through PV_LAB, so it works wherever the lab is mounted). */
fun loadCode(e: LabEntry): String {
    val at = "f\"{os.environ['PV_LAB']}/${e.path}\""
    val head = "import os\n"
    return when (e.kind) {
        "lora" -> "${head}from peft import AutoPeftModelForCausalLM\nfrom transformers import AutoTokenizer\nmodel = AutoPeftModelForCausalLM.from_pretrained($at)\ntokenizer = AutoTokenizer.from_pretrained(${e.base?.takeIf { it.isNotEmpty() }?.let(::pyString) ?: at})\nmodel = model.merge_and_unload()"
        "transformers" -> "${head}from transformers import AutoModelForCausalLM, AutoTokenizer\nmodel = AutoModelForCausalLM.from_pretrained($at)\ntokenizer = AutoTokenizer.from_pretrained($at)"
        "sentence-transformers" -> "${head}from sentence_transformers import SentenceTransformer\nmodel = SentenceTransformer($at)\nvectors = model.encode([\"first sentence\", \"second sentence\"])"
        "sklearn" -> "${head}import joblib\nmodel = joblib.load($at)"
        "pytorch" -> "${head}import torch\nstate = torch.load($at, map_location=\"cpu\")"
        "keras" -> "${head}import keras\nmodel = keras.models.load_model($at)"
        "onnx" -> "# pip: onnxruntime\n${head}import onnxruntime as ort\nsession = ort.InferenceSession($at)"
        "gguf" -> "# pip: llama-cpp-python\n${head}from llama_cpp import Llama\nmodel = Llama(model_path=$at)"
        else -> "${head}print(os.listdir($at))"
    }
}

/** A size as the Models screen shows it: 80 MB, 1.0 GB, 12 KB. */
fun labSize(b: Long): String = when {
    b >= 1L shl 30 -> String.format(java.util.Locale.US, "%.1f GB", b / (1L shl 30).toDouble())
    b >= 1L shl 20 -> if (b >= 10L shl 20) "${Math.round(b / (1L shl 20).toDouble())} MB" else String.format(java.util.Locale.US, "%.1f MB", b / (1L shl 20).toDouble())
    b >= 1024 -> "${Math.round(b / 1024.0)} KB"
    else -> "$b B"
}

// ------------------------------------------------------------------ the live training view

/** What a progress bar printed (tqdm): [done] of [total], with [left] time left when it knows. */
data class RunProgress(val done: Int, val total: Int, val left: String?)

private val PROGRESS = Regex("""(\d+)/(\d+) \[[\d:]+(?:<([\d:]+|\?))?""")

/** The progress a progress bar printed: " 45%|████▌ | 450/1000 [01:00<01:13, 7.50it/s]" is 450 of 1000 with 1:13 left. */
fun progressOf(line: String): RunProgress? {
    val m = PROGRESS.find(line) ?: return null
    val done = m.groupValues[1].toIntOrNull() ?: return null
    val total = m.groupValues[2].toIntOrNull() ?: return null
    if (total <= 0 || done > total) return null
    val left = m.groups[3]?.value?.takeIf { it != "?" }
    return RunProgress(done, total, left)
}

/** The series shown first: a loss when there is one (what a trainer watches), else the first logged. */
fun firstSeries(names: List<String>): String? =
    names.firstOrNull { it == "loss" } ?: names.firstOrNull { it.contains("loss", ignoreCase = true) } ?: names.firstOrNull()

// ------------------------------------------------------------------ Push to Hugging Face

private val REPO_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,95}$")

/** A repo name on Hugging Face (the part after "user/"): letters, digits, . _ - ; not starting with . or -; up to 96. */
fun validRepoName(n: String): Boolean = REPO_NAME.matches(n) && ".." !in n && !n.endsWith(".git")

/** A model's name as a repo name: what can't be in one becomes "-" (the user can change it before pushing). */
fun repoNameFor(path: String): String {
    val n = labName(path)
        .replace(Regex("\\.(joblib|pkl|pt|pth|keras|h5|onnx|gguf)$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("[^A-Za-z0-9._-]+"), "-")
        .replace(Regex("^[.-]+|[.-]+$"), "")
        .replace(Regex("\\.\\.+"), ".")
        .take(96)
    return if (validRepoName(n)) n else "model"
}

/** Hugging Face's own tasks people search by (pipeline tags), for the task filter (the web's MODEL_TASKS). */
val MODEL_TASKS = listOf(
    "text-generation", "text-classification", "token-classification", "question-answering", "summarization", "translation",
    "feature-extraction", "sentence-similarity", "fill-mask", "image-classification", "object-detection", "image-segmentation",
    "text-to-image", "image-to-text", "automatic-speech-recognition", "text-to-speech", "time-series-forecasting", "tabular-classification",
)

/** A task as people read it: "text-generation" is "Text generation". */
fun taskName(t: String): String = t.replaceFirstChar { it.uppercase() }.replace('-', ' ')

/** The lines that load a Hugging Face model straight from the Hub in a server cell (the web's hubLoad). */
fun hubLoad(id: String, task: String?, library: String?): String {
    val q = pyString(id)
    return when {
        library == "sentence-transformers" -> "from sentence_transformers import SentenceTransformer\nmodel = SentenceTransformer($q)"
        library == "diffusers" -> "from diffusers import DiffusionPipeline\npipe = DiffusionPipeline.from_pretrained($q)"
        task == "text-generation" -> "from transformers import AutoModelForCausalLM, AutoTokenizer\nmodel = AutoModelForCausalLM.from_pretrained($q)\ntokenizer = AutoTokenizer.from_pretrained($q)"
        task != null -> "from transformers import pipeline\npipe = pipeline(${pyString(task)}, model=$q)"
        else -> "from huggingface_hub import snapshot_download\nfolder = snapshot_download($q)"
    }
}

