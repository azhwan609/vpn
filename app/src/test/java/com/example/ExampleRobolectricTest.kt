package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.NavSection
import com.example.data.OpenRouterService
import com.example.data.ProxyConfigDraft
import com.example.data.ProxyConfigEngine
import com.example.data.ProxyProtocol
import com.example.data.SecurityType
import com.example.data.TransportType
import com.example.omega.NetworkTelemetryEngine
import com.example.omega.OmegaDefaults
import com.example.omega.OmegaServerNode
import com.example.omega.ProfileId
import com.example.omega.ServerPanelApiClient
import com.example.omega.formatBytesPerSec
import com.example.omega.formatDurationClock
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
// Robolectric emulates SDK 35 in unit tests; the app itself still compiles/targets SDK 36.
@Config(sdk = [35])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Omega Titan", appName)
  }

  @Test
  fun `verify openRouter default model is kimi`() {
    assertEquals("moonshotai/kimi-k2", OpenRouterService.DEFAULT_MODEL)
  }

  @Test
  fun `verify threads nav section is present`() {
    val threadsSection = NavSection.THREADS
    assertEquals("@Threads", threadsSection.label)
    assertNotNull(threadsSection)
  }

  @Test
  fun `verify omega titan profiles include instagram stable with static lock`() {
    val profiles = OmegaDefaults.profiles()
    assertEquals(5, profiles.size)
    val igProfile = profiles.firstOrNull { it.id == ProfileId.INSTAGRAM_STABLE.name }
    assertNotNull(igProfile)
    assertTrue(igProfile!!.lockStaticIp)
    assertTrue(igProfile.blockIpv6Leaks)
  }

  @Test
  fun `verify wireguard and openvpn templates and formatters`() {
    val node = OmegaServerNode(
      name = "FRA-WG-01",
      countryCode = "DE",
      city = "Frankfurt",
      host = "vpn.example.com",
      port = 51820,
      wgPublicKey = "pubKeySample123",
      dnsServer = "9.9.9.9"
    )
    val wg = NetworkTelemetryEngine.buildWireGuardTemplate(node)
    assertTrue(wg.contains("Endpoint = vpn.example.com:51820"))
    assertTrue(wg.contains("PublicKey = pubKeySample123"))
    assertTrue(wg.contains("DNS = 9.9.9.9"))

    val ovpn = NetworkTelemetryEngine.buildOpenVpnTemplate(node)
    assertTrue(ovpn.contains("remote vpn.example.com 51820"))
    assertTrue(ovpn.contains("cipher AES-256-GCM"))

    assertEquals("00:01:05", formatDurationClock(65L))
    assertEquals("01:02:03", formatDurationClock(3723L))
    assertEquals("512 B/s", formatBytesPerSec(512L))
    assertEquals("2 KB/s", formatBytesPerSec(2048L))
    assertEquals("1.5 MB/s", formatBytesPerSec(1_572_864L))
  }

  @Test
  fun `verify panel api client rejects cleartext http and invalid urls`() = runBlocking {
    val client = ServerPanelApiClient()
    val invalidRes = client.fetch3xUiInbounds("not-a-url", "admin", "pass", allowInsecureTls = false)
    assertTrue(invalidRes.isFailure)

    val httpRes = client.fetch3xUiInbounds("http://panel.example.com:2053", "admin", "pass", allowInsecureTls = false)
    assertTrue(httpRes.isFailure)
    assertTrue(httpRes.exceptionOrNull()?.message?.contains("HTTPS", ignoreCase = true) == true)
  }

  @Test
  fun `verify vless reality uri build and parse roundtrip`() {
    val draft = ProxyConfigDraft(
      protocol = ProxyProtocol.VLESS,
      remark = "DE-Reality",
      address = "198.51.100.10",
      port = "443",
      uuid = "11111111-2222-3333-4444-555555555555",
      flow = "xtls-rprx-vision",
      transport = TransportType.TCP,
      security = SecurityType.REALITY,
      sni = "www.microsoft.com",
      fingerprint = "chrome",
      realityPublicKey = "testPublicKey123",
      realityShortId = "abcd1234",
      realitySpiderX = "/"
    )

    val uri = ProxyConfigEngine.buildShareUri(draft)
    assertTrue(uri.startsWith("vless://11111111-2222-3333-4444-555555555555@198.51.100.10:443?"))
    assertTrue(uri.contains("security=reality"))
    assertTrue(uri.contains("pbk=testPublicKey123"))
    assertTrue(uri.endsWith("#DE-Reality"))

    val parsed = ProxyConfigEngine.parseShareUri(uri).getOrThrow()
    assertEquals(ProxyProtocol.VLESS, parsed.protocol)
    assertEquals("198.51.100.10", parsed.address)
    assertEquals("443", parsed.port)
    assertEquals("xtls-rprx-vision", parsed.flow)
    assertEquals(SecurityType.REALITY, parsed.security)
    assertEquals("testPublicKey123", parsed.realityPublicKey)
  }

  @Test
  fun `verify trojan ws tls uri and json generation`() {
    val draft = ProxyConfigDraft(
      protocol = ProxyProtocol.TROJAN,
      remark = "Trojan-Edge",
      address = "edge.example.com",
      port = "8443",
      trojanPassword = "SecretPass123",
      transport = TransportType.WS,
      wsPath = "/ws-edge",
      wsHost = "edge.example.com",
      security = SecurityType.TLS,
      sni = "edge.example.com"
    )

    val uri = ProxyConfigEngine.buildShareUri(draft)
    assertTrue(uri.startsWith("trojan://SecretPass123@edge.example.com:8443?"))
    assertTrue(uri.contains("type=ws"))
    assertTrue(uri.contains("security=tls"))

    val json = ProxyConfigEngine.buildXrayOutboundJson(draft)
    assertTrue(json.contains("\"protocol\": \"trojan\""))
    assertTrue(json.contains("\"password\": \"SecretPass123\""))
    assertTrue(json.contains("\"network\": \"ws\""))
  }
}
