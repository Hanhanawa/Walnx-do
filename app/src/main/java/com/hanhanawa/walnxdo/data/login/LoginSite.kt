package com.hanhanawa.walnxdo.data.login

import java.net.URI
import java.net.URISyntaxException

internal object LoginSite {
    const val ENTRY = "https://linux.do/login"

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

    fun isChallengePage(address: String): Boolean = trusted(address)?.rawPath?.trimEnd('/') == "/challenge"

    fun hasChallengeHeader(headers: Map<String, String>?): Boolean = headers?.any { (name, value) ->
        name.equals("cf-mitigated", ignoreCase = true) && value.equals("challenge", ignoreCase = true)
    } == true
}
