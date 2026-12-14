package app.pervestiga.core

// The Assistant's question with its own options (the web's lib/ai/ask.ts): the answer text ends with
// "**Your call:** <question>" then "1. **label** — what it means" lines. Read here so the app shows
// the options to tap, as the web pops them up.

data class AskOption(val label: String, val description: String)
data class UserAsk(val question: String, val options: List<AskOption>)

const val ASK_HEAD = "**Your call:**"
private val OPTION = Regex("""^(\d)\. \*\*(.+?)\*\*(?: — (.*))?$""")

/** The question an answer ends with, or null (fewer than two options is not a question to pick from). */
fun askIn(text: String): UserAsk? {
    val at = text.lastIndexOf(ASK_HEAD)
    if (at < 0) return null
    val lines = text.substring(at + ASK_HEAD.length).split("\n")
    val options = mutableListOf<AskOption>()
    for (line in lines.drop(1)) {
        val m = OPTION.matchEntire(line.trim())
        if (m != null && m.groupValues[1].toInt() == options.size + 1) options += AskOption(m.groupValues[2], m.groupValues[3])
        else if (line.isNotBlank() && options.isNotEmpty()) break
    }
    return if (options.size >= 2) UserAsk(lines.first().trim(), options) else null
}

/** What a picked option sends: its label, without the "(Recommended)" mark. */
fun pickText(o: AskOption): String = o.label.replace(Regex("""\s*\(recommended\)\s*$""", RegexOption.IGNORE_CASE), "").trim()
