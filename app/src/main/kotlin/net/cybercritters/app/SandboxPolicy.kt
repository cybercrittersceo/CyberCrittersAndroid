// SPDX-License-Identifier: GPL-3.0-only
package net.cybercritters.app

enum class NavigationAction {
    ALLOW_IN_APP,
    OPEN_EXTERNAL,
    BLOCK
}

object SandboxPolicy {
    const val CANONICAL_HOST = "www.cybercritters.net"
    const val APEX_HOST = "cybercritters.net"
    const val DEFAULT_LAUNCH_URL = "https://www.cybercritters.net/?source=android-app"
    const val PRIVACY_POLICY_URL = "https://www.cybercritters.net/privacy.html"

    private val sandboxHosts = setOf(CANONICAL_HOST, APEX_HOST)
    private val externalActionSchemes = setOf("mailto", "tel")

    fun classifyUrl(scheme: String?, host: String?): NavigationAction {
        val normalizedScheme = scheme?.lowercase() ?: return NavigationAction.BLOCK
        if (normalizedScheme in externalActionSchemes) {
            return NavigationAction.OPEN_EXTERNAL
        }
        if (normalizedScheme != "https") {
            return NavigationAction.BLOCK
        }
        val normalizedHost = host?.lowercase()?.takeIf { it.isNotBlank() }
            ?: return NavigationAction.BLOCK
        return if (normalizedHost in sandboxHosts) {
            NavigationAction.ALLOW_IN_APP
        } else {
            NavigationAction.OPEN_EXTERNAL
        }
    }

    fun isInAppOrigin(scheme: String?, host: String?): Boolean =
        classifyUrl(scheme, host) == NavigationAction.ALLOW_IN_APP
}
