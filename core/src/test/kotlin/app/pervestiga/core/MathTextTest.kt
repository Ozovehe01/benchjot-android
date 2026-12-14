package app.pervestiga.core

import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MathTextTest {
    @Test fun findsTheSameMathAsRemarkMath() {
        for (case in Fixtures.json("math.json").jsonArray.map { it.jsonObject }) {
            val md = case["md"]!!.jsonPrimitive.content
            val want = case["pieces"]!!.jsonArray.map { it.jsonObject }.map { it["tex"]!!.jsonPrimitive.content to it["display"]!!.jsonPrimitive.boolean }
            assertEquals("in: $md", want, extractMath(md).pieces.map { it.tex to it.display })
        }
    }

    @Test fun placeholdersReplaceTheMath() {
        val doc = extractMath("Energy \$E = mc^2\$ here.\n\n\$\$\nx\n\$\$\nafter")
        assertEquals("Energy ![math](pvmath:0) here.\n\n\n![math](pvmath:1)\n\nafter", doc.markdown)
        assertEquals("\$E = mc^2\$", doc.pieces[0].source)
        assertEquals(doc.pieces[1], mathPieceAt("pvmath:1", doc))
        assertNull(mathPieceAt("https://x", doc))
        assertNull(mathPieceAt("pvmath:9", doc))
    }

    @Test fun leavesCodeAndPlainTextAlone() {
        val md = "```py\nx = \"\$a\$\"\n```\n\n`\$b\$` and \\\$c\\\$ and \$5 alone"
        assertEquals(md, extractMath(md).markdown)
    }

    @Test fun pricesStayDollarSigns() {
        val prose = "lowest at 05:00 (\$4.38) and highest, about \$5.9 at 10:00; between \$5.3 and \$7.8."
        assertEquals(prose, extractMath(prose).markdown)
        assertEquals(0, extractMath(prose).pieces.size)
        val doc = extractMath("costs \$5 where \$x^2\$ and n is \$5\$ here")
        assertEquals(listOf("x^2", "5"), doc.pieces.map { it.tex })
    }
}
