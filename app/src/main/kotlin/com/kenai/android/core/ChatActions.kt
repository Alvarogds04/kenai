package com.kenai.android.core

/** The things a finished message offers as icons in its own row, in the artboards' order (KN-20 S4, artboard 12). */
enum class MessageAction { COPY, COPY_CODE, SHARE }

/** What the per-message actions (copy, copy code, share) work on. Pure; the system clipboard and share sheet are the screen's. */
object ChatActions {
    /** The message as received (Markdown source), so pasting elsewhere keeps its structure. */
    fun copyText(m: ChatMessage): String = m.text

    /** Actions need finished text: nothing while the answer is still arriving or when there is nothing to copy. */
    fun available(m: ChatMessage): Boolean = m.status != ChatStatus.STREAMING && m.text.isNotBlank()

    /**
     * What this message offers, in the order artboard 12 draws it: copy, copy the code, share. The code action exists only
     * where there is a fenced block to copy, so a plain answer draws two icons and a code answer three, and a message that is
     * still arriving draws none. Selection is not here: the text itself is the selection (the screen wraps it in a
     * `SelectionContainer`), so it is always available and needs no button of its own.
     */
    fun actions(m: ChatMessage): List<MessageAction> {
        if (!available(m)) return emptyList()
        return listOfNotNull(
            MessageAction.COPY,
            if (codeBlocks(m.text).isNotEmpty()) MessageAction.COPY_CODE else null,
            MessageAction.SHARE,
        )
    }

    /** The contents of each fenced code block, without fences or language tag; an unfinished fence runs to the end. */
    fun codeBlocks(text: String): List<String> =
        MarkdownLite.parse(text).filterIsInstance<MdBlock.Code>().map { it.text }

    /** Every code block of the message, separated by a blank line; empty when it has none. */
    fun allCode(text: String): String = codeBlocks(text).joinToString("\n\n")
}
