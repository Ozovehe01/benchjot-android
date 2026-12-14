package app.pervestiga.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Run files of deleted notes: which cell folders are left over (the web's goneCells). */
class GoneCellsTest {
    private val a = "3c7a14ff-f8cf-443b-88e8-a2ec80564252"
    private val b = "01bb3c86-c321-476b-b558-c377a1f85af7"

    @Test fun namesOnlyCellFoldersAsCells() {
        assertTrue(isCellFolder(a))
        assertFalse(isCellFolder("notes"))
        assertFalse(isCellFolder("$a/x"))
    }

    @Test fun findsFoldersWhoseCellIsGone() {
        assertEquals(listOf(b), goneCells(listOf(a, b, "stray"), setOf(a)))
        assertEquals(emptyList<String>(), goneCells(listOf(a.uppercase()), setOf(a)))
    }
}
