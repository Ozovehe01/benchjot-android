package app.pervestiga.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The same lines the web's tests/agent-referee.test.ts reads (the server's refereeLine and researchLine). */
class RefereeTest {
    @Test fun readsAGradeWithItsParts() {
        val v = Referee.view("**Referee · 93/100 · accepted.** (request 20/20 · validity 24/25 · result 22/25 · rigor 12/15 · evidence 15/15) 0.98 (https://x.org)")
        assertEquals(
            RefereeView.Grade(
                93, RefereeView.State.Accepted,
                listOf(RefereeView.Part("request", 20, 20), RefereeView.Part("validity", 24, 25), RefereeView.Part("result", 22, 25), RefereeView.Part("rigor", 12, 15), RefereeView.Part("evidence", 15, 15)),
                "0.98 (https://x.org)",
            ),
            v,
        )
    }

    @Test fun readsEachVerdict() {
        assertEquals(RefereeView.State.SentBack, (Referee.view("**Referee · 50/100 · sent back.** far below 0.98.") as RefereeView.Grade).state)
        assertEquals(RefereeView.State.Guiding, (Referee.view("**Referee · 60/100 · guiding it through.** x") as RefereeView.Grade).state)
        assertEquals(RefereeView.State.Short, (Referee.view("**Referee · 70/100 · still short after 6 rounds.** x") as RefereeView.Grade).state)
    }

    @Test fun readsTheResearch() {
        val r = Referee.view("**The Referee researched the standard** (14 web lookups, kept in \"Assistant memory\"). Target: About 0.98 CV accuracy. Sources: https://github.com/karpathy/nanoGPT, https://scikit-learn.org/stable/x.html")
        assertEquals(RefereeView.Research(14, true, "About 0.98 CV accuracy.", listOf("https://github.com/karpathy/nanoGPT", "https://scikit-learn.org/stable/x.html")), r)
        assertEquals(RefereeView.Research(1, false, "", emptyList()), Referee.view("**The Referee researched the standard** (1 web lookup)."))
    }

    @Test fun stillReadsLinesFromBeforeTheRename() {
        assertEquals(RefereeView.State.Accepted, (Referee.view("**Coach · 90/100 · accepted.** Fine.") as RefereeView.Grade).state)
        assertEquals(RefereeView.State.Guiding, (Referee.view("**Coach · 60/100 · coaching it through.** Weak.") as RefereeView.Grade).state)
        assertTrue(Referee.view("**The Coach researched the standard** (12 web lookups). Target: 0.97") is RefereeView.Research)
    }

    @Test fun splitsAnAnswerIntoMarkdownAndCards() {
        val text = "Done: 0.96.\n\n- one\n- two\n\n**The Referee researched the standard** (3 web lookups). Target: 0.98 Sources: https://a.org\n\nMore text.\n\n**Referee · 91/100 · accepted.** Fine."
        val p = Referee.pieces(text)
        assertEquals(4, p.size)
        assertEquals(AnswerPiece.Markdown("Done: 0.96.\n\n- one\n- two"), p[0])
        assertTrue((p[1] as AnswerPiece.Referee).view is RefereeView.Research)
        assertEquals(AnswerPiece.Markdown("More text."), p[2])
        assertTrue((p[3] as AnswerPiece.Referee).view is RefereeView.Grade)
        assertEquals(listOf(AnswerPiece.Markdown("Just **bold** text.")), Referee.pieces("Just **bold** text."))
        assertNull(Referee.view("**Referee** is a word"))
    }

    @Test fun labelsAndSplitsSources() {
        assertEquals("scikit-learn.org · cross_validation", Referee.sourceLabel("https://www.scikit-learn.org/stable/modules/cross_validation.html"))
        assertEquals("arxiv.org", Referee.sourceLabel("https://arxiv.org/"))
        assertEquals("not a url", Referee.sourceLabel("not a url"))
        val (text, urls) = Referee.splitSources("About 0.99 (https://a.org/x). Also https://b.org.")
        assertEquals("About 0.99. Also.", text)
        assertEquals(listOf("https://a.org/x", "https://b.org"), urls)
    }
}
