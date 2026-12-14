package app.pervestiga.core

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class AskTest {
    private val text = "Both datasets load.\n\n**Your call:** Which target should I predict?\n\n1. **Systolic (Recommended)** — the usual target, 5 GPU min\n2. **Diastolic** — noisier labels"

    @Test fun readsTheWebFormat() {
        val a = askIn(text)!!
        assertEquals("Which target should I predict?", a.question)
        assertEquals(listOf("Systolic (Recommended)", "Diastolic"), a.options.map { it.label })
        assertEquals("noisier labels", a.options[1].description)
        assertEquals("Systolic", pickText(a.options[0]))
    }

    @Test fun oneOptionOrNoneIsNoQuestion() {
        assertNull(askIn("Done."))
        assertNull(askIn("**Your call:** Go?\n\n1. **Yes**"))
    }
}
