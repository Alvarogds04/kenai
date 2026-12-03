package com.kenai.android.core

/**
 * The six Widgets KN-26 retired (S4), each with where its function lives now, so the app can say it in Settings instead of a user losing a
 * Widget without a word (S2). Two tables, EN and ES, picked like [Words] with [of]; the names are the ones the home screen showed, so the
 * explanation speaks about the gap the user is looking at, and every line points only at Widgets the picker still offers.
 */
class RetiredWidgets private constructor(val entries: List<Retired>) {
    /** One retired Widget: the name the home screen showed, and the one plain line saying where its function lives now. */
    data class Retired(val name: String, val where: String)

    companion object {
        private val EN = RetiredWidgets(
            listOf(
                Retired("Kenai and your top agent (2x2)", "Its face and its agent are now in «Sessions & activity»."),
                Retired("One-line status (4x1)", "The top agent is now the first row of «Sessions & activity»."),
                Retired("All your agents", "Its rows are now «Sessions & activity», the 4x3 size."),
                Retired("Approvals waiting", "Its pending rows and its button are now in «Sessions & activity»."),
                Retired("Finished today", "The count is now a line in «Sessions & activity», marked approx. (this phone)."),
                Retired("Agents' mood", "Kenai's face is now in «Sessions & activity» and in «Big status»."),
            ),
        )
        private val ES = RetiredWidgets(
            listOf(
                Retired("Kenai y tu agente principal (2x2)", "Su cara y su agente están ahora en «Sesiones y actividad»."),
                Retired("Estado en una línea (4x1)", "El agente principal es ahora la primera fila de «Sesiones y actividad»."),
                Retired("Todos tus agentes", "Sus filas están ahora en «Sesiones y actividad», el tamaño 4x3."),
                Retired("Aprobaciones pendientes", "Sus filas pendientes y su botón están ahora en «Sesiones y actividad»."),
                Retired("Terminadas hoy", "El conteo es ahora una línea en «Sesiones y actividad», marcada aprox. (este teléfono)."),
                Retired("Ánimo de los agentes", "La cara de Kenai está ahora en «Sesiones y actividad» y en «Estado grande»."),
            ),
        )

        /** The table for [w]: Spanish for [Words.ES], English otherwise, like [Words.current]. */
        fun of(w: Words): RetiredWidgets = if (w === Words.ES) ES else EN
    }
}
