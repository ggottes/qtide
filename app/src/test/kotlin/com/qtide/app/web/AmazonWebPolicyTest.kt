package com.qtide.app.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmazonWebPolicyTest {

    @Test
    fun callbackRequiresTheAuthorizationCodeOnTheLandingPathOrAnAmazonHost() {
        assertTrue(
            AmazonWebPolicy.isCallback(
                "https://www.amazon.com/ap/maplanding?openid.oa2.authorization_code=THECODE&openid.return_to=x",
            ),
        )
        // Marketplace hosts and case-insensitive parameter names are accepted.
        assertTrue(
            AmazonWebPolicy.isCallback(
                "https://www.amazon.de/ap/maplanding?OpenID.OA2.Authorization_Code=abc",
            ),
        )
        assertFalse(AmazonWebPolicy.isCallback(null))
        assertFalse(AmazonWebPolicy.isCallback(""))
        // Landing page without the authorization code (e.g. an error or consent page) is not a callback.
        assertFalse(AmazonWebPolicy.isCallback("https://www.amazon.com/ap/maplanding?openid.assoc_handle=x"))
        // A random host echoing the parameter name must never be treated as the callback.
        assertFalse(
            AmazonWebPolicy.isCallback("https://evil.example/ap/maplanding?openid.oa2.authorization_code=abc"),
        )
    }

    @Test
    fun amazonHostsAndCdnsAreAllowed() {
        assertTrue(AmazonWebPolicy.isAllowed("https://www.amazon.com/ap/signin?openid.return_to=x"))
        assertTrue(AmazonWebPolicy.isAllowed("https://www.amazon.co.uk/ap/signin"))
        assertTrue(AmazonWebPolicy.isAllowed("https://www.amazon.com.tr/ap/signin"))
        assertTrue(AmazonWebPolicy.isAllowed("https://m.media-amazon.com/images/I/x.png"))
        assertFalse(AmazonWebPolicy.isAllowed("https://www.amazon.com.evil.example/ap/signin"))
    }

    @Test
    fun nonAmazonAndLocalSchemesAreRejected() {
        assertFalse(AmazonWebPolicy.isAllowed(null))
        assertFalse(AmazonWebPolicy.isAllowed(""))
        assertFalse(AmazonWebPolicy.isAllowed("https://evil.example/"))
        assertFalse(AmazonWebPolicy.isAllowed("https://amazon.evil.example/"))
        assertFalse(AmazonWebPolicy.isAllowed("about:blank"))
        assertFalse(AmazonWebPolicy.isAllowed("data:text/html,hi"))
        assertFalse(AmazonWebPolicy.isAllowed("blob:https://www.amazon.com/x"))
        assertFalse(AmazonWebPolicy.isAllowed("javascript:alert(1)"))
        assertFalse(AmazonWebPolicy.isAllowed("http://127.0.0.1:8765/0123456789abcdef0123456789abcdef/deezer"))
    }
}
