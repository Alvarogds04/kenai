package com.kenai.android.core

import com.kenai.android.link.Protocol

/**
 * KN-43 T4a (S6, `PROTOCOL-abitobots` §13 @ `376c610`): the ONE question every entry point of the Abitobot family asks before it
 * draws anything — a Gallery row, the bot list, a bot's chat header, the «Hoy» shelf and the approval sheet. Without the capability
 * the phone sees nothing of the family: no row, no list, no sheet (§13: without it «no `abitobots`/`hoy` frame is written and no bot
 * verb answered»), so a caller that draws first and asks later is wrong by construction.
 *
 * Layer 1 never negotiates the capability — `Protocol.CAPABILITIES` deliberately does not carry it, because no engine serves the
 * family in 0.2.4 and asking would change what a real desktop answers for nothing — so [visible] is false on every real phone until
 * JC-36 T5/T7 lands and that one entry is added. The second input is the way in until then: a DEBUGGABLE build's fixture gallery.
 *
 * [debugFixturePreview] is a CALLER-ENFORCED PRECONDITION and not a fact this object can check: [visible] TRUSTS the boolean it is
 * handed, so a caller that passes `true` in a release build DOES make the family visible. The one caller (MainActivity's Gallery)
 * computes it from the app's own debuggable flag (`ApplicationInfo.FLAG_DEBUGGABLE`), and this file reads no `BuildConfig` of its
 * own: the flag is decided where the build type is known, and the rule stays a unit test.
 */
object AbitobotsGate {
    fun visible(caps: Set<String>, debugFixturePreview: Boolean): Boolean =
        Protocol.CAP_ABITOBOTS in caps || debugFixturePreview
}
