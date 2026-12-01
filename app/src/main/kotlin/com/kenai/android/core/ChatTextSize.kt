package com.kenai.android.core

/**
 * How big the chat's text is (KN-20 S5, artboard 26): Pequeño · Normal · Grande, one choice for every chat screen at
 * once.
 *
 * The artboards draw the chat's body at 14 px and its code at 13 px (design/kenai-pantallas, «El chat»), which is
 * [SMALL]: it is the factory value, so the phone reads the chat as it is drawn and «Pequeño» is not a size the app has to
 * invent. [NORMAL] and [LARGE] are that pair plus [STEP_SP] per step, and the code stays one sp below the body at every
 * choice: one token ([ChatType]) with one step decides both, never three scattered literals per screen.
 *
 * The choice is the user's ([UserSettings.chatTextSize]); nothing here reads a setting or a screen.
 */
enum class ChatTextSize(val id: String) {
    SMALL("small"),
    NORMAL("normal"),
    LARGE("large");

    /** The step this choice adds over [ChatType]: none, one, two. */
    val stepSp: Int get() = ordinal * STEP_SP

    /** The chat's body at this choice: 14 sp from the factory, then 16 and 18. */
    val body: TypeStep get() = ChatType.BODY.advanced(stepSp)

    /** The chat's code at this choice: 13 sp from the factory, always one sp below [body]. */
    val code: TypeStep get() = ChatType.CODE.advanced(stepSp)

    companion object {
        /** One step (sp): enough to notice, small enough that «Grande» still fits the message column of a 360 dp phone. */
        const val STEP_SP = 2

        /** The three choices, in the order artboard 26 offers them. */
        val ALL = listOf(SMALL, NORMAL, LARGE)

        /** What a phone that never chose reads: the size the artboards draw. */
        val DEFAULT = SMALL

        /** The choice a stored setting names; anything else (an older build, a hand-edited file) is the factory value. */
        fun of(id: String?): ChatTextSize = ALL.firstOrNull { it.id == id } ?: DEFAULT
    }
}
