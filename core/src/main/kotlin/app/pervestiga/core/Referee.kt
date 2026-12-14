package app.pervestiga.core

import java.net.URI
import java.net.URLDecoder

/**
 * The Referee's lines in an Assistant answer, read back to draw them as cards (the web's
 * lib/ai/referee.ts refereeView and withRefereeViews). The server sends them as plain markdown
 * lines in a fixed form, so every app can show them; here they become cards. Lines written before
 * the Referee was renamed (2026-12-12) said "Coach" and still read.
 */
sealed interface RefereeView {
    /** The standard it researched: how many web lookups, whether it was kept in the memory note, the target, the pages. */
    data class Research(val lookups: Int, val kept: Boolean, val target: String, val sources: List<String>) : RefereeView

    /** A grade: the score, the verdict, each part against its most, and what it said. */
    data class Grade(val score: Int, val state: State, val parts: List<Part>, val text: String) : RefereeView

    /** Anything else it said ("couldn't review this time"). */
    data class Note(val text: String) : RefereeView

    enum class State(val label: String) { Accepted("Accepted"), SentBack("Sent back"), Guiding("Guiding it through"), Short("Still short") }

    data class Part(val name: String, val got: Int, val most: Int)
}

/** An answer in pieces: markdown between the Referee's lines, and the lines themselves read. */
sealed interface AnswerPiece {
    data class Markdown(val text: String) : AnswerPiece
    data class Referee(val view: RefereeView) : AnswerPiece
}

object Referee {
    /** The sum it accepts at, and the least the result part needs (the web's REFEREE_PASS, RESULT_PASS). */
    const val PASS = 85
    const val RESULT_PASS = 18

    private val RESEARCH = Regex("""^\*\*The (?:Referee|Coach) researched the standard\*\* \((\d+) web lookups?(, kept in "Assistant memory")?\)\.(?: Target: ([\s\S]*?))?(?: Sources: (\S[\s\S]*))?$""")
    private val GRADE = Regex("""^\*\*(?:Referee|Coach) · (\d{1,3})/100 · (accepted|sent back|guiding it through|coaching it through|still short after \d+ rounds)\.\*\*(?: \(([^)]*)\))?\s*([\s\S]*)$""")
    private val NOTE = Regex("""^\*\*(?:Referee|Coach) · ([^*]+)\*\*\s*([\s\S]*)$""")
    private val START = Regex("""^\s*\*\*(Referee · |Coach · |The (?:Referee|Coach) researched)""")
    private val PART = Regex("""^(\w+) (\d+)/(\d+)$""")
    private val URL_IN_TEXT = Regex("""\(?(https?://[^\s)]+[^\s).,;:])\)?""")

    /** One paragraph as a Referee line, or null when it's anything else. */
    fun view(paragraph: String): RefereeView? {
        val p = paragraph.trim()
        RESEARCH.matchEntire(p)?.let { m ->
            val (lookups, kept, target, sources) = m.destructured
            return RefereeView.Research(
                lookups.toInt(), kept.isNotEmpty(), target.trim(),
                sources.split(Regex(""",\s+""")).map { it.trim() }.filter { it.startsWith("http://") || it.startsWith("https://") },
            )
        }
        GRADE.matchEntire(p)?.let { m ->
            val (score, said, partsText, rest) = m.destructured
            val parts = partsText.split(" · ").mapNotNull { x -> PART.matchEntire(x.trim())?.destructured?.let { (n, g, most) -> RefereeView.Part(n, g.toInt(), most.toInt()) } }
            val state = when (said) {
                "accepted" -> RefereeView.State.Accepted
                "sent back" -> RefereeView.State.SentBack
                "guiding it through", "coaching it through" -> RefereeView.State.Guiding
                else -> RefereeView.State.Short
            }
            return RefereeView.Grade(score.toInt(), state, parts, rest.trim())
        }
        NOTE.matchEntire(p)?.let { m -> return RefereeView.Note("${m.groupValues[1].trim()} ${m.groupValues[2]}".trim()) }
        return null
    }

    /** The answer in pieces, split on blank lines like the web. */
    fun pieces(text: String): List<AnswerPiece> {
        val out = mutableListOf<AnswerPiece>()
        val md = mutableListOf<String>()
        fun flush() {
            if (md.isNotEmpty()) out += AnswerPiece.Markdown(md.joinToString("\n\n"))
            md.clear()
        }
        for (para in text.split(Regex("""\n{2,}"""))) {
            val v = if (START.containsMatchIn(para)) view(para) else null
            if (v != null) { flush(); out += AnswerPiece.Referee(v) } else md += para
        }
        flush()
        return out
    }

    /** "scikit-learn.org · cross_validation": the site and the page, short enough for a chip. */
    fun sourceLabel(url: String): String = runCatching {
        val u = URI(url)
        val host = (u.host ?: return url).removePrefix("www.")
        val page = (u.rawPath ?: "").split('/').lastOrNull { it.isNotEmpty() }.orEmpty().replace(Regex("""\.(html?|php|aspx?)$""", RegexOption.IGNORE_CASE), "")
        if (page.isEmpty()) host else "$host · ${URLDecoder.decode(page, "UTF-8")}"
    }.getOrDefault(url)

    /** The text without its links, and the links: shown as chips under it, not as long URLs in it. */
    fun splitSources(text: String): Pair<String, List<String>> {
        val sources = mutableListOf<String>()
        val rest = URL_IN_TEXT.replace(text) { sources += it.groupValues[1]; "" }
            .replace(Regex("""\s+([.,;:])"""), "$1").replace(Regex("""\s{2,}"""), " ").trim()
        return rest to sources.distinct()
    }
}
