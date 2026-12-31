package com.hanhanawa.walnxdo.data.login

import java.net.URI
import java.net.URISyntaxException

internal object LoginSite {
    private const val CHALLENGE_PATH = "/challenge"
    private const val CHALLENGE_QUERY_PREFIX = "__cf_chl_"
    const val ENTRY = "https://linux.do/login"
    const val CHALLENGE = "https://linux.do$CHALLENGE_PATH"

    private fun trusted(address: String): URI? {
        val uri = try {
            URI(address)
        } catch (_: URISyntaxException) {
            return null
        }
        return uri.takeIf {
            it.scheme.equals("https", ignoreCase = true) &&
                (it.rawAuthority.equals("linux.do", ignoreCase = true) ||
                    it.rawAuthority.equals("linux.do:443", ignoreCase = true))
        }
    }

    fun permits(address: String): Boolean = trusted(address) != null

    fun isChallengePage(address: String): Boolean {
        val uri = trusted(address) ?: return false
        if (uri.rawPath?.trimEnd('/') == CHALLENGE_PATH) return true
        return uri.rawQuery.orEmpty().split('&').any { it.substringBefore('=').startsWith(CHALLENGE_QUERY_PREFIX) }
    }

    fun hasChallengeHeader(headers: Map<String, String>?): Boolean = headers?.any { (name, value) ->
        name.equals("cf-mitigated", ignoreCase = true) && value.equals("challenge", ignoreCase = true)
    } == true
}
