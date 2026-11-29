package com.example

import com.example.data.repository.ApiProviderType
import com.example.data.repository.KieVideoModelSpec
import com.example.data.repository.StoredApiKey
import com.example.data.repository.StudioIntegrationConfig
import com.example.data.repository.StudioIntegrationRepository
import com.example.util.SmartTypoHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `seedance v1 lite 480p estimates 10 credits for 5s`() {
    assertEquals(10, KieVideoModelSpec.SEEDANCE_V1_LITE.estimateCredits(5, "480p", false))
    assertEquals(315, KieVideoModelSpec.SEEDANCE_2_5.estimateCredits(5, "720p", false))
  }

  @Test
  fun `credit formatter handles integer and decimal cleanly`() {
    assertEquals("88", StudioIntegrationRepository.formatCredits(88.0))
    assertEquals("109.9", StudioIntegrationRepository.formatCredits(109.9))
  }

  @Test
  fun `smart typo helper fixes common creator typos`() {
    val res = SmartTypoHelper.normalizePhraseLocally("tutrial vidio snematik murotal")
    assertTrue(res.wasCorrected)
    assertTrue(res.normalized.contains("tutorial"))
    assertTrue(res.normalized.contains("video"))
    assertTrue(res.normalized.contains("sinematik"))
    assertTrue(res.normalized.contains("murottal"))
  }

  @Test
  fun `smart bulk key parser detects AIza AQ and labeled multi-provider keys`() {
    val raw = """
      # Google keys
      AIzaSyDummyGoogleKeyForTesting1234567890
      gemini: AQ.Ab8DummyVertexExpressKey123456
      suno: suno_dummy_token_abcdef123456
      kie: kie_dummy_token_abcdef123456
    """.trimIndent()

    val parsed = StudioIntegrationRepository.parseBulkKeys(raw, ApiProviderType.AUTO)
    assertEquals(4, parsed.size)
    assertTrue(parsed.any { it.isGemini && it.key.startsWith("AIza") })
    assertTrue(parsed.any { it.isGemini && it.key.startsWith("AQ.") })
    assertTrue(parsed.any { !it.isGemini && it.providerHint == ApiProviderType.SUNO_API })
    assertTrue(parsed.any { !it.isGemini && it.providerHint == ApiProviderType.KIE_AI })
  }

  @Test
  fun `smart bulk parser and format detector recognize new providers`() {
    assertEquals(
      ApiProviderType.REPLICATE,
      StudioIntegrationRepository.inferProviderFromKeyFormat("r8_DummyReplicateToken1234567890")
    )
    assertEquals(
      ApiProviderType.ELEVENLABS,
      StudioIntegrationRepository.inferProviderFromKeyFormat("sk_DummyElevenLabsToken1234567890")
    )
    assertNull(
      StudioIntegrationRepository.inferProviderFromKeyFormat("sk-DummyOpenAiToken1234567890")
    )
    assertEquals(
      ApiProviderType.RUNWAY,
      StudioIntegrationRepository.inferProviderFromKeyFormat("key_DummyRunwayToken1234567890")
    )
    assertEquals(
      ApiProviderType.FAL_AI,
      StudioIntegrationRepository.inferProviderFromKeyFormat("a1b2c3d4-e5f6:998877665544aabb")
    )

    val raw = """
      r8_DummyReplicateToken1234567890
      sk_DummyElevenLabsToken1234567890
      key_DummyRunwayToken1234567890
      a1b2c3d4-e5f6:998877665544aabb
      aiml: aiml_dummy_token_1234567890
      musicapi: musapi_dummy_token_1234567890
      piapi: piapi_dummy_token_1234567890
    """.trimIndent()

    val parsed = StudioIntegrationRepository.parseBulkKeys(raw, ApiProviderType.AUTO)
    assertEquals(7, parsed.size)
    assertTrue(parsed.any { it.providerHint == ApiProviderType.REPLICATE })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.ELEVENLABS })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.RUNWAY })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.FAL_AI && it.key.contains(":") })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.AIML_API })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.MUSICAPI })
    assertTrue(parsed.any { it.providerHint == ApiProviderType.PIAPI })
  }

  @Test
  fun `totalKnownCredits sums all non-error provider balances`() {
    val config = StudioIntegrationConfig(
      keys = listOf(
        StoredApiKey(key = "k1", provider = ApiProviderType.KIE_AI, lastCredits = 100.0, isError = false),
        StoredApiKey(key = "k2", provider = ApiProviderType.SUNO_API, lastCredits = 50.5, isError = false),
        StoredApiKey(key = "k3", provider = ApiProviderType.FAL_AI, lastCredits = 25.0, isError = false),
        StoredApiKey(key = "k4", provider = ApiProviderType.MUSICAPI, lastCredits = 40.0, isError = false),
        StoredApiKey(key = "k5", provider = ApiProviderType.ELEVENLABS, lastCredits = 5000.0, isError = false),
        StoredApiKey(key = "k6", provider = ApiProviderType.RUNWAY, lastCredits = 999.0, isError = true),
        StoredApiKey(key = "k7", provider = ApiProviderType.REPLICATE, lastCredits = null, isError = false)
      )
    )

    assertEquals(5215.5, config.totalKnownCredits ?: -1.0, 0.001)
    assertEquals(5215.5, config.totalAllCredits ?: -1.0, 0.001)
    assertEquals(7, config.providerCreditSummaries().size)
    assertEquals(25.0, config.creditsForProvider(ApiProviderType.FAL_AI) ?: -1.0, 0.001)
  }
}
