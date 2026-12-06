package com.kenai.android.ui

import com.kenai.android.core.AbitobotsPresenter
import com.kenai.android.core.BotRow
import com.kenai.android.link.HoyItem
import com.kenai.android.link.ServerMsg
import com.kenai.android.link.Wire

/**
 * KN-43 T4b (S1, S4): the fixture screens' data, built by the REAL decoder from the same lines
 * `app/src/test/resources/abitobots/` holds — never read at runtime, because a phone has no test resources, and never hand-built,
 * because the point of the preview is to show what [Wire] and [AbitobotsPresenter] really make of a frame. The lines are the
 * fixtures' own shape: `linkAbitobots` with one bot whose ring word this build does not know (and an emoji avatar) and
 * `linkHoy` with the four cards the policy decides — `read`, the approvable `network` on `api.coingecko.com`, the `execute` that
 * is the computer's, and one permission this build does not know — plus an empty `hoy` and an all-skipped one (L5).
 */
object AbitobotsFixtures {
    private const val BOTS = """
        {"type":"abitobots","id":"fixture-bots","abitobots":[
        {"id":"finanzas","kind":"abitobot","name":"Finanzas","role":"Sigue tus posiciones y te cuenta qué cambió","status":"active",
         "ring":"waiting","official":true,"avatar":"F","colour":"amber","model":{"provider":"local-abito","id":"qwen4:8b","local":true},
         "permissions":["read","network"],"skills":[{"id":"cotizaciones"}],"createdAt":1796465524000},
        {"id":"noticias","kind":"abitobot","name":"Noticias","role":"Resume lo que pasó hoy","status":"active","ring":"sleeping",
         "avatar":"📰","model":{"provider":"local-abito","id":"qwen4:8b","local":true},"permissions":["read","telepathy"]},
        {"id":"agent:koda","kind":"agent","name":"Koda","ring":"idle","avatar":"K",
         "model":{"provider":"anthropic","id":"claude-sonnet-4-5","local":false}}],"truncated":false}
    """

    private const val HOY = """
        {"type":"hoy","id":"fixture-hoy","items":[
        {"id":"a1","minikoda":"finanzas","kind":"tool_call","status":"pending","tool":"read_file","grant":{"permission":"read"},
         "code":"tool_blocked","detail":"Cotizaciones.pbxproj","text":"«Finanzas» pidió «read_file» y no está en sus permisos.","createdAt":1796555102000},
        {"id":"a2","minikoda":"finanzas","kind":"tool_call","status":"pending","tool":"net_fetch",
         "grant":{"permission":"network","host":"api.coingecko.com"},"detail":"https://api.coingecko.com/v3/quotes",
         "text":"«Finanzas» pidió «net_fetch» y no está en sus permisos. Aprobar se lo permite; esta llamada no se repite.","createdAt":1796555102000},
        {"id":"a3","minikoda":"finanzas","kind":"tool_call","status":"pending","tool":"bash","grant":{"permission":"execute"},
         "text":"«Finanzas» pidió «bash» y no está en sus permisos.","createdAt":1796555102000},
        {"id":"a4","minikoda":"noticias","kind":"tool_call","status":"pending","tool":"send_money","grant":{"permission":"telepathy"},
         "text":"«Noticias» pidió «send_money» y no está en sus permisos.","createdAt":1796555102000}],"truncated":false}
    """

    private const val EMPTY = """{"type":"hoy","id":"fixture-empty","items":[],"truncated":false}"""

    /** One row this build cannot draw (`weather` is not a `hoy` kind it knows), so the shelf has no rows and one skipped (L5). */
    private const val UNDRAWABLE = """
        {"type":"hoy","id":"fixture-undrawable","items":[
        {"id":"b1","minikoda":"finanzas","kind":"weather","status":"pending","text":"Llueve el martes."}],"truncated":false}
    """

    /** What the decoder makes of the bot frame: no hand-written [BotRow] anywhere in the app. */
    val bots: List<BotRow> = AbitobotsPresenter.bots(frame<ServerMsg.Abitobots>(BOTS))

    /** The four «Hoy» rows as the presenter shelves them, so the screen decides each card with the real policy. */
    val shelf: AbitobotsPresenter.Shelf = AbitobotsPresenter.shelf(frame<ServerMsg.Hoy>(HOY))

    /** Nothing pending and nothing hidden: the sentence L5 reserves for exactly that case. */
    val emptyShelf: AbitobotsPresenter.Shelf = AbitobotsPresenter.shelf(frame<ServerMsg.Hoy>(EMPTY))

    /** A frame whose only row was skipped: the note, never «nothing pending». */
    val undrawableShelf: AbitobotsPresenter.Shelf = AbitobotsPresenter.shelf(frame<ServerMsg.Hoy>(UNDRAWABLE))

    /** The row a card is opened on, by id: the sheet decides the row it is handed, and the preview hands it this one. */
    fun row(id: String): HoyItem? = shelf.rows.firstOrNull { it.id == id }

    /** The line decoded as the frame it must be: a fixture that stops decoding fails loudly in the preview, never silently. */
    private inline fun <reified T : ServerMsg> frame(line: String): T =
        requireNotNull(Wire.decodeServer(line) as? T) { "the fixture does not decode as ${T::class.simpleName}" }
}
