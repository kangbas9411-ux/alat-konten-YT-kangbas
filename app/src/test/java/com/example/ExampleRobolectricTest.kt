package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.util.HtmlExportTarget
import com.example.util.StudioHtmlExporter
import java.io.File
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Kangbas Studio", appName)
  }

  @Test
  fun `all in one html contains all embedded modules, theme picker, and qris`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val html = StudioHtmlExporter.generateHtmlContent(context, HtmlExportTarget.ALL_STUDIO)
    assertTrue(html.contains("<!DOCTYPE html>"))
    assertTrue(html.contains("data:image/jpeg;base64,"))
    assertTrue(html.contains("id:\"ngaji\""))
    assertTrue(html.contains("id:\"music\""))
    assertTrue(html.contains("id:\"video\""))
    assertTrue(html.contains("id:\"animasi\""))
    assertTrue(html.contains("id:\"sniper\""))
    assertTrue(html.contains("id:\"email\""))
    assertTrue(html.contains("id=\"themeModal\""))
    assertTrue(html.contains("id=\"topbarCreditBox\""))
    assertTrue(html.contains("PENGATURAN KUNCI"))
    assertTrue(html.contains("https://aistudio.google.com/apikey"))
    assertTrue(html.contains("https://kie.ai/api-key"))
    assertTrue(html.contains("https://platform.openai.com/api-keys"))
    assertTrue(html.contains("ChatGPT"))
    assertTrue(html.contains("Gemini AI"))
    assertTrue(html.contains("tool-card-blur-bg"))
    assertTrue(html.contains("viewBox=\"0 0 64 64\""))
    assertTrue(html.contains("ANIMASI FOTO"))
    assertTrue(html.contains("Selamat Berkarya!"))
    assertTrue(!html.contains("Siapa yang bertahan akan menemukan jalannya"))
    assertTrue(!html.contains("AMAN AJA"))

    val animasiHtml = context.assets.open("aistudio/animasi_studio.html")
      .bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
    assertTrue(animasiHtml.contains("capOverlayCanvas"))
    assertTrue(animasiHtml.contains("decodeAudioDurationExact"))
    assertTrue(animasiHtml.contains("capAudioFile"))

    val projectRoot = File(System.getProperty("user.dir") ?: ".").let { dir ->
      if (dir.name == "app") dir.parentFile ?: dir else dir
    }
    val rootIndex = File(projectRoot, "index.html")
    assertTrue(rootIndex.exists() && rootIndex.length() > 100_000L)
    assertEquals(html, rootIndex.readText(StandardCharsets.UTF_8))
  }
}
