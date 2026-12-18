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
            SandboxPolicy.classifyUrl("https", "www.cybercritters.net")
        )
        assertEquals(
            NavigationAction.ALLOW_IN_APP,
            SandboxPolicy.classifyUrl("https", "cybercritters.net")
        )
        assertEquals(
            NavigationAction.ALLOW_IN_APP,
            SandboxPolicy.classifyUrl("HTTPS", "WWW.CYBERCRITTERS.NET")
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
    fun cleartextAndUnsafeSchemesAreBlocked() {
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("http", "www.cybercritters.net"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("file", ""))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("content", "media"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("javascript", null))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl("intent", "example.com"))
        assertEquals(NavigationAction.BLOCK, SandboxPolicy.classifyUrl(null, "www.cybercritters.net"))
    }

    @Test
    fun launchAndPrivacyUrlsAreCanonicalHttps() {
        assertTrue(SandboxPolicy.DEFAULT_LAUNCH_URL.startsWith("https://${SandboxPolicy.CANONICAL_HOST}/"))
        assertTrue(SandboxPolicy.PRIVACY_POLICY_URL.startsWith("https://${SandboxPolicy.CANONICAL_HOST}/"))
    }
}
