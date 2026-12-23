package com.example

import com.example.data.RenderWsMint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RenderWsMintTest {
    @Test fun extractsUriFromMintResponse() {
        val json = "{\"uri\":\"vless://abc@omega-ws-core.onrender.com:443?security=tls#Omega\"}"
        assertEquals("vless://abc@omega-ws-core.onrender.com:443?security=tls#Omega", RenderWsMint.parseMintUri(json))
    }
    @Test fun rejectsResponsesWithoutUri() {
        assertNull(RenderWsMint.parseMintUri("{\"error\":\"unauthorized\"}"))
    }
}
