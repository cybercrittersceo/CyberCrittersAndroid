// SPDX-License-Identifier: GPL-3.0-only
package net.cybercritters.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SandboxPolicyTest {

    @Test
    fun cyberCrittersOriginsStayInsideSandbox() {
        assertEquals(
            NavigationAction.ALLOW_IN_APP,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "/")
        )
        assertEquals(
            NavigationAction.ALLOW_IN_APP,
            SandboxPolicy.classifyUrl("https", "cybercritters.net", 443, null, "/blog.html")
        )
        assertEquals(
            NavigationAction.ALLOW_IN_APP,
            SandboxPolicy.classifyUrl("HTTPS", "WWW.CYBERCRITTERS.NET", -1, null, "/faq.html")
        )
        assertTrue(SandboxPolicy.isInAppOrigin("https", "www.cybercritters.net"))
    }

    @Test
    fun externalHttpsAndMailtoOpenOutsideSandbox() {
        assertEquals(
            NavigationAction.OPEN_EXTERNAL,
            SandboxPolicy.classifyUrl("https", "cybercritters-shop.fourthwall.com")
        )
        assertEquals(
            NavigationAction.OPEN_EXTERNAL,
            SandboxPolicy.classifyUrl("https", "www.reddit.com")
        )
        assertEquals(
            NavigationAction.OPEN_EXTERNAL,
            SandboxPolicy.classifyUrl("mailto", null)
        )
        assertFalse(SandboxPolicy.isInAppOrigin("https", "cybercritters-shop.fourthwall.com"))
    }

    @Test
    fun cleartextUnsafeSchemesAuthoritySpoofingAndAdminRoutesAreBlocked() {
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("http", "www.cybercritters.net"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("file", ""))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("content", "media"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("javascript", null))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("intent", "example.com"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl(null, "www.cybercritters.net"))
        // Authority spoofing & non-standard ports
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, "attacker:pass", "/")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", 8443, null, "/")
        )
        // Admin editor route blocked in consumer mobile app (including traversal & percent-encoding tricks)
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "/article-editor.html")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "/ARTICLE-EDITOR")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "//article-editor.html")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "/blog/../article-editor.html")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net", -1, null, "/%61rticle-editor.html")
        )
        assertEquals(
            NavigationAction.BLOCK,
            SandboxPolicy.classifyUrl("mailto", null, -1, null, "test@example.com\r\nBcc:evil@example.com")
        )
    }

    @Test
    fun launchAndPrivacyUrlsAreCanonicalHttps() {
        assertTrue(SandboxPolicy.DEFAULT_LAUNCH_URL.startsWith("https://${SandboxPolicy.CANONICAL_HOST}/"))
        assertTrue(SandboxPolicy.PRIVACY_POLICY_URL.startsWith("https://${SandboxPolicy.CANONICAL_HOST}/"))
    }
}
