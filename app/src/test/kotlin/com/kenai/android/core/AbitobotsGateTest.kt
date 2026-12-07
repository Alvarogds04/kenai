package com.kenai.android.core

import com.kenai.android.link.Protocol
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * KN-43 T4a (S6): the whole family is behind one capability and nothing else. `PROTOCOL-abitobots` §13 @ `376c610` says the phone
 * sees nothing at all without it, and layer 1 deliberately does NOT ask for it (no engine serves the family until JC-36 T5/T7), so
 * the only thing that can make the gate true on a real phone is the capability arriving in a `welcome` — and, in THIS unit, that
 * cannot happen. The second half of every test is that: absent the capability, no other capability makes the family visible.
 */
class AbitobotsGateTest {
    /** The capabilities a real desktop offers today. `abitobots` is not one of them, on purpose. */
    private val others = Protocol.CAPABILITIES

    @Test fun layerOneNeverAsksForTheCapability() {
        assertFalse("layer 1 does not put «abitobots» in the Hello (the document's decision)", Protocol.CAP_ABITOBOTS in others)
    }

    @Test fun withoutTheCapabilityNoOtherCapabilityShowsTheFamily() {
        // Every one of the 64 capability sets a desktop of 0.2.4 can offer, alone and together.
        for (mask in 0 until (1 shl others.size)) {
            val caps = others.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet()
            assertFalse("caps=$caps", AbitobotsGate.visible(caps, debugFixturePreview = false))
        }
        assertFalse("no capabilities at all", AbitobotsGate.visible(emptySet(), debugFixturePreview = false))
    }

    @Test fun theCapabilityItselfShowsTheFamily() {
        assertTrue("offered with nothing else", AbitobotsGate.visible(setOf(Protocol.CAP_ABITOBOTS), debugFixturePreview = false))
        assertTrue("offered beside the rest", AbitobotsGate.visible(others.toSet() + Protocol.CAP_ABITOBOTS, debugFixturePreview = false))
    }

    /** The fixture gallery of a debuggable build is the ONE other way in, and it is passed in, never guessed from the build. */
    @Test fun aDebuggableBuildsFixturePreviewShowsTheFamilyWithoutTheCapability() {
        assertTrue(AbitobotsGate.visible(emptySet(), debugFixturePreview = true))
        assertTrue(AbitobotsGate.visible(others.toSet(), debugFixturePreview = true))
        assertFalse("the preview is an input, not a default", AbitobotsGate.visible(emptySet(), debugFixturePreview = false))
    }
}
