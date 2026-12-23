package com.example

import com.example.data.MtProxyLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MtProxyLinkTest {

    @Test
    fun parsesTelegramDeepLink() {
        val cfg = MtProxyLink.parse(
            "https://t.me/proxy?server=203.0.113.7&port=443&secret=dd00112233445566778899aabbccddeeff"
        ).getOrThrow()
        assertEquals("203.0.113.7", cfg.server)
        assertEquals(443, cfg.port)
        assertTrue(cfg.secret.startsWith("dd"))
        assertTrue(cfg.toTelegramDeepLink().startsWith("https://t.me/proxy?server=203.0.113.7"))
    }

    @Test
    fun parsesTgSchemeAndBareForm() {
        val a = MtProxyLink.parse("tg://proxy?server=mt.example.com&port=8443&secret=ee00112233445566778899aabbccddeeff").getOrThrow()
        assertEquals("mt.example.com", a.server)
        assertEquals(8443, a.port)
        val b = MtProxyLink.parse("mt.example.com:8443:ee00112233445566778899aabbccddeeff").getOrThrow()
        assertEquals(a, b)
    }

    @Test
    fun rejectsGarbage() {
        assertTrue(MtProxyLink.parse("").isFailure)
        assertTrue(MtProxyLink.parse("https://t.me/proxy?server=&port=443&secret=abc").isFailure)
        assertTrue(MtProxyLink.parse("https://t.me/proxy?server=1.2.3.4&port=99999&secret=00112233445566778899aabbccddeeff").isFailure)
    }
}
