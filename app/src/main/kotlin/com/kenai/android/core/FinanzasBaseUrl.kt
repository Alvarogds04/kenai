package com.kenai.android.core

import java.net.URI

/** Why an address the owner typed cannot be where finanzas lives. */
enum class BaseUrlProblem {
    /** `http://`: the token would travel in the clear (coordinator decision L2.1); a LAN address needs another decision first. */
    CLEARTEXT,

    /** No `https://` at all. */
    NOT_HTTPS,

    /** `owner:secret@host`: a credential in the address would end up in a log and in the request line. */
    USERINFO,

    /** A `?query` or a `#fragment`: nothing of a request may ride in the URL (S5). */
    QUERY_OR_FRAGMENT,

    /** Not an absolute address with a host. */
    MALFORMED,
}

sealed interface BaseUrlParse {
    data class Accepted(val url: FinanzasBaseUrl) : BaseUrlParse
    data class Rejected(val problem: BaseUrlProblem) : BaseUrlParse
}

/**
 * Where finanzas lives (KN-37 T1): the owner's own address, https only (L2.1). A trailing slash is normalised away, so
 * `https://host/path/` and `https://host/path` are the same base and [FinanzasRequest.url] appends the contract's path.
 * It never carries a token: a userinfo or a query is refused at parse time (S5). A port outside 1..65535 is refused here
 * too (advisory G), so no connection is ever built with a number the platform would reject: a typed address is either
 * accepted as it is, or answered with the problem it has.
 */
class FinanzasBaseUrl private constructor(val value: String) {
    override fun toString(): String = value

    companion object {
        fun parse(typed: String): BaseUrlParse {
            val text = typed.trim()
            if (text.isEmpty()) return BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED)
            val uri = try {
                URI(text)
            } catch (_: Exception) {
                return BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED)
            }
            val scheme = uri.scheme?.lowercase() ?: return BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED)
            if (scheme != "https") {
                return BaseUrlParse.Rejected(if (scheme == "http") BaseUrlProblem.CLEARTEXT else BaseUrlProblem.NOT_HTTPS)
            }
            if (uri.rawUserInfo != null) return BaseUrlParse.Rejected(BaseUrlProblem.USERINFO)
            if (uri.rawQuery != null || uri.rawFragment != null) return BaseUrlParse.Rejected(BaseUrlProblem.QUERY_OR_FRAGMENT)
            if (uri.host.isNullOrBlank()) return BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED)
            if (uri.port != ABSENT_PORT && uri.port !in MIN_PORT..MAX_PORT) return BaseUrlParse.Rejected(BaseUrlProblem.MALFORMED)
            return BaseUrlParse.Accepted(FinanzasBaseUrl(text.trimEnd('/')))
        }

        /** What `URI` answers when the address names no port at all. */
        private const val ABSENT_PORT = -1
        private const val MIN_PORT = 1
        private const val MAX_PORT = 65535
    }
}
