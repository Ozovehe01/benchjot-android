package app.pervestiga.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Which AI model this person asks (the web's lib/ai/model-choice.ts): Sonnet by default, Haiku,
 * or GLM 5.3 (free via OpenRouter). Kept on the phone and sent with every request to the web as
 * X-Pervestiga-Model.
 */
object AiModel {
    enum class Choice(val id: String, val label: String, val what: String) {
        Sonnet("sonnet", "Sonnet", "Best answers. The default."),
        Haiku("haiku", "Haiku", "Faster, and uses far fewer credits."),
        Glm("glm", "GLM 5.3", "Free via your OpenRouter account (0 credits)."),
    }

    private const val PREFS = "pervestiga"
    private const val KEY = "ai_model"
    private val _current = MutableStateFlow(Choice.Sonnet)
    val current: StateFlow<Choice> = _current.asStateFlow()

    fun load(context: Context) {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        _current.value = Choice.entries.firstOrNull { it.id == id } ?: Choice.Sonnet
    }

    fun set(context: Context, choice: Choice) {
        _current.value = choice
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, choice.id).apply()
    }
}
