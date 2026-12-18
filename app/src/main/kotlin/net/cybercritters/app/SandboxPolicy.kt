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
    private val blockedInAppPaths = setOf("/article-editor.html", "/article-editor")

    fun classifyUrl(
        scheme: String?,
        host: String?,
        port: Int = -1,
        userInfo: String? = null,
        path: String? = null
    ): NavigationAction {
        val normalizedScheme = scheme?.lowercase() ?: return NavigationAction.BLOCK
        if (normalizedScheme in externalActionSchemes) {
            return NavigationAction.OPEN_EXTERNAL
        }
        if (normalizedScheme != "https") {
            return NavigationAction.BLOCK
        }
        // Reject authority-confusion tricks (user:pass@host) and non-HTTPS ports
        if (!userInfo.isNullOrEmpty()) {
            return NavigationAction.BLOCK
        }
        if (port != -1 && port != 443) {
            return NavigationAction.BLOCK
        }
        val normalizedHost = host?.lowercase()?.takeIf { it.isNotBlank() }
            ?: return NavigationAction.BLOCK
        if (normalizedHost in sandboxHosts) {
            val normalizedPath = path?.lowercase()?.trimEnd('/') ?: ""
            if (normalizedPath in blockedInAppPaths) {
                return NavigationAction.BLOCK
            }
            return NavigationAction.ALLOW_IN_APP
        }
        return NavigationAction.OPEN_EXTERNAL
    }

    fun isInAppOrigin(
        scheme: String?,
        host: String?,
        port: Int = -1,
        userInfo: String? = null,
        path: String? = null
    ): Boolean = classifyUrl(scheme, host, port, userInfo, path) == NavigationAction.ALLOW_IN_APP
}
