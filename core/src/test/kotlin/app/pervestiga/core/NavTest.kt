package app.pervestiga.core

import org.junit.Assert.assertEquals
import org.junit.Test

class NavTest {
    @Test fun deletingAFiledNoteReturnsToItsProject() {
        assertEquals("project/p1", afterDeleteRoute("p1"))
    }

    @Test fun deletingAnUnfiledNoteReturnsHome() {
        assertEquals(HOME_ROUTE, afterDeleteRoute(null))
        assertEquals(HOME_ROUTE, afterDeleteRoute(""))
    }

    @Test fun backgroundingKeepsTheSignedInTree() {
        // Authenticated -> Initializing (app backgrounded) -> Authenticated (back in front)
        var gate = nextGate(Gate.Loading, true)
        gate = nextGate(gate, null)
        assertEquals(Gate.SignedIn, gate)
        assertEquals(Gate.SignedIn, nextGate(gate, true))
    }

    @Test fun signOutAndColdStart() {
        assertEquals(Gate.SignedOut, nextGate(Gate.SignedIn, false))
        assertEquals(Gate.Loading, nextGate(Gate.Loading, null))
    }

    @Test fun theTabBarShowsOnTheMainPlacesOnly() {
        org.junit.Assert.assertEquals(listOf("notes", "notes", "figures", "data", "models", "map"), listOf(HOME_ROUTE, "project/{id}", "figures", "data", "models", MAP_ROUTE).map(::tabOf))
        for (r in listOf("note/{id}?cell={cell}", "settings", "deleted", null)) org.junit.Assert.assertNull(r, tabOf(r))
    }

    @Test fun backLinksNameTheMainPlaces() {
        org.junit.Assert.assertEquals(listOf("All notes", "Figures", "Models", "Map", null, null), listOf(HOME_ROUTE, "figures", "models", MAP_ROUTE, "note/{id}?cell={cell}", "project/{id}").map(::placeName))
    }
}
