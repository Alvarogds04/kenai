package com.kenai.android.core

import com.kenai.android.link.Abitobot
import com.kenai.android.link.HoyItem
import com.kenai.android.link.ServerMsg

/** One row of the bot list as the screen draws it: display data only, with no sentence, no URL and no image of any kind. */
data class BotRow(
    val id: String,
    val name: String,
    val role: String?,
    val ring: RingMark,
    val model: BotModelLine?,
    /** The permission ids as they arrived, in order: an id this build does not know is one more line in the list (§2 rule 4). */
    val permissions: List<String>,
    /** How many skills the row carries; null when the field did not arrive, so the screen draws no count. */
    val skillsCount: Int?,
    /** Initials or ONE emoji — the row's own avatar, or initials from its name. Never a URL, a path or image data. */
    val avatar: String,
)

/** The model a bot runs on, as its parts: the screen writes the line and this file writes no word of it. */
data class BotModelLine(val provider: String, val id: String, val local: Boolean)

/** The ring of §3.1: a ring this build knows, the word that arrived when it does not, or no ring at all. */
sealed interface RingMark {
    data class Known(val ring: KnownRing) : RingMark

    data class Unknown(val word: String) : RingMark

    data object None : RingMark
}

/** §3.1's own ring values. Every other word is drawn as it arrived (§2 rule 4) and none of them is a decision. */
enum class KnownRing { WORKING, WAITING, DONE, IDLE, ERROR }

/**
 * The bot list and the «Hoy» shelf as display models. Pure: no Android, no Compose, no network, no URL and no sentence — the
 * screen resolves catalogue keys. An unknown vocabulary value is drawn as the word that arrived and never guessed (§2 rule 4);
 * the decoder has already validated the avatar, so a row without one gets deterministic initials from its own name.
 */
object AbitobotsPresenter {
    private val RINGS = mapOf(
        "working" to KnownRing.WORKING, "waiting" to KnownRing.WAITING, "done" to KnownRing.DONE,
        "idle" to KnownRing.IDLE, "error" to KnownRing.ERROR,
    )

    fun bots(frame: ServerMsg.Abitobots): List<BotRow> = frame.bots.map(::row)

    fun row(bot: Abitobot): BotRow = BotRow(
        id = bot.id,
        name = bot.name,
        role = bot.role,
        ring = ringOf(bot.ring),
        model = bot.model?.let { BotModelLine(it.provider, it.id, it.local) },
        permissions = bot.permissions,
        skillsCount = bot.skillsCount,
        avatar = bot.avatar ?: initials(bot.name),
    )

    private fun ringOf(word: String?): RingMark = when {
        word == null -> RingMark.None
        else -> RINGS[word]?.let(RingMark::Known) ?: RingMark.Unknown(word)
    }

    /**
     * Initials from the name, deterministic: the first code point of each of the first two words, upper-cased. When the first word
     * starts with something that is not a letter or a digit (an emoji), that code point ALONE is the avatar, so an emoji is never cut
     * in half and never joined to a letter. A name with no code point — which the decoder never produces — gives no avatar.
     */
    fun initials(name: String): String {
        // The decoder already made the name one bounded line with no control character, so words are separated by spaces.
        val words = name.trim().split(' ').filter { it.isNotEmpty() }
        val first = words.firstOrNull()?.firstCodePoint() ?: return ""
        if (!first.isALetterOrADigit()) return first
        val second = words.getOrNull(1)?.firstCodePoint()?.takeIf { it.isALetterOrADigit() }.orEmpty()
        return (first + second).uppercase()
    }

    /** The first code point, whole: a surrogate pair is never split into half an emoji. */
    private fun String.firstCodePoint(): String = substring(0, offsetByCodePoints(0, 1))

    private fun String.isALetterOrADigit(): Boolean = Character.isLetterOrDigit(codePointAt(0))

    /**
     * The «Hoy» shelf a `hoy` frame leaves on screen, and whether that frame carried rows this build could not draw.
     *
     * §13 settles the first half: the `hoy` frame that follows a decision REDRAWS the list, so the shelf is ALWAYS the frame's
     * own rows — an empty frame is an empty list, and a decided row can never stay on screen and be approved again (T3e F2).
     * [hasUndrawable] is the second half: a frame whose rows were all skipped also arrives empty, and there the screen says «hay
     * pedidos que esta versión no puede mostrar» instead of «no tenés nada pendiente».
     */
    data class Shelf(val rows: List<HoyItem>, val hasUndrawable: Boolean) {
        companion object {
            /** Nothing on screen and nothing hidden: «no tenés nada pendiente». */
            val EMPTY = Shelf(emptyList(), false)
        }
    }

    fun shelf(frame: ServerMsg.Hoy): Shelf = Shelf(frame.items, frame.skippedRows > 0)
}
