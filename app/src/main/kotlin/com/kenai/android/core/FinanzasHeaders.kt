package com.kenai.android.core

/**
 * One header out of an answer whose lines arrive as two accessors (KN-37 T1b). The two platforms hand the list over
 * differently: the JDK's `HttpsURLConnection` puts the STATUS LINE at index 0 (a null key, and `HTTP/1.1 401 Unauthorized`
 * as its value), while Android's OkHttp-backed `HttpURLConnection` starts at the first real header — UNVERIFIED on a device.
 * So the walk starts at 0, SKIPS any index whose key is null, ends at the first index whose VALUE is null (the end of the
 * list on both), matches the name case-insensitively, returns the first value trimmed and cut to [MAX_CHARS], is bounded,
 * and never throws: an accessor that throws is no header at all. Taking a null key as the end lost the header of every JDK
 * answer, which is how a finanzas `401` carrying `WWW-Authenticate: Bearer` was answered as an Access refusal (R1-001).
 */
object FinanzasHeaders {
    /** What may be kept of a header (a scheme and its realm, never a whole answer): nothing here is ever printed (item 4). */
    const val MAX_CHARS = 256

    /** How many fields an answer may be walked for: a bound on a hostile answer, far above any real one. */
    const val MAX_FIELDS = 200

    /** The FIRST line named [name] (case-insensitively), trimmed and cut to [MAX_CHARS]; null when the answer has none. */
    fun firstHeader(name: String, keyAt: (Int) -> String?, valueAt: (Int) -> String?): String? {
        for (index in 0 until MAX_FIELDS) {
            val value = try { valueAt(index) } catch (_: Exception) { return null } ?: return null
            val key = try { keyAt(index) } catch (_: Exception) { return null }
            if (key != null && key.equals(name, ignoreCase = true)) return value.trim().take(MAX_CHARS)
        }
        return null
    }
}
