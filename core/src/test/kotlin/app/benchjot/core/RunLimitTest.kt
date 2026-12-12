package app.benchjot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The agent's run limits, as the web's tests/agent-fixes.test.ts reads them. */
class RunLimitTest {
    @Test fun readsTimeoutLines() {
        assertEquals(7200, timeoutLine("# gpu: T4\n# timeout: 2h\nimport torch"))
        assertEquals(5400, timeoutLine("# timeout: 90m"))
        assertEquals(600, timeoutLine("// timeout: 600"))
        assertNull(timeoutLine("x = 1  # no limit here"))
    }

    @Test fun thePredictionSetsALimitNeverTooShort() {
        assertEquals(45, safeLimitMinutes(20.0))
        assertEquals(10, safeLimitMinutes(1.0))
        assertEquals("# timeout: 45m\nimport torch", withTimeoutLine("import torch", 20.0))
        assertEquals("// timeout: 25m\nint main(){}", withTimeoutLine("int main(){}", 10.0, "c"))
        assertNull(withTimeoutLine("# timeout: 3h\ntrain()", 20.0))
        assertEquals("# gpu: T4\n# timeout: 45m\ntrain()", withTimeoutLine("# gpu: T4\n# timeout: 10m\ntrain()", 20.0))
        assertEquals("# timeout: ${MAX_RUN_MINUTES}m\nx", withTimeoutLine("x", 100_000.0))
    }

    @Test fun aTimeoutSaysTheLimitItHit() {
        assertTrue(timeoutAdvice("# timeout: 30m\ntrain()").contains("the 30 min its # timeout: line asked for"))
        assertTrue(timeoutAdvice("train()").contains("1 hour for server Python"))
    }
}
