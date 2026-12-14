package app.pervestiga.core

import org.junit.Test
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue

class MemoryNoteTest {
    @Test fun aSubNoteTitledAssistantMemoryIsTheMemory() = assertTrue(isMemoryNote("Assistant memory", "parent"))
    @Test fun aTopLevelNoteWithThatTitleIsTheUsersOwn() = assertFalse(isMemoryNote("Assistant memory", null))
    @Test fun otherSubNotesAreNot() = assertFalse(isMemoryNote("Results", "parent"))
}
