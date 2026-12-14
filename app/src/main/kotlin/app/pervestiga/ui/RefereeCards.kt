package app.pervestiga.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pervestiga.core.AnswerPiece
import app.pervestiga.core.Referee
import app.pervestiga.core.RefereeView
import app.pervestiga.core.isOpenableLink

/*
 * The Referee in the Assistant's answer (the web's components/notes/referee-card.tsx): the standard it
 * researched, with its sources, and each grade with its parts against the bar. The server sends them as
 * plain lines (core's Referee reads them back); here they're drawn. Presentational only.
 */

/** The answer: markdown, with the Referee's lines drawn as cards. */
@Composable
fun AnswerWithReferee(text: String) {
    val pieces = androidx.compose.runtime.remember(text) { Referee.pieces(text) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        pieces.forEach { p ->
            when (p) {
                is AnswerPiece.Markdown -> NoteMarkdown(p.text, emptyList()) {}
                is AnswerPiece.Referee -> RefereeCard(p.view)
            }
        }
    }
}

/** What it said while working: quiet text, with the Referee's lines drawn as cards. */
@Composable
fun NarrationWithReferee(text: String) {
    val pieces = androidx.compose.runtime.remember(text) { Referee.pieces(text) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        pieces.forEach { p ->
            when (p) {
                is AnswerPiece.Markdown -> Text(p.text.replace("**", ""), style = Type.sm, color = t.muted)
                is AnswerPiece.Referee -> RefereeCard(p.view)
            }
        }
    }
}

@Composable
fun RefereeCard(view: RefereeView) {
    when (view) {
        is RefereeView.Research -> ResearchCard(view)
        is RefereeView.Grade -> GradeCard(view)
        is RefereeView.Note -> Text(view.text, style = Type.xs, color = t.muted)
    }
}

private val CARD = RoundedCornerShape(10.dp)

@Composable
private fun Card(label: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(t.raise, CARD).border(1.dp, t.line, CARD).padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics { contentDescription = label },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { content() }
}

@Composable
private fun ResearchCard(view: RefereeView.Research) {
    Card("The standard the Referee researched") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Standard", style = Type.xs.copy(fontWeight = FontWeight.Medium), color = t.fg)
            Text(
                "${view.lookups} web lookup${if (view.lookups == 1) "" else "s"}${if (view.kept) " · kept in memory" else ""}",
                style = Type.xs, color = t.faint,
            )
        }
        if (view.target.isNotEmpty()) Text(view.target, style = Type.sm, color = t.fg)
        Sources(view.sources)
    }
}

@Composable
private fun GradeCard(view: RefereeView.Grade) {
    val accepted = view.state == RefereeView.State.Accepted
    val (said, urls) = androidx.compose.runtime.remember(view.text) { Referee.splitSources(view.text) }
    Card("Referee review: ${view.score} out of 100, ${view.state.label.lowercase()}") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Referee", style = Type.xs.copy(fontWeight = FontWeight.Medium), color = t.fg)
            // Colour on the mark only, as everywhere: the words stay readable text.
            when (view.state) {
                RefereeView.State.Accepted -> BjIcon(Icons.Check, tint = t.ok, size = 14.dp)
                RefereeView.State.Guiding -> Box(Modifier.size(6.dp).background(t.muted, CircleShape))
                else -> BjIcon(Icons.X, tint = t.fail, size = 14.dp)
            }
            Text(view.state.label, style = Type.xs, color = t.fg, modifier = Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${view.score}", style = Type.body.copy(fontSize = 24.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold), color = t.fg)
                Text("/100", style = Type.xs, color = t.faint, modifier = Modifier.padding(start = 2.dp, bottom = 3.dp))
            }
        }
        if (view.parts.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            view.parts.forEach { p -> PartBar(p) }
        }
        if (said.isNotEmpty()) Text(said, style = Type.sm, color = t.muted)
        Sources(urls)
        if (!accepted) Text("Passes at ${Referee.PASS}, with the result ${Referee.RESULT_PASS}+ of 25.", style = Type.xs, color = t.faint)
    }
}

/** One part of the grade: its name, a bar against its most (the result's with its pass mark), and the numbers. */
@Composable
private fun PartBar(p: RefereeView.Part) {
    val low = p.got < p.most * 0.6 || (p.name == "result" && p.got < Referee.RESULT_PASS)
    val share = if (p.most > 0) (p.got.toFloat() / p.most).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.semantics { contentDescription = "${p.name}: ${p.got} of ${p.most}" }) {
        Text(p.name.replaceFirstChar { it.uppercase() }, style = Type.xs, color = t.muted, modifier = Modifier.width(66.dp))
        Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(t.line)) {
            Box(Modifier.fillMaxWidth(share).fillMaxHeight().clip(CircleShape).background(if (low) t.fail else t.fg.copy(alpha = 0.85f)))
        }
        Text("${p.got}/${p.most}", style = Type.xs, color = t.muted, modifier = Modifier.widthIn(min = 38.dp))
    }
}

/** The pages it rests on, as chips that read as the site and the page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Sources(urls: List<String>) {
    if (urls.isEmpty()) return
    val open = LocalUriHandler.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.semantics { contentDescription = "Sources" }) {
        urls.forEach { u ->
            Text(
                Referee.sourceLabel(u), style = Type.xs, color = t.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 240.dp).heightIn(min = 32.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, t.line, RoundedCornerShape(6.dp))
                    .plainClick(enabled = isOpenableLink(u)) { runCatching { open.openUri(u) } }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
            )
        }
    }
}
