package com.example.util

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.nio.charset.StandardCharsets

enum class HtmlExportTarget(
    val id: String,
    val label: String,
    val suggestedFileName: String
) {
    ALL_STUDIO(
        id = "all",
        label = "Web Portal kangbas.my.id (1 File index.html)",
        suggestedFileName = "index.html"
    ),
    CLOUDFLARE_WORKER(
        id = "worker",
        label = "Cloudflare Worker (Tanpa ZIP)",
        suggestedFileName = "kangbas-worker.js"
    )
}

object StudioHtmlExporter {

    const val LIVE_WEB_URL = "https://kangbas.my.id/"

    private data class EmbeddedModule(
        val id: String,
        val title: String,
        val icon: String,
        val assetPath: String
    )

    private val modules = listOf(
        EmbeddedModule("ngaji", "Konten Ngaji", "📖", "aistudio/konten_ngaji.html"),
        EmbeddedModule("music", "Musik Pro", "🎵", "aistudio/index_b65593b1.html"),
        EmbeddedModule("video", "Text to Video", "🎬", "aistudio/index_a169c71e.html"),
        EmbeddedModule("animasi", "Animasi Foto", "✨", "aistudio/animasi_studio.html"),
        EmbeddedModule("sniper", "Sniper YT", "🎯", "aistudio/sniper_yt.html"),
        EmbeddedModule("email", "Kangbas Email", "✉️", "aistudio/index_ae5a2b0f.html")
    )

    fun generateHtmlContent(context: Context, target: HtmlExportTarget): String {
        return when (target) {
            HtmlExportTarget.CLOUDFLARE_WORKER -> buildCloudflareWorkerScript(context)
            HtmlExportTarget.ALL_STUDIO -> buildAllInOnePortalHtml(context)
        }
    }

    fun buildCloudflareWorkerScript(context: Context): String {
        val indexHtml = buildAllInOnePortalHtml(context)
        val manifestJson = buildWebManifestJson()
        val swJs = buildServiceWorkerJs()

        fun jsStringLiteral(raw: String): String {
            return org.json.JSONObject.quote(raw)
                .replace("\u2028", "\\u2028")
                .replace("\u2029", "\\u2029")
        }

        val indexLit = jsStringLiteral(indexHtml)
        val manifestLit = jsStringLiteral(manifestJson)
        val swLit = jsStringLiteral(swJs)

        return """
// Kangbas Studio All-in-One Cloudflare Worker (kangbas.my.id)
// Tanpa ZIP: melayani index.html, PWA manifest/sw.js, dan proxy CORS (/proxy & /youtube-proxy).
const INDEX_HTML = $indexLit;
const MANIFEST_JSON = $manifestLit;
const SW_JS = $swLit;

function corsHeaders(extra) {
  const h = new Headers(extra || {});
  h.set('Access-Control-Allow-Origin', '*');
  h.set('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  h.set('Access-Control-Allow-Headers', 'Content-Type, Authorization, X-API-Key, X-Runway-Version, xi-api-key, x-goog-api-key, Accept, Range');
  h.set('Access-Control-Expose-Headers', 'Content-Length, Content-Range, Accept-Ranges, Content-Type');
  return h;
}

function isAllowedPublicTarget(rawUrl) {
  try {
    const u = new URL(rawUrl);
    if (u.protocol !== 'https:' && u.protocol !== 'http:') return null;
    const host = (u.hostname || '').toLowerCase();
    if (!host || host === 'localhost' || host === '0.0.0.0' || host === '::1' || host === '[::1]') return null;
    if (/^(127\.|10\.|192\.168\.|169\.254\.|172\.(1[6-9]|2\d|3[01])\.)/.test(host)) return null;
    return u;
  } catch (e) {
    return null;
  }
}

async function handleProxy(request, reqUrl) {
  const targetRaw = reqUrl.searchParams.get('target') || '';
  const target = isAllowedPublicTarget(targetRaw);
  if (!target) {
    return new Response(JSON.stringify({ error: 'Target URL tidak valid atau tidak diizinkan.' }), {
      status: 400,
      headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
    });
  }
  const init = {
    method: request.method === 'POST' ? 'POST' : 'GET',
    headers: {}
  };
  for (const hName of ['Authorization', 'X-API-Key', 'X-Runway-Version', 'xi-api-key', 'x-goog-api-key', 'Content-Type', 'Accept', 'Range']) {
    const val = request.headers.get(hName);
    if (val) init.headers[hName] = val;
  }
  if (init.method === 'POST') {
    init.body = await request.arrayBuffer();
  }
  const upstream = await fetch(target.toString(), init);
  const outHeaders = corsHeaders();
  for (const hName of ['Content-Type', 'Content-Length', 'Content-Range', 'Accept-Ranges']) {
    const hVal = upstream.headers.get(hName);
    if (hVal) outHeaders.set(hName, hVal);
  }
  return new Response(upstream.body, { status: upstream.status, headers: outHeaders });
}

async function handleQuranProxy(request, reqUrl) {
  const targetRaw = reqUrl.searchParams.get('url') || reqUrl.searchParams.get('target') || '';
  const target = isAllowedPublicTarget(targetRaw);
  if (!target) {
    return new Response('URL Quran tidak valid.', { status: 400, headers: corsHeaders() });
  }
  const reqHeaders = { 'User-Agent': 'Mozilla/5.0 (compatible; KangbasStudio/1.0)', 'Accept': '*/*' };
  const rangeHdr = request.headers.get('Range');
  if (rangeHdr) reqHeaders['Range'] = rangeHdr;
  const upstream = await fetch(target.toString(), { headers: reqHeaders });
  const outHeaders = corsHeaders();
  for (const hName of ['Content-Type', 'Content-Length', 'Content-Range', 'Accept-Ranges']) {
    const hVal = upstream.headers.get(hName);
    if (hVal) outHeaders.set(hName, hVal);
  }
  return new Response(upstream.body, { status: upstream.status, headers: outHeaders });
}

async function handleYoutubeProxy(reqUrl) {
  const targetRaw = reqUrl.searchParams.get('url') || '';
  const target = isAllowedPublicTarget(targetRaw);
  if (!target) {
    return new Response('URL YouTube tidak valid.', { status: 400, headers: corsHeaders() });
  }
  const upstream = await fetch(target.toString(), {
    headers: {
      'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36',
      'Accept-Language': 'id-ID,id;q=0.9,en-US;q=0.8,en;q=0.7'
    }
  });
  const outHeaders = corsHeaders();
  const upType = upstream.headers.get('Content-Type');
  if (upType) outHeaders.set('Content-Type', upType);
  return new Response(upstream.body, { status: upstream.status, headers: outHeaders });
}

async function handleTranscribe(request, env) {
  const hasServerKey = Boolean(env && env.GEMINI_API_KEY);
  if (request.method === 'GET') {
    return new Response(JSON.stringify({ configured: hasServerKey }), {
      headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
    });
  }
  if (!hasServerKey) {
    return new Response(JSON.stringify({ needsClientKey: true, error: 'GEMINI_API_KEY belum disetel di Cloudflare Worker. Gunakan kunci Gemini di menu Pengaturan web.' }), {
      status: 400,
      headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
    });
  }
  const bodyText = await request.text();
  const models = ['gemini-3.8-flash', 'gemini-2.5-flash', 'gemini-2.0-flash'];
  let lastResp = null;
  for (const model of models) {
    const gemResp = await fetch('https://generativelanguage.googleapis.com/v1beta/models/' + model + ':generateContent?key=' + encodeURIComponent(env.GEMINI_API_KEY), {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', 'x-goog-api-key': env.GEMINI_API_KEY },
      body: bodyText
    });
    lastResp = gemResp;
    if (gemResp.ok) {
      return new Response(gemResp.body, { status: gemResp.status, headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' }) });
    }
  }
  return new Response(lastResp ? lastResp.body : JSON.stringify({ error: 'Gemini error' }), {
    status: lastResp ? lastResp.status : 500,
    headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
  });
}

export default {
  async fetch(request, env) {
    const reqUrl = new URL(request.url);
    const path = reqUrl.pathname;

    if (request.method === 'OPTIONS') {
      return new Response(null, { status: 204, headers: corsHeaders() });
    }
    if (path === '/manifest.webmanifest') {
      return new Response(MANIFEST_JSON, {
        headers: { 'Content-Type': 'application/manifest+json; charset=utf-8', 'Cache-Control': 'public, max-age=3600' }
      });
    }
    if (path === '/sw.js') {
      return new Response(SW_JS, {
        headers: { 'Content-Type': 'application/javascript; charset=utf-8', 'Cache-Control': 'public, max-age=0, must-revalidate' }
      });
    }
    if (path === '/proxy') {
      return handleProxy(request, reqUrl);
    }
    if (path === '/quran-proxy') {
      return handleQuranProxy(request, reqUrl);
    }
    if (path === '/youtube-proxy') {
      return handleYoutubeProxy(reqUrl);
    }
    if (path === '/api/transcribe') {
      return handleTranscribe(request, env);
    }
    return new Response(INDEX_HTML, {
      headers: {
        'Content-Type': 'text/html; charset=utf-8',
        'Cache-Control': 'public, max-age=0, must-revalidate',
        'X-Content-Type-Options': 'nosniff',
        'Referrer-Policy': 'strict-origin-when-cross-origin'
      }
    });
  }
};
        """.trimIndent()
    }

    fun exportToUri(context: Context, uri: Uri, target: HtmlExportTarget): Long {
        val html = generateHtmlContent(context, target)
        val bytes = html.toByteArray(StandardCharsets.UTF_8)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Tidak dapat membuka lokasi tujuan penyimpanan.")
        return bytes.size.toLong()
    }

    private fun readAssetText(context: Context, assetPath: String): String {
        return context.assets.open(assetPath).bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
    }

    private fun readDrawableDataUri(context: Context, @androidx.annotation.DrawableRes resId: Int): String {
        val bytes = context.resources.openRawResource(resId).use { it.readBytes() }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun buildWebManifestJson(): String = """
        {
          "name": "Kangbas Studio · Pusat Alat AI Kreator",
          "short_name": "Kangbas Studio",
          "description": "Pusat alat AI kreator digital, SEO YouTube, Text to Video, Musik AI, Konten Ngaji, dan utilitas kreator di kangbas.my.id.",
          "start_url": "/",
          "scope": "/",
          "display": "standalone",
          "orientation": "any",
          "background_color": "#050706",
          "theme_color": "#16A34A",
          "lang": "id",
          "icons": [
            {
              "src": "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 192 192'%3E%3Crect width='192' height='192' rx='42' fill='%23050706'/%3E%3Crect x='10' y='10' width='172' height='172' rx='34' fill='none' stroke='%2316A34A' stroke-width='8'/%3E%3Ccircle cx='144' cy='48' r='14' fill='%23E11D2E'/%3E%3Ctext x='96' y='124' font-family='sans-serif' font-size='92' font-weight='800' text-anchor='middle' fill='%23FFFFFF'%3EK%3C/text%3E%3C/svg%3E",
              "sizes": "192x192",
              "type": "image/svg+xml",
              "purpose": "any maskable"
            }
          ]
        }
    """.trimIndent()

    private fun buildServiceWorkerJs(): String = """
        const CACHE_NAME = 'kangbas-studio-v3';
        const CORE_ASSETS = ['/', '/index.html', '/manifest.webmanifest'];
        self.addEventListener('install', function (event) {
          event.waitUntil(
            caches.open(CACHE_NAME).then(function (cache) {
              return cache.addAll(CORE_ASSETS).catch(function () {});
            })
          );
          self.skipWaiting();
        });
        self.addEventListener('activate', function (event) {
          event.waitUntil(
            caches.keys().then(function (keys) {
              return Promise.all(keys.filter(function (k) { return k !== CACHE_NAME; }).map(function (k) { return caches.delete(k); }));
            }).then(function () { return self.clients.claim(); })
          );
        });
        self.addEventListener('fetch', function (event) {
          if (event.request.method !== 'GET') return;
          var url = event.request.url || '';
          if (url.indexOf(self.location.origin) !== 0) return;
          if (url.indexOf('/proxy') !== -1 || url.indexOf('/quran-proxy') !== -1 || url.indexOf('/youtube-proxy') !== -1 || url.indexOf('/api/') !== -1) return;
          event.respondWith(
            fetch(event.request).then(function (resp) {
              if (resp && resp.ok) {
                var clone = resp.clone();
                caches.open(CACHE_NAME).then(function (cache) {
                  cache.put(event.request, clone).catch(function () {});
                });
              }
              return resp;
            }).catch(function () {
              return caches.match(event.request).then(function (cached) {
                return cached || caches.match('/index.html');
              });
            })
          );
        });
    """.trimIndent()

    private fun buildAllInOnePortalHtml(context: Context): String {
        val moduleEntriesJson = StringBuilder("[\n")
        modules.forEachIndexed { index, mod ->
            val rawHtml = readAssetText(context, mod.assetPath)
            val b64 = Base64.encodeToString(rawHtml.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
            moduleEntriesJson.append("  {")
                .append("id:").append(jsonString(mod.id)).append(',')
                .append("title:").append(jsonString(mod.title)).append(',')
                .append("icon:").append(jsonString(mod.icon)).append(',')
                .append("b64:").append(jsonString(b64))
                .append("}")
            if (index < modules.lastIndex) moduleEntriesJson.append(',')
            moduleEntriesJson.append('\n')
        }
        moduleEntriesJson.append("]")

        val qrisDataUri = readDrawableDataUri(context, com.example.R.drawable.qris_kangbas)
        val themeKangbasUri = readDrawableDataUri(context, com.example.R.drawable.img_theme_kangbas)
        val themeEmeraldUri = readDrawableDataUri(context, com.example.R.drawable.img_theme_emerald)
        val themeCrimsonUri = readDrawableDataUri(context, com.example.R.drawable.img_theme_crimson)
        val themeOceanUri = readDrawableDataUri(context, com.example.R.drawable.img_theme_ocean)
        val themeLightUri = readDrawableDataUri(context, com.example.R.drawable.img_theme_light)
        val dollar = "$"

        return """
<!DOCTYPE html>
<html lang="id" data-theme="kangbas_classic">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, viewport-fit=cover" />
<title>Lemari Kangbas · Pusat Alat &amp; Sumber Daya Kreator (kangbas.my.id)</title>
<meta name="description" content="Lemari Kangbas — Pusat Alat &amp; Sumber Daya Kreator Kangbas (kangbas.my.id): Konten Ngaji, Text to Video, Animasi Foto, Studio Musik Pro, Sniper YT, Kilatmail, Pengaturan Kunci, dan AI Kreator." />
<meta name="theme-color" content="#05070a" />
<meta name="apple-mobile-web-app-capable" content="yes" />
<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
<meta name="apple-mobile-web-app-title" content="Lemari Kangbas" />
<link rel="canonical" href="https://kangbas.my.id/" />
<link rel="preconnect" href="https://fonts.googleapis.com" />
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin />
<link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&display=swap" rel="stylesheet" />
<link rel="icon" type="image/svg+xml" href="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 64 64'%3E%3Crect width='64' height='64' rx='16' fill='%2305070a'/%3E%3Crect x='3' y='3' width='58' height='58' rx='13' fill='none' stroke='%2300e676' stroke-width='3'/%3E%3Ccircle cx='49' cy='15' r='5' fill='%2300e676'/%3E%3Ctext x='32' y='43' font-family='sans-serif' font-size='32' font-weight='800' text-anchor='middle' fill='%23ffffff'%3EK%3C/text%3E%3C/svg%3E" />
<style>
  :root, html[data-theme="kangbas_classic"] {
    --bg: #05070a;
    --bg-elevated: rgba(12, 17, 23, 0.86);
    --bg-card: rgba(17, 24, 33, 0.88);
    --bg-card-hover: rgba(23, 34, 45, 0.94);
    --bg-input: rgba(8, 11, 15, 0.92);
    --border: rgba(255, 255, 255, 0.11);
    --border-fanta: rgba(0, 230, 118, 0.52);
    --fanta: #00e676;
    --fanta-bright: #4eff9f;
    --fanta-deep: #00b85c;
    --fanta-soft: rgba(0, 230, 118, 0.14);
    --red: #ff5c72;
    --red-soft: rgba(255, 92, 114, 0.14);
    --text: #ffffff;
    --text-muted: #9ca3af;
    --shadow: 0 18px 42px rgba(0, 0, 0, 0.72);
    --theme-glow: rgba(0, 230, 118, 0.18);
    --theme-scrim: linear-gradient(180deg, rgba(5, 7, 10, 0.56) 0%, rgba(5, 7, 10, 0.78) 55%, rgba(5, 7, 10, 0.92) 100%);
  }
  html[data-theme="zamrud_neon"] {
    --bg: #030b08;
    --bg-elevated: rgba(8, 22, 16, 0.86);
    --bg-card: rgba(12, 30, 22, 0.88);
    --bg-card-hover: rgba(17, 44, 32, 0.94);
    --bg-input: rgba(5, 14, 10, 0.92);
    --border: rgba(0, 255, 136, 0.16);
    --border-fanta: rgba(0, 255, 136, 0.58);
    --fanta: #00ff88;
    --fanta-bright: #7affbe;
    --fanta-deep: #00c96b;
    --fanta-soft: rgba(0, 255, 136, 0.15);
    --text: #f3fff8;
    --text-muted: #9bd6b8;
    --theme-glow: rgba(0, 255, 136, 0.22);
    --theme-scrim: linear-gradient(180deg, rgba(3, 11, 8, 0.52) 0%, rgba(3, 11, 8, 0.76) 55%, rgba(3, 11, 8, 0.92) 100%);
  }
  html[data-theme="garuda_crimson"] {
    --bg: #0b0507;
    --bg-elevated: rgba(24, 11, 15, 0.86);
    --bg-card: rgba(31, 15, 20, 0.88);
    --bg-card-hover: rgba(44, 21, 28, 0.94);
    --bg-input: rgba(14, 6, 9, 0.92);
    --border: rgba(255, 92, 114, 0.18);
    --border-fanta: rgba(0, 230, 118, 0.48);
    --fanta: #ff4d6d;
    --fanta-bright: #ff859d;
    --fanta-deep: #d92649;
    --fanta-soft: rgba(255, 77, 109, 0.16);
    --text: #fff7f8;
    --text-muted: #d1a9b2;
    --theme-glow: rgba(255, 77, 109, 0.22);
    --theme-scrim: linear-gradient(180deg, rgba(11, 5, 7, 0.52) 0%, rgba(11, 5, 7, 0.76) 55%, rgba(11, 5, 7, 0.92) 100%);
  }
  html[data-theme="samudra_cyber"] {
    --bg: #040914;
    --bg-elevated: rgba(10, 20, 38, 0.86);
    --bg-card: rgba(14, 28, 52, 0.88);
    --bg-card-hover: rgba(20, 40, 72, 0.94);
    --bg-input: rgba(6, 12, 24, 0.92);
    --border: rgba(56, 189, 248, 0.18);
    --border-fanta: rgba(56, 189, 248, 0.56);
    --fanta: #38bdf8;
    --fanta-bright: #7dd3fc;
    --fanta-deep: #0284c7;
    --fanta-soft: rgba(56, 189, 248, 0.15);
    --text: #f0f9ff;
    --text-muted: #93c5fd;
    --theme-glow: rgba(56, 189, 248, 0.2);
    --theme-scrim: linear-gradient(180deg, rgba(4, 9, 20, 0.52) 0%, rgba(4, 9, 20, 0.76) 55%, rgba(4, 9, 20, 0.92) 100%);
  }
  html[data-theme="merah_putih_light"] {
    --bg: #f1f6f3;
    --bg-elevated: rgba(255, 255, 255, 0.90);
    --bg-card: rgba(255, 255, 255, 0.92);
    --bg-card-hover: rgba(235, 248, 240, 0.96);
    --bg-input: rgba(248, 251, 249, 0.96);
    --border: rgba(5, 7, 10, 0.12);
    --border-fanta: rgba(0, 168, 84, 0.52);
    --fanta: #00a854;
    --fanta-bright: #008a44;
    --fanta-deep: #007539;
    --fanta-soft: rgba(0, 168, 84, 0.12);
    --red: #cf222e;
    --red-soft: rgba(207, 34, 46, 0.1);
    --text: #0b0f14;
    --text-muted: #4b5563;
    --shadow: 0 12px 28px rgba(0, 0, 0, 0.10);
    --theme-glow: rgba(0, 168, 84, 0.14);
    --theme-scrim: linear-gradient(180deg, rgba(244, 248, 245, 0.62) 0%, rgba(244, 248, 245, 0.80) 55%, rgba(241, 246, 243, 0.92) 100%);
  }
  * { box-sizing: border-box; }
  html, body {
    margin: 0;
    padding: 0;
    width: 100%;
    height: 100%;
    background: var(--bg);
    color: var(--text);
    font-family: 'Plus Jakarta Sans', system-ui, -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    -webkit-font-smoothing: antialiased;
  }
  .theme-bg-layer {
    position: fixed;
    inset: 0;
    z-index: 0;
    pointer-events: none;
    background-size: cover;
    background-position: center;
    background-repeat: no-repeat;
    opacity: 0.44;
    transition: opacity 0.25s ease, background-image 0.25s ease;
  }
  .theme-bg-scrim {
    position: fixed;
    inset: 0;
    z-index: 0;
    pointer-events: none;
    background:
      radial-gradient(640px 320px at 50% -90px, var(--theme-glow), transparent 70%),
      var(--theme-scrim);
  }
  a { color: inherit; text-decoration: none; }
  button, input, textarea, select { font-family: inherit; }

  .app-shell {
    position: relative;
    z-index: 1;
    display: flex;
    flex-direction: column;
    width: 100%;
    height: 100dvh;
    overflow: hidden;
  }

  /* Topbar always visible: Brand/Back + Combined Kie.ai & Suno API Credit Box + Actions */
  .topbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 8px;
    padding: 8px 12px;
    background: var(--bg-elevated);
    border-bottom: 1px solid var(--border);
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
    flex-shrink: 0;
  }
  .topbar-left {
    display: flex;
    align-items: center;
    gap: 8px;
    min-width: 0;
  }
  .topbar-brand-chip {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    padding: 5px 10px;
    border-radius: 10px;
    background: var(--fanta-soft);
    border: 1px solid var(--border-fanta);
    color: var(--text);
    font-size: 12px;
    font-weight: 800;
    white-space: nowrap;
  }
  .topbar-title {
    font-size: 13px;
    font-weight: 800;
    color: var(--text);
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
  .topbar-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    flex-shrink: 0;
    flex-wrap: wrap;
    justify-content: flex-end;
  }
  .credit-box-btn {
    appearance: none;
    border: 1.4px solid rgba(255, 179, 0, 0.78);
    background: linear-gradient(135deg, rgba(255, 179, 0, 0.16) 0%, rgba(255, 143, 0, 0.10) 100%);
    color: #ffd54f;
    padding: 6px 10px;
    border-radius: 10px;
    font-size: 11.5px;
    font-weight: 800;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    gap: 5px;
    white-space: nowrap;
    box-shadow: 0 2px 10px rgba(255, 179, 0, 0.14);
    transition: transform 0.14s ease, border-color 0.14s ease, background 0.14s ease;
  }
  .credit-box-btn:hover {
    transform: translateY(-1px);
    border-color: #ffb300;
    background: rgba(255, 179, 0, 0.24);
  }
  html[data-theme="merah_putih_light"] .credit-box-btn {
    background: rgba(255, 179, 0, 0.18);
    color: #9a5b00;
    border-color: #e68a00;
  }
  .credit-box-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #ffb300;
    box-shadow: 0 0 8px #ffb300;
    flex-shrink: 0;
  }
  .amber-link {
    color: #ffb300;
    font-weight: 800;
    text-decoration: underline;
    text-underline-offset: 3px;
    cursor: pointer;
    transition: color 0.15s ease;
  }
  .amber-link:hover { color: #ff9800; }
  html[data-theme="merah_putih_light"] .amber-link { color: #c76a00; }
  .amber-link-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    align-items: center;
  }
  .amber-chip {
    display: inline-flex;
    align-items: center;
    gap: 5px;
    padding: 8px 12px;
    border-radius: 10px;
    background: rgba(255, 179, 0, 0.12);
    border: 1px solid rgba(255, 152, 0, 0.65);
    color: #ffb300;
    font-size: 12px;
    font-weight: 800;
    text-decoration: underline;
    text-underline-offset: 2px;
    cursor: pointer;
    transition: background 0.15s ease, transform 0.15s ease;
  }
  .amber-chip:hover {
    background: rgba(255, 152, 0, 0.22);
    color: #ffd54f;
    transform: translateY(-1px);
  }
  html[data-theme="merah_putih_light"] .amber-chip {
    color: #a85600;
    background: rgba(255, 179, 0, 0.18);
  }
  .pill-btn {
    appearance: none;
    border: 1px solid var(--border);
    background: var(--bg-card);
    color: var(--text);
    padding: 6px 10px;
    border-radius: 999px;
    font-size: 11.5px;
    font-weight: 700;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    gap: 4px;
    white-space: nowrap;
    transition: border-color 0.15s ease, background 0.15s ease;
  }
  .pill-btn:hover { border-color: var(--fanta); background: var(--bg-card-hover); }
  .pill-btn.fanta {
    background: linear-gradient(135deg, var(--fanta) 0%, var(--fanta-deep) 100%);
    border-color: var(--fanta-bright);
    color: #05070a;
    font-weight: 800;
  }
  @media (max-width: 440px) {
    .topbar { padding: 7px 9px; gap: 6px; }
    .topbar-title { display: none; }
    .credit-box-btn { padding: 5px 8px; font-size: 11px; }
    .pill-btn { padding: 5px 8px; font-size: 11px; }
  }

  .content-area {
    flex: 1;
    overflow-y: auto;
    padding: 16px 12px 92px;
  }
  .content-area.iframe-mode {
    padding: 0;
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }
  .container {
    width: 100%;
    max-width: 820px;
    margin: 0 auto;
    display: flex;
    flex-direction: column;
    gap: 14px;
  }

  /* Simple Centered Header Card */
  .hero-card {
    position: relative;
    border-radius: 20px;
    padding: 20px 16px 18px;
    background:
      radial-gradient(circle at 50% 0%, rgba(0, 230, 118, 0.14), transparent 62%),
      var(--bg-elevated);
    border: 1px solid var(--border);
    box-shadow: var(--shadow);
    text-align: center;
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 10px;
  }
  .hero-top-actions {
    position: absolute;
    top: 12px;
    right: 12px;
    display: flex;
    gap: 6px;
  }
  .hero-mini-btn {
    appearance: none;
    border: 1px solid var(--border);
    background: rgba(255, 255, 255, 0.04);
    color: var(--text);
    width: 32px;
    height: 32px;
    border-radius: 10px;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    font-size: 13px;
  }
  .hero-mini-btn:hover { border-color: var(--fanta); color: var(--fanta); }
  .hero-kicker {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 5px 14px;
    border-radius: 999px;
    background: rgba(255, 255, 255, 0.04);
    border: 1px solid var(--border-fanta);
    color: var(--fanta-bright);
    font-size: 11px;
    font-weight: 700;
  }
  .hero-kicker-dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: var(--fanta);
    box-shadow: 0 0 8px var(--fanta);
  }
  .hero-brand {
    margin: 2px 0 0;
    font-size: 27px;
    font-weight: 800;
    letter-spacing: -0.02em;
    color: #ffffff;
    text-shadow: 0 0 22px rgba(0, 230, 118, 0.35);
  }
  html[data-theme="merah_putih_light"] .hero-brand { color: #05070a; text-shadow: none; }
  html[data-theme="merah_putih_light"] .fav-star-btn {
    background: rgba(255, 255, 255, 0.85);
    border-color: rgba(5, 7, 10, 0.14);
  }
  html[data-theme="merah_putih_light"] .hero-mini-btn {
    background: rgba(5, 7, 10, 0.05);
  }
  .hero-brand span { color: var(--fanta); }
  .hero-sub {
    margin: 0;
    font-size: 12.5px;
    color: var(--text-muted);
    font-weight: 600;
  }
  .hero-typing-pill {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 6px 14px;
    border-radius: 10px;
    background: var(--bg-card);
    border: 1px solid var(--border);
    color: var(--text);
    font-size: 12px;
    font-weight: 600;
    max-width: 100%;
  }
  .hero-typing-cursor {
    display: inline-block;
    width: 2px;
    height: 13px;
    background: var(--fanta);
    margin-left: 4px;
    animation: blinkCur 0.9s infinite;
  }
  @keyframes blinkCur { 0%, 49% { opacity: 1; } 50%, 100% { opacity: 0; } }

  .hero-contact-bar {
    display: inline-flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: center;
    gap: 10px;
    padding: 7px 14px;
    border-radius: 999px;
    background: var(--bg-card);
    border: 1px solid var(--border);
    font-size: 11.5px;
    color: var(--text-muted);
    font-weight: 600;
  }
  .hero-avatar-k {
    width: 24px;
    height: 24px;
    border-radius: 50%;
    background: var(--fanta);
    color: #05070a;
    font-weight: 800;
    font-size: 12px;
    display: inline-flex;
    align-items: center;
    justify-content: center;
  }
  .hero-contact-sep { opacity: 0.35; }
  .hero-contact-link:hover { color: var(--fanta); }
  .hero-online-pill {
    display: inline-flex;
    align-items: center;
    gap: 7px;
    padding: 5px 14px;
    border-radius: 999px;
    background: var(--fanta-soft);
    border: 1px solid var(--border-fanta);
    font-size: 11.5px;
    font-weight: 700;
    color: var(--text);
  }
  .hero-online-pill b { color: var(--fanta); }
  .status-dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: var(--fanta);
    box-shadow: 0 0 8px var(--fanta);
    animation: pulseDot 2s infinite;
  }
  @keyframes pulseDot {
    0%, 100% { opacity: 1; transform: scale(1); }
    50% { opacity: 0.45; transform: scale(0.85); }
  }

  /* Search + Favorite Strip Card */
  .search-card {
    background: var(--bg-elevated);
    border: 1px solid var(--border);
    border-radius: 16px;
    padding: 12px 13px;
    display: flex;
    flex-direction: column;
    gap: 9px;
  }
  .search-card-label {
    font-size: 10.5px;
    font-weight: 800;
    letter-spacing: 0.08em;
    text-transform: uppercase;
    color: var(--fanta);
  }
  .search-row {
    display: flex;
    align-items: center;
    gap: 8px;
  }
  .search-input-wrap {
    position: relative;
    flex: 1;
    display: flex;
    align-items: center;
  }
  .search-icon {
    position: absolute;
    left: 12px;
    color: var(--fanta);
    display: inline-flex;
    pointer-events: none;
  }
  .search-icon svg { width: 16px; height: 16px; }
  .search-input {
    width: 100%;
    padding: 10px 34px 10px 36px;
    border-radius: 11px;
    border: 1px solid var(--border);
    background: var(--bg-input);
    color: var(--text);
    font-size: 13px;
    outline: none;
    transition: border-color 0.15s ease;
  }
  .search-input::placeholder { color: var(--text-muted); }
  .search-input:focus { border-color: var(--fanta); }
  .search-clear-btn {
    position: absolute;
    right: 8px;
    width: 24px;
    height: 24px;
    border-radius: 7px;
    border: 1px solid var(--border);
    background: var(--bg-card);
    color: var(--text-muted);
    cursor: pointer;
    font-size: 11px;
  }
  .fav-filter-btn {
    appearance: none;
    border: 1px solid var(--border-fanta);
    background: var(--fanta-soft);
    color: var(--fanta-bright);
    padding: 10px 13px;
    border-radius: 11px;
    font-size: 12px;
    font-weight: 800;
    cursor: pointer;
    white-space: nowrap;
    display: inline-flex;
    align-items: center;
    gap: 5px;
    transition: all 0.15s ease;
  }
  .fav-filter-btn.active {
    background: var(--fanta);
    color: #05070a;
    border-color: var(--fanta-bright);
  }
  .chip-row {
    display: flex;
    gap: 6px;
    overflow-x: auto;
    scrollbar-width: none;
  }
  .chip-row::-webkit-scrollbar { display: none; }
  .filter-chip {
    appearance: none;
    border: 1px solid var(--border);
    background: var(--bg-card);
    color: var(--text-muted);
    padding: 6px 11px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    cursor: pointer;
    white-space: nowrap;
    transition: all 0.15s ease;
  }
  .filter-chip.active {
    background: var(--fanta-soft);
    border-color: var(--fanta);
    color: var(--fanta-bright);
  }

  /* 3-Column Compact Modern App Grid */
  .tools-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 10px;
  }
  .tool-card {
    position: relative;
    overflow: hidden;
    isolation: isolate;
    perspective: 700px;
    background: var(--bg-card);
    border: 1px solid var(--border);
    border-radius: 16px;
    padding: 20px 8px 14px;
    min-height: 116px;
    color: var(--text);
    cursor: pointer;
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    text-align: center;
    gap: 10px;
    backdrop-filter: blur(10px);
    -webkit-backdrop-filter: blur(10px);
    transition: transform 0.2s ease, border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;
    outline: none;
    user-select: none;
  }
  .tool-card-blur-bg {
    position: absolute;
    inset: -14px;
    z-index: 0;
    pointer-events: none;
    display: flex;
    align-items: center;
    justify-content: center;
    opacity: 0.62;
    filter: blur(15px) saturate(1.55) brightness(1.12);
    transform: scale(1.18) rotate(-5deg);
    transition: transform 0.28s ease, opacity 0.28s ease, filter 0.28s ease;
  }
  .tool-card-blur-bg svg {
    width: 104px;
    height: 104px;
  }
  .tool-card-scrim {
    position: absolute;
    inset: 0;
    z-index: 1;
    pointer-events: none;
    background: linear-gradient(180deg, rgba(5, 7, 10, 0.16) 0%, rgba(5, 7, 10, 0.64) 100%);
  }
  html[data-theme="merah_putih_light"] .tool-card-blur-bg {
    opacity: 0.44;
    filter: blur(15px) saturate(1.45);
  }
  html[data-theme="merah_putih_light"] .tool-card-scrim {
    background: linear-gradient(180deg, rgba(255, 255, 255, 0.34) 0%, rgba(255, 255, 255, 0.72) 100%);
  }
  .tool-card:hover, .tool-card:focus-visible {
    transform: translateY(-3px);
    border-color: var(--fanta);
    background: var(--bg-card-hover);
    box-shadow: 0 12px 26px rgba(0, 230, 118, 0.22);
  }
  .tool-card:hover .tool-card-blur-bg, .tool-card:focus-visible .tool-card-blur-bg {
    opacity: 0.84;
    transform: scale(1.28) rotate(2deg);
    filter: blur(12px) saturate(1.75) brightness(1.18);
  }
  .fav-star-btn {
    position: absolute;
    top: 7px;
    left: 7px;
    z-index: 3;
    appearance: none;
    width: 24px;
    height: 24px;
    border-radius: 7px;
    border: 1px solid rgba(255, 255, 255, 0.16);
    background: rgba(5, 7, 10, 0.58);
    color: var(--text-muted);
    display: inline-flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    padding: 0;
    transition: all 0.15s ease;
  }
  .fav-star-btn:hover { border-color: var(--fanta); color: var(--fanta); }
  .fav-star-btn.is-fav {
    border-color: var(--fanta);
    background: var(--fanta-soft);
    color: var(--fanta);
  }
  .fav-star-btn svg { width: 13px; height: 13px; }
  .tool-card-icon {
    position: relative;
    z-index: 2;
    width: 54px;
    height: 54px;
    border-radius: 16px;
    background: linear-gradient(145deg, rgba(255, 255, 255, 0.16) 0%, rgba(0, 230, 118, 0.16) 52%, rgba(5, 7, 10, 0.45) 100%);
    border: 1px solid rgba(255, 255, 255, 0.22);
    border-bottom: 2px solid rgba(0, 230, 118, 0.52);
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 10px 20px rgba(0, 0, 0, 0.42), 0 4px 14px rgba(0, 230, 118, 0.22), inset 0 1.5px 0 rgba(255, 255, 255, 0.42), inset 0 -4px 8px rgba(0, 0, 0, 0.36);
    transform: translateZ(0) rotateX(6deg);
    transition: transform 0.22s ease, box-shadow 0.22s ease;
  }
  .tool-card:hover .tool-card-icon, .tool-card:focus-visible .tool-card-icon {
    transform: translateY(-2px) scale(1.08) rotateX(0deg) rotateY(-6deg);
    box-shadow: 0 14px 26px rgba(0, 0, 0, 0.48), 0 6px 18px rgba(0, 230, 118, 0.32), inset 0 1.5px 0 rgba(255, 255, 255, 0.55);
  }
  .tool-card-icon svg {
    width: 38px;
    height: 38px;
    filter: drop-shadow(0 4px 6px rgba(0, 0, 0, 0.45));
  }
  .tool-card-title {
    position: relative;
    z-index: 2;
    font-size: 11px;
    font-weight: 800;
    line-height: 1.28;
    letter-spacing: 0.03em;
    color: var(--text);
    text-transform: uppercase;
    word-break: break-word;
    text-shadow: 0 1px 4px rgba(0, 0, 0, 0.5);
  }
  html[data-theme="merah_putih_light"] .tool-card-title {
    text-shadow: none;
  }

  /* Built-in Tool Panels */
  .panel {
    background: var(--bg-elevated);
    border: 1px solid var(--border);
    border-radius: 16px;
    padding: 16px;
    display: flex;
    flex-direction: column;
    gap: 12px;
  }
  .panel-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 10px;
    flex-wrap: wrap;
  }
  .panel-title { font-size: 16px; font-weight: 800; margin: 0; color: var(--text); }
  .panel-sub { font-size: 12px; color: var(--text-muted); margin: 3px 0 0; }
  .field-label { font-size: 12px; font-weight: 700; margin-bottom: 5px; display: block; color: var(--text); }
  .field-input, .field-textarea, .field-select {
    width: 100%;
    border-radius: 10px;
    border: 1px solid var(--border);
    background: var(--bg-input);
    color: var(--text);
    padding: 10px 12px;
    font-size: 13px;
    outline: none;
  }
  .field-input:focus, .field-textarea:focus, .field-select:focus { border-color: var(--fanta); }
  .field-textarea { min-height: 92px; resize: vertical; }
  .form-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
    gap: 10px;
  }
  .btn-row { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
  .btn {
    appearance: none;
    border: 1px solid var(--border);
    background: var(--bg-card);
    color: var(--text);
    padding: 10px 14px;
    border-radius: 10px;
    font-size: 12.5px;
    font-weight: 700;
    cursor: pointer;
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 6px;
  }
  .btn:hover { border-color: var(--fanta); }
  .btn.primary, .btn.fanta {
    background: linear-gradient(135deg, var(--fanta) 0%, var(--fanta-deep) 100%);
    border-color: var(--fanta-bright);
    color: #05070a;
    font-weight: 800;
  }
  .btn.danger {
    background: var(--red-soft);
    border-color: var(--red);
    color: #ff8e9e;
  }
  .btn:disabled { opacity: 0.55; cursor: not-allowed; }
  .output-box {
    background: var(--bg-input);
    border: 1px solid var(--border);
    border-radius: 12px;
    padding: 13px;
    white-space: pre-wrap;
    font-size: 13px;
    line-height: 1.55;
    max-height: 440px;
    overflow-y: auto;
  }
  .chat-log {
    display: flex;
    flex-direction: column;
    gap: 10px;
    max-height: 400px;
    overflow-y: auto;
    padding: 12px;
    background: var(--bg-input);
    border: 1px solid var(--border);
    border-radius: 12px;
  }
  .msg {
    max-width: 86%;
    padding: 10px 13px;
    border-radius: 12px;
    font-size: 13px;
    line-height: 1.5;
    white-space: pre-wrap;
  }
  .msg.user { align-self: flex-end; background: var(--fanta); color: #05070a; font-weight: 600; }
  .msg.bot { align-self: flex-start; background: var(--bg-card); border: 1px solid var(--border); color: var(--text); }
  .tele-stage {
    background: #05070a;
    color: #ffffff;
    border: 1px solid var(--fanta);
    border-radius: 14px;
    height: 270px;
    overflow-y: auto;
    padding: 18px;
    line-height: 1.65;
  }
  .tele-stage.mirrored { transform: scaleX(-1); }

  #studioFrame {
    width: 100%;
    height: 100%;
    border: 0;
    flex: 1;
    display: block;
    background: #05070a;
  }

  /* Floating Support Button */
  .floating-qris-btn {
    position: fixed;
    right: 16px;
    bottom: 18px;
    z-index: 45;
    appearance: none;
    border: 1.5px solid var(--fanta);
    background: #0c1117;
    color: #ffffff;
    padding: 10px 15px;
    border-radius: 999px;
    font-size: 12.5px;
    font-weight: 800;
    display: inline-flex;
    align-items: center;
    gap: 7px;
    cursor: pointer;
    box-shadow: 0 10px 26px rgba(0, 0, 0, 0.65), 0 0 18px rgba(0, 230, 118, 0.24);
  }
  .floating-qris-btn span.fanta-dot { color: var(--fanta); }

  /* Startup Unified Modal: Selamat Berkarya! + QRIS di bawahnya */
  .modal-backdrop {
    position: fixed;
    inset: 0;
    z-index: 100;
    background: rgba(3, 5, 8, 0.86);
    backdrop-filter: blur(10px);
    display: none;
    align-items: center;
    justify-content: center;
    padding: 14px;
    overflow-y: auto;
  }
  .modal-backdrop.open { display: flex; }

  .welcome-modal-card {
    background:
      radial-gradient(circle at 50% 0%, rgba(0, 230, 118, 0.16), transparent 60%),
      #0c1117;
    border: 1.5px solid var(--border-fanta);
    border-radius: 22px;
    padding: 20px 18px 18px;
    margin: auto;
    max-width: 400px;
    width: 100%;
    text-align: center;
    color: #ffffff;
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.78), 0 0 36px rgba(0, 230, 118, 0.15);
    animation: popIn 0.24s ease;
  }
  @keyframes popIn {
    from { opacity: 0; transform: scale(0.94) translateY(8px); }
    to { opacity: 1; transform: scale(1) translateY(0); }
  }
  .welcome-bismillah {
    font-size: 10px;
    font-weight: 800;
    letter-spacing: 0.14em;
    text-transform: uppercase;
    color: var(--fanta);
    margin-bottom: 6px;
  }
  .welcome-title {
    font-size: 25px;
    font-weight: 800;
    margin: 0;
    color: #ffffff;
    letter-spacing: -0.02em;
  }
  .welcome-sub {
    font-size: 12px;
    color: #9ca3af;
    margin: 3px 0 10px;
    font-weight: 600;
  }
  .welcome-quote-text {
    font-size: 13px;
    font-style: italic;
    font-weight: 600;
    line-height: 1.5;
    color: var(--fanta-bright);
    margin: 0 0 8px;
  }
  .welcome-doa {
    font-size: 12px;
    line-height: 1.48;
    color: #f3f4f6;
    margin: 0 0 6px;
  }
  .welcome-sign {
    font-size: 11px;
    font-style: italic;
    color: #9ca3af;
    margin-bottom: 0;
  }
  .welcome-qris-divider {
    margin-top: 13px;
    padding-top: 12px;
    border-top: 1px solid rgba(0, 230, 118, 0.24);
  }
  .welcome-start-btn {
    width: 100%;
    appearance: none;
    border: 0;
    background: linear-gradient(135deg, #00e676 0%, #00b85c 100%);
    color: #05070a;
    padding: 12px 16px;
    border-radius: 999px;
    font-size: 12.5px;
    font-weight: 800;
    letter-spacing: 0.03em;
    cursor: pointer;
    box-shadow: 0 8px 26px rgba(0, 230, 118, 0.35);
    transition: transform 0.15s ease;
  }
  .welcome-start-btn:hover { transform: translateY(-1px); }

  /* QRIS Modal Card */
  .qris-modal-card {
    background: #0c1117;
    border: 1.5px solid var(--border-fanta);
    border-radius: 20px;
    padding: 18px;
    margin: auto;
    max-width: 360px;
    width: 100%;
    text-align: center;
    color: #ffffff;
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.8), 0 0 32px rgba(0, 230, 118, 0.14);
    animation: popIn 0.22s ease;
  }
  .qris-head-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;
  }
  .qris-head-tag {
    display: inline-flex;
    align-items: center;
    gap: 6px;
    font-size: 12.5px;
    font-weight: 800;
    color: var(--fanta-bright);
  }
  .qris-close-x {
    appearance: none;
    width: 28px;
    height: 28px;
    border-radius: 50%;
    border: 1px solid rgba(255, 255, 255, 0.15);
    background: rgba(255, 255, 255, 0.06);
    color: #ffffff;
    cursor: pointer;
    font-size: 13px;
  }
  .qris-modal-title {
    font-size: 20px;
    font-weight: 800;
    font-style: italic;
    color: var(--fanta);
    margin: 0 0 12px;
  }
  .qris-white-box {
    background: #ffffff;
    color: #05070a;
    border-radius: 15px;
    padding: 12px;
    margin: 0 auto 12px;
    max-width: 244px;
  }
  .qris-merchant {
    font-size: 13px;
    font-weight: 800;
    color: #05070a;
    margin-bottom: 2px;
  }
  .qris-merchant-sub {
    font-size: 10.5px;
    color: #4b5563;
    margin-bottom: 8px;
  }
  .qris-white-box img {
    display: block;
    width: 100%;
    max-width: 214px;
    height: auto;
    margin: 0 auto;
    border-radius: 8px;
  }
  .nominal-grid {
    display: flex;
    flex-wrap: wrap;
    justify-content: center;
    gap: 6px;
    margin: 10px 0 8px;
  }
  .nominal-chip {
    appearance: none;
    border: 1px solid rgba(255, 255, 255, 0.14);
    background: #141c24;
    color: #ffffff;
    padding: 5px 10px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 700;
    cursor: pointer;
  }
  .nominal-chip.active {
    background: var(--fanta-soft);
    border-color: var(--fanta);
    color: var(--fanta-bright);
  }
  .qris-thanks-strip {
    background: rgba(0, 230, 118, 0.12);
    border: 1px solid var(--border-fanta);
    border-radius: 10px;
    padding: 7px 10px;
    font-size: 11.5px;
    font-weight: 700;
    color: var(--fanta-bright);
    margin-bottom: 12px;
  }

  /* Illustrated Theme Picker Modal */
  .theme-modal-card {
    background: #0c1117;
    border: 1.5px solid var(--border-fanta);
    border-radius: 22px;
    padding: 18px;
    max-width: 460px;
    width: 100%;
    color: #ffffff;
    box-shadow: 0 24px 64px rgba(0, 0, 0, 0.82), 0 0 32px rgba(0, 230, 118, 0.14);
    animation: popIn 0.22s ease;
  }
  .theme-modal-title {
    font-size: 19px;
    font-weight: 800;
    margin: 0 0 4px;
    color: #ffffff;
  }
  .theme-modal-sub {
    font-size: 12px;
    color: #9ca3af;
    margin: 0 0 14px;
  }
  .theme-grid {
    display: grid;
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 10px;
  }
  .theme-pick-card {
    position: relative;
    appearance: none;
    border: 1.5px solid rgba(255, 255, 255, 0.14);
    border-radius: 15px;
    overflow: hidden;
    height: 116px;
    padding: 0;
    background-color: #111821;
    background-size: cover;
    background-position: center;
    cursor: pointer;
    text-align: left;
    display: flex;
    flex-direction: column;
    justify-content: flex-end;
    transition: transform 0.15s ease, border-color 0.15s ease, box-shadow 0.15s ease;
  }
  .theme-pick-card:hover {
    transform: translateY(-2px);
    border-color: var(--fanta);
  }
  .theme-pick-card:last-child:nth-child(odd) {
    grid-column: span 2;
    height: 102px;
  }
  .theme-pick-card.active {
    border-color: var(--fanta);
    box-shadow: 0 0 0 2px rgba(0, 230, 118, 0.35), 0 10px 24px rgba(0, 0, 0, 0.5);
  }
  .theme-pick-overlay {
    padding: 18px 10px 9px;
    background: linear-gradient(180deg, rgba(5, 7, 10, 0) 0%, rgba(5, 7, 10, 0.86) 55%, rgba(5, 7, 10, 0.96) 100%);
    width: 100%;
  }
  .theme-pick-name {
    font-size: 12.5px;
    font-weight: 800;
    color: #ffffff;
    line-height: 1.2;
  }
  .theme-pick-desc {
    font-size: 10px;
    color: #cbd5e1;
    margin-top: 2px;
  }
  .theme-pick-swatches {
    position: absolute;
    top: 8px;
    left: 8px;
    display: inline-flex;
    gap: 4px;
    padding: 3px 6px;
    border-radius: 999px;
    background: rgba(5, 7, 10, 0.72);
    border: 1px solid rgba(255, 255, 255, 0.14);
  }
  .theme-swatch-dot {
    width: 9px;
    height: 9px;
    border-radius: 50%;
  }
  .theme-pick-badge {
    position: absolute;
    top: 8px;
    right: 8px;
    background: var(--fanta);
    color: #05070a;
    font-size: 10px;
    font-weight: 800;
    padding: 2px 7px;
    border-radius: 999px;
  }

  .toast {
    position: fixed;
    bottom: 76px;
    left: 50%;
    transform: translateX(-50%);
    background: #0c1117;
    color: var(--fanta-bright);
    border: 1px solid var(--fanta);
    padding: 9px 16px;
    border-radius: 999px;
    font-size: 12px;
    font-weight: 700;
    z-index: 130;
    box-shadow: var(--shadow);
    display: none;
  }
  .portal-footer {
    text-align: center;
    padding: 8px 0 4px;
    font-size: 11.5px;
    color: var(--text-muted);
  }

  @media (min-width: 720px) {
    .content-area { padding: 24px 20px 88px; }
    .tools-grid { gap: 14px; }
    .tool-card { padding: 24px 12px 18px; min-height: 132px; }
    .tool-card-blur-bg svg { width: 120px; height: 120px; }
    .tool-card-icon { width: 62px; height: 62px; }
    .tool-card-icon svg { width: 44px; height: 44px; }
    .tool-card-title { font-size: 12px; }
  }
  @media (max-width: 340px) {
    .tools-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  }
</style>
</head>
<body>
<div class="theme-bg-layer" id="themeBgLayer"></div>
<div class="theme-bg-scrim"></div>
<div class="app-shell">
  <header class="topbar" id="appTopbar">
    <div class="topbar-left">
      <button class="pill-btn" id="topbarBackBtn" onclick="openView('home')" style="display:none">← Beranda</button>
      <span class="topbar-brand-chip" id="topbarBrandChip"><span class="status-dot"></span><span>Kangbas</span></span>
      <span class="topbar-title" id="topbarTitle">Lemari Kangbas</span>
    </div>
    <div class="topbar-actions">
      <button type="button" class="credit-box-btn" id="topbarCreditBox" onclick="openView('settings')" title="Total kredit dari semua API key aktif (ketuk untuk Pengaturan Kunci)">
        <span class="credit-box-dot"></span>
        <span>Total Kredit:</span>
        <span id="topbarCreditValue">0</span>
      </button>
      <button class="pill-btn" onclick="openThemeModal()" title="Menu Tema Bergambar">🎨 Tema</button>
      <button class="pill-btn" onclick="openQrisModal()">☕ QRIS</button>
      <button class="pill-btn fanta" onclick="openView('settings')" title="Pengaturan Kunci API">🔑 Kunci</button>
    </div>
  </header>

  <main class="content-area" id="contentArea"></main>
</div>

<button class="floating-qris-btn" id="floatingQrisBtn" onclick="openQrisModal()" aria-label="Dukungan Uang Kopi QRIS">
  <span class="fanta-dot">☕</span><span>Uang Kopi</span>
</button>

<!-- Startup Unified Popup: Selamat Berkarya! + QRIS Dukungan di bawahnya -->
<div class="modal-backdrop" id="welcomeModal" role="dialog" aria-modal="true" aria-labelledby="welcomeModalTitle" onclick="if(event.target===this) closeWelcomeWithThanks();">
  <div class="welcome-modal-card">
    <div class="qris-head-row" style="margin-bottom:4px">
      <span class="welcome-bismillah" style="margin:0">✦ ASSALAMUALAIKUM SOBAT KREATOR ✦</span>
      <button type="button" class="qris-close-x" onclick="closeWelcomeWithThanks()" aria-label="Tutup Popup">✕</button>
    </div>
    <h2 class="welcome-title" id="welcomeModalTitle">Selamat Berkarya!</h2>
    <div class="welcome-sub">Lemari Kangbas · Rak Alat Digital &amp; Studio AI</div>
    <p class="welcome-quote-text">&ldquo;Setiap karya yang dirawat dengan niat tulus dan ketekunan akan selalu menemukan penikmat dan keberkahannya sendiri.&rdquo;</p>
    <p class="welcome-doa">Bismillah, semoga ide Anda hari ini dimudahkan, proses produksinya lancar, dan hasilnya membawa manfaat serta rezeki yang lapang. Aamiin 🤲</p>
    <div class="welcome-sign">~ Keluarga Kangbas Studio · admin@kangbas.my.id</div>

    <!-- QRIS Dukungan tepat di bawah Selamat Berkarya -->
    <div class="welcome-qris-divider">
      <div class="qris-head-tag" style="justify-content:center;margin-bottom:8px">☕ Dukungan Uang Kopi Seikhlasnya</div>
      <div class="qris-white-box" style="max-width:206px;padding:10px;margin:0 auto 10px">
        <div class="qris-merchant">LEMARI KANGBAS</div>
        <div class="qris-merchant-sub">QRIS Nasional · admin@kangbas.my.id</div>
        <img id="welcomeQrisImg" style="max-width:176px" alt="QRIS Dukungan Uang Kopi Lemari Kangbas" onerror="if(this.dataset.fb!=='1'){this.dataset.fb='1';this.src='qris-shopeepay.jpg';}" />
      </div>
      <div class="nominal-grid" id="welcomeQrisNominalGrid">
        <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 10.000', this)">Rp 10.000</button>
        <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 25.000', this)">Rp 25.000</button>
        <button type="button" class="nominal-chip active" onclick="selectQrisNominal('Rp 50.000', this)">Rp 50.000</button>
        <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 100.000', this)">Rp 100.000</button>
        <button type="button" class="nominal-chip" onclick="selectQrisNominal('Seikhlasnya', this)">Seikhlasnya</button>
      </div>
      <div class="qris-thanks-strip" id="welcomeQrisNominalNote">☕ Rp 50.000 · Terima Kasih, Semoga Dilipatgandakan Rezekinya 🤲</div>
      <div class="btn-row" style="justify-content:center;margin-top:8px">
        <button type="button" class="btn" onclick="downloadQrisImage()">⬇ Simpan QRIS</button>
        <button type="button" class="welcome-start-btn" style="flex:1;width:auto" onclick="closeWelcomeWithThanks()">✨ BUKA LEMARI KANGBAS</button>
      </div>
    </div>
  </div>
</div>

<!-- Step 2 Popup: QRIS Dukungan -->
<div class="modal-backdrop" id="qrisModal" role="dialog" aria-modal="true" aria-labelledby="qrisModalTitle" onclick="if(event.target===this) closeQrisModal();">
  <div class="qris-modal-card">
    <div class="qris-head-row">
      <span class="qris-head-tag">☕ Dukungan</span>
      <button type="button" class="qris-close-x" onclick="closeQrisModal()" aria-label="Tutup QRIS">✕</button>
    </div>
    <h3 class="qris-modal-title" id="qrisModalTitle">Uang Kopi Seikhlasnya</h3>
    <div class="qris-white-box">
      <div class="qris-merchant">LEMARI KANGBAS</div>
      <div class="qris-merchant-sub">QRIS Nasional · admin@kangbas.my.id</div>
      <img id="qrisModalImg" alt="QRIS Dukungan Uang Kopi Lemari Kangbas" onerror="if(this.dataset.fb!=='1'){this.dataset.fb='1';this.src='qris-shopeepay.jpg';}" />
    </div>
    <div class="nominal-grid" id="qrisNominalGrid">
      <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 10.000', this)">Rp 10.000</button>
      <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 25.000', this)">Rp 25.000</button>
      <button type="button" class="nominal-chip active" onclick="selectQrisNominal('Rp 50.000', this)">Rp 50.000</button>
      <button type="button" class="nominal-chip" onclick="selectQrisNominal('Rp 100.000', this)">Rp 100.000</button>
      <button type="button" class="nominal-chip" onclick="selectQrisNominal('Seikhlasnya', this)">Seikhlasnya</button>
    </div>
    <div class="qris-thanks-strip" id="qrisNominalNote">☕ Rp 50.000 · Terima Kasih, Semoga Dilipatgandakan Rezekinya 🤲</div>
    <div class="btn-row" style="justify-content:center">
      <button type="button" class="btn" onclick="downloadQrisImage()">⬇ Simpan QRIS</button>
      <button type="button" class="btn fanta" onclick="closeQrisModalWithThanks()">✓ Masuk ke Menu</button>
    </div>
  </div>
</div>

<!-- Popup Menu Tema Bergambar -->
<div class="modal-backdrop" id="themeModal" role="dialog" aria-modal="true" aria-labelledby="themeModalTitle" onclick="if(event.target===this) closeThemeModal();">
  <div class="theme-modal-card">
    <div class="qris-head-row">
      <span class="qris-head-tag">🎨 Tema Bergambar</span>
      <button type="button" class="qris-close-x" onclick="closeThemeModal()" aria-label="Tutup Menu Tema">✕</button>
    </div>
    <h3 class="theme-modal-title" id="themeModalTitle">Pilih Tema Studio</h3>
    <p class="theme-modal-sub">Sesuaikan latar gambar &amp; palet warna dashboard Lemari Kangbas.</p>
    <div class="theme-grid" id="themePickerGrid"></div>
  </div>
</div>

<div class="toast" id="toastEl"></div>

<script>
(function () {
  var EMBEDDED_MODULES = $moduleEntriesJson;
  var QRIS_IMAGE_URI = ${jsonString(qrisDataUri)};
  var THEME_PRESETS = [
    { id: 'kangbas_classic', title: 'Kangbas Hitam', subtitle: 'Hitam · Hijau Fanta · Putih', swatches: ['#05070a', '#00e676', '#ffffff'], img: ${jsonString(themeKangbasUri)} },
    { id: 'zamrud_neon', title: 'Zamrud Neon', subtitle: 'Obsidian · Mint Terang', swatches: ['#030b08', '#00ff88', '#f3fff8'], img: ${jsonString(themeEmeraldUri)} },
    { id: 'garuda_crimson', title: 'Merah Garuda', subtitle: 'Gelap · Crimson · Putih', swatches: ['#0b0507', '#ff4d6d', '#fff7f8'], img: ${jsonString(themeCrimsonUri)} },
    { id: 'samudra_cyber', title: 'Biru Samudra', subtitle: 'Navy · Cyan · Elektrik', swatches: ['#040914', '#38bdf8', '#f0f9ff'], img: ${jsonString(themeOceanUri)} },
    { id: 'merah_putih_light', title: 'Putih Bersih', subtitle: 'Terang · Hijau · Putih', swatches: ['#f1f6f3', '#00a854', '#0b0f14'], img: ${jsonString(themeLightUri)} }
  ];
  var decodedCache = Object.create(null);
  var currentView = 'home';
  var searchQuery = '';
  var selectedCategory = 'all';
  var deferredInstallPrompt = null;
  var aiChatMode = 'gemini';
  var chatHistory = [
    { role: 'bot', text: 'Halo! Saya Asisten AI Lemari Kangbas (kangbas.my.id). Pilih mode Gemini AI atau ChatGPT (GPT-4o / GPT-4o Mini / GPT-5.2) di atas, lalu tanyakan ide konten, SEO YouTube, skrip, atau pertanyaan apa saja.' }
  ];

  window.addEventListener('beforeinstallprompt', function (e) {
    e.preventDefault();
    deferredInstallPrompt = e;
  });

  function getToolSvg(key, uid) {
    var u = String(uid || key || 'icon').replace(/[^a-zA-Z0-9_]/g, '_');
    var icons = {
      android: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="ag_' + u + '" x1="12" y1="8" x2="52" y2="58" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.45" stop-color="#00e676"/><stop offset="1" stop-color="#006e38"/></linearGradient>' +
        '<linearGradient id="aw_' + u + '" x1="18" y1="22" x2="46" y2="44" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#b7f5d2"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="18" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="19" y="27" width="26" height="23" rx="6" transform="translate(2,3)" fill="#004d26"/>' +
        '<rect x="10" y="27" width="6.5" height="17" rx="3.2" fill="url(#ag_' + u + ')" stroke="#b8ffd9" stroke-width="0.9"/>' +
        '<rect x="47.5" y="27" width="6.5" height="17" rx="3.2" fill="url(#ag_' + u + ')" stroke="#b8ffd9" stroke-width="0.9"/>' +
        '<rect x="22" y="45" width="6.5" height="10" rx="3.2" fill="#008c47"/>' +
        '<rect x="35.5" y="45" width="6.5" height="10" rx="3.2" fill="#008c47"/>' +
        '<rect x="18" y="26" width="28" height="23" rx="6.5" fill="url(#ag_' + u + ')" stroke="#ccffe3" stroke-width="1"/>' +
        '<path d="M18 25c0-7.8 6.3-13.5 14-13.5S46 17.2 46 25H18z" fill="url(#ag_' + u + ')" stroke="#ccffe3" stroke-width="1"/>' +
        '<line x1="21" y1="10" x2="25" y2="15" stroke="#80ffbd" stroke-width="2.6" stroke-linecap="round"/>' +
        '<line x1="43" y1="10" x2="39" y2="15" stroke="#80ffbd" stroke-width="2.6" stroke-linecap="round"/>' +
        '<circle cx="26.5" cy="19.5" r="2.2" fill="#ffffff"/>' +
        '<circle cx="37.5" cy="19.5" r="2.2" fill="#ffffff"/>' +
        '<rect x="22.5" y="31.5" width="19" height="10.5" rx="3" fill="url(#aw_' + u + ')"/>' +
        '<path d="M22 15.5c3-2.5 8-3.4 13-2.5" stroke="#ffffff" stroke-opacity="0.65" stroke-width="1.8" stroke-linecap="round"/>' +
        '</svg>',

      ngaji: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="ngL_' + u + '" x1="8" y1="12" x2="32" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cbd5e1"/></linearGradient>' +
        '<linearGradient id="ngR_' + u + '" x1="32" y1="12" x2="56" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#6effb3"/><stop offset="0.55" stop-color="#00e676"/><stop offset="1" stop-color="#007a3d"/></linearGradient>' +
        '<linearGradient id="ngG_' + u + '" x1="26" y1="36" x2="38" y2="58" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffe066"/><stop offset="1" stop-color="#d97706"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="22" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M7 18c0-3 2.4-5 5.4-5H27a5 5 0 0 1 5 5v31a4.5 4.5 0 0 0-4.5-4.5H12.4A5.4 5.4 0 0 1 7 39V18z" transform="translate(0,4)" fill="#04331b"/>' +
        '<path d="M57 18c0-3-2.4-5-5.4-5H37a5 5 0 0 0-5 5v31a4.5 4.5 0 0 1 4.5-4.5h15.1A5.4 5.4 0 0 0 57 39V18z" transform="translate(0,4)" fill="#04331b"/>' +
        '<path d="M8 16c0-2.8 2.2-5 5-5h14a5 5 0 0 1 5 5v30a4.5 4.5 0 0 0-4.5-4.5H13A5 5 0 0 1 8 36.5V16z" fill="url(#ngL_' + u + ')" stroke="#ffffff" stroke-width="1"/>' +
        '<path d="M56 16c0-2.8-2.2-5-5-5H37a5 5 0 0 0-5 5v30a4.5 4.5 0 0 1 4.5-4.5H51A5 5 0 0 0 56 36.5V16z" fill="url(#ngR_' + u + ')" stroke="#a7ffd0" stroke-width="1"/>' +
        '<path d="M13 20h12M13 26h12M13 32h9" stroke="#00a854" stroke-width="2.4" stroke-linecap="round"/>' +
        '<path d="M39 20h12M39 26h12M39 32h9" stroke="#ffffff" stroke-width="2.4" stroke-linecap="round"/>' +
        '<path d="M29 41h6v14l-3-2.4L29 55V41z" fill="url(#ngG_' + u + ')"/>' +
        '</svg>',

      video: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="vb_' + u + '" x1="8" y1="16" x2="44" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#f8fafc"/><stop offset="0.55" stop-color="#cbd5e1"/><stop offset="1" stop-color="#475569"/></linearGradient>' +
        '<linearGradient id="vl_' + u + '" x1="36" y1="18" x2="58" y2="46" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7affbe"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#007539"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="55" rx="22" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="9" y="19" width="33" height="29" rx="7" transform="translate(2,3)" fill="#1e293b"/>' +
        '<path d="M40 26l16-8.5v28L40 37V26z" transform="translate(2,3)" fill="#004d26"/>' +
        '<rect x="8" y="18" width="33" height="29" rx="7" fill="url(#vb_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<path d="M39 25l16-8.5v28L39 36V25z" fill="url(#vl_' + u + ')" stroke="#b8ffd9" stroke-width="1"/>' +
        '<circle cx="24" cy="32.5" r="8.5" fill="#0b131e" stroke="#00e676" stroke-width="1.8"/>' +
        '<polygon points="21.5,27.8 29.5,32.5 21.5,37.2" fill="#00e676"/>' +
        '<circle cx="15" cy="24" r="2.2" fill="#ef4444"/>' +
        '</svg>',

      animasi: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="anF_' + u + '" x1="8" y1="14" x2="48" y2="52" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#bae6fd"/></linearGradient>' +
        '<linearGradient id="anM_' + u + '" x1="12" y1="30" x2="44" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#6effb3"/><stop offset="1" stop-color="#008c47"/></linearGradient>' +
        '<linearGradient id="anS_' + u + '" x1="42" y1="8" x2="58" y2="26" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#fde047"/><stop offset="1" stop-color="#f59e0b"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="30" cy="56" rx="20" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="10" y="17" width="38" height="33" rx="8" transform="translate(3,3)" fill="#0f172a"/>' +
        '<rect x="8" y="15" width="38" height="33" rx="8" fill="url(#anF_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<circle cx="20" cy="25" r="4.2" fill="#facc15"/>' +
        '<path d="M11 43l9.5-10.5a2.4 2.4 0 0 1 3.6 0l5.4 5.8 4.4-4.6a2.4 2.4 0 0 1 3.5 0L43 40v3.5a3.5 3.5 0 0 1-3.5 3.5h-25A3.5 3.5 0 0 1 11 43z" fill="url(#anM_' + u + ')"/>' +
        '<path d="M50 7l2.4 6.2L58.5 16l-6.1 2.5L50 25l-2.4-6.5L41.5 16l6.1-2.8L50 7z" fill="url(#anS_' + u + ')" stroke="#fef9c3" stroke-width="0.9"/>' +
        '<path d="M53 29l1.4 3.4 3.4 1.4-3.4 1.4L53 38.5l-1.4-3.3-3.4-1.4 3.4-1.4L53 29z" fill="#00e676"/>' +
        '</svg>',

      'video-fast': '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="vf_' + u + '" x1="10" y1="12" x2="54" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7affbe"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#006e38"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="22" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="10" y="14" width="44" height="37" rx="8" transform="translate(2,3)" fill="#04331b"/>' +
        '<rect x="9" y="12" width="44" height="37" rx="8" fill="url(#vf_' + u + ')" stroke="#ccffe3" stroke-width="1.2"/>' +
        '<path d="M9 22h44v-4a6 6 0 0 0-6-6H15a6 6 0 0 0-6 6v4z" fill="#0f172a"/>' +
        '<path d="M16 12l5 10M27 12l5 10M38 12l5 10" stroke="#7affbe" stroke-width="3" stroke-linecap="round"/>' +
        '<circle cx="31" cy="35" r="9.5" fill="#05070a" fill-opacity="0.35"/>' +
        '<polygon points="27.5,29 38.5,35 27.5,41" fill="#ffffff"/>' +
        '</svg>',

      music: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="mu_' + u + '" x1="14" y1="10" x2="52" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#007539"/></linearGradient>' +
        '<radialGradient id="muC_' + u + '" cx="35%" cy="30%" r="70%"><stop offset="0" stop-color="#ffffff"/><stop offset="0.45" stop-color="#00e676"/><stop offset="1" stop-color="#006633"/></radialGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="20" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M25 43V16.5L51 11v26.5" transform="translate(2,3)" stroke="#04331b" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>' +
        '<path d="M24 42V15.5L50 10v26.5" stroke="url(#mu_' + u + ')" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>' +
        '<path d="M24 22.5 50 17" stroke="#ffffff" stroke-width="3.6" stroke-linecap="round"/>' +
        '<circle cx="18.5" cy="43.5" r="8.2" fill="url(#muC_' + u + ')" stroke="#ffffff" stroke-width="1.3"/>' +
        '<circle cx="44.5" cy="38.5" r="8.2" fill="url(#muC_' + u + ')" stroke="#ffffff" stroke-width="1.3"/>' +
        '</svg>',

      mic: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="mc_' + u + '" x1="22" y1="8" x2="42" y2="38" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#a7ffd0"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#006e38"/></linearGradient>' +
        '<linearGradient id="mcS_' + u + '" x1="16" y1="28" x2="48" y2="56" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#94a3b8"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="57" rx="16" ry="3.8" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="24" y="10" width="16" height="27" rx="8" transform="translate(2,2)" fill="#04331b"/>' +
        '<rect x="23" y="8" width="18" height="28" rx="9" fill="url(#mc_' + u + ')" stroke="#e2fff0" stroke-width="1.2"/>' +
        '<path d="M26 16h12M26 21h12M26 26h12" stroke="#052e16" stroke-opacity="0.55" stroke-width="2" stroke-linecap="round"/>' +
        '<path d="M17 29a15 15 0 0 0 30 0" stroke="url(#mcS_' + u + ')" stroke-width="3.6" stroke-linecap="round"/>' +
        '<line x1="32" y1="44" x2="32" y2="52" stroke="url(#mcS_' + u + ')" stroke-width="4" stroke-linecap="round"/>' +
        '<rect x="21" y="51" width="22" height="4.5" rx="2.2" fill="url(#mcS_' + u + ')"/>' +
        '</svg>',

      sniper: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="snR_' + u + '" x1="10" y1="10" x2="54" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="0.5" stop-color="#cbd5e1"/><stop offset="1" stop-color="#475569"/></linearGradient>' +
        '<radialGradient id="snC_' + u + '" cx="40%" cy="35%" r="65%"><stop offset="0" stop-color="#ff8fa3"/><stop offset="0.5" stop-color="#ff2e55"/><stop offset="1" stop-color="#990f2b"/></radialGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="20" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<circle cx="33" cy="34" r="21" fill="#0f172a"/>' +
        '<circle cx="32" cy="32" r="21" fill="url(#snR_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<circle cx="32" cy="32" r="14.5" fill="#091119" stroke="#00e676" stroke-width="2.4"/>' +
        '<circle cx="32" cy="32" r="6.5" fill="url(#snC_' + u + ')" stroke="#ffd6de" stroke-width="1"/>' +
        '<path d="M32 7v8M32 49v8M7 32h8M49 32h8" stroke="#00e676" stroke-width="3.5" stroke-linecap="round"/>' +
        '</svg>',

      seo: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="seB_' + u + '" x1="12" y1="20" x2="36" y2="48" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="1" stop-color="#008c47"/></linearGradient>' +
        '<linearGradient id="seL_' + u + '" x1="12" y1="10" x2="54" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#94a3b8"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="30" cy="56" rx="20" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="16" y="30" width="5" height="12" rx="2" fill="#38bdf8"/>' +
        '<rect x="24" y="24" width="5" height="18" rx="2" fill="url(#seB_' + u + ')"/>' +
        '<rect x="32" y="19" width="5" height="23" rx="2" fill="#facc15"/>' +
        '<circle cx="28" cy="28" r="17" fill="#00e676" fill-opacity="0.16" stroke="url(#seL_' + u + ')" stroke-width="4.5"/>' +
        '<path d="M40.5 40.5L54 54" stroke="#00e676" stroke-width="6.5" stroke-linecap="round"/>' +
        '<path d="M18 19a11 11 0 0 1 13-3" stroke="#ffffff" stroke-opacity="0.7" stroke-width="2.2" stroke-linecap="round"/>' +
        '</svg>',

      plan: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="plB_' + u + '" x1="10" y1="14" x2="54" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cbd5e1"/></linearGradient>' +
        '<linearGradient id="plT_' + u + '" x1="10" y1="12" x2="54" y2="26" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7affbe"/><stop offset="1" stop-color="#00a854"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="21" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="11" y="16" width="44" height="39" rx="9" fill="#1e293b"/>' +
        '<rect x="9" y="13" width="44" height="39" rx="9" fill="url(#plB_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<path d="M9 22a9 9 0 0 1 9-9h26a9 9 0 0 1 9 9v4H9v-4z" fill="url(#plT_' + u + ')"/>' +
        '<rect x="18" y="8" width="5" height="9" rx="2.5" fill="#0f172a"/>' +
        '<rect x="39" y="8" width="5" height="9" rx="2.5" fill="#0f172a"/>' +
        '<rect x="16" y="31" width="9" height="8" rx="2.2" fill="#00c96b"/>' +
        '<rect x="28" y="31" width="18" height="4" rx="2" fill="#64748b"/>' +
        '<rect x="16" y="42" width="30" height="4" rx="2" fill="#00e676"/>' +
        '</svg>',

      script: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="sc_' + u + '" x1="12" y1="8" x2="50" y2="56" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cbd5e1"/></linearGradient>' +
        '<linearGradient id="scP_' + u + '" x1="36" y1="22" x2="58" y2="48" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="1" stop-color="#008c47"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="31" cy="56" rx="19" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M16 11h21l11 11v30a5 5 0 0 1-5 5H16a5 5 0 0 1-5-5V16a5 5 0 0 1 5-5z" transform="translate(2,3)" fill="#1e293b"/>' +
        '<path d="M14 9h21l11 11v30a5 5 0 0 1-5 5H14a5 5 0 0 1-5-5V14a5 5 0 0 1 5-5z" fill="url(#sc_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<path d="M35 9v11h11" fill="#94a3b8"/>' +
        '<rect x="16" y="26" width="22" height="3.8" rx="1.9" fill="#00a854"/>' +
        '<rect x="16" y="34" width="22" height="3.8" rx="1.9" fill="#475569"/>' +
        '<rect x="16" y="42" width="14" height="3.8" rx="1.9" fill="#00c96b"/>' +
        '<path d="M51 22l5 5-15 15-6 1 1-6 15-15z" fill="url(#scP_' + u + ')" stroke="#ffffff" stroke-width="1"/>' +
        '</svg>',

      chat: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="ch1_' + u + '" x1="8" y1="10" x2="48" y2="46" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#007539"/></linearGradient>' +
        '<linearGradient id="ch2_' + u + '" x1="22" y1="24" x2="56" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cbd5e1"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="57" rx="20" ry="3.8" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M10 17a7 7 0 0 1 7-7h24a7 7 0 0 1 7 7v16a7 7 0 0 1-7 7H24l-9 7v-7h2a7 7 0 0 1-7-7V17z" transform="translate(2,3)" fill="#04331b"/>' +
        '<path d="M9 15a7 7 0 0 1 7-7h24a7 7 0 0 1 7 7v16a7 7 0 0 1-7 7H23l-9 7v-7h2a7 7 0 0 1-7-7V15z" fill="url(#ch1_' + u + ')" stroke="#ccffe3" stroke-width="1.1"/>' +
        '<rect x="24" y="29" width="31" height="21" rx="7" fill="url(#ch2_' + u + ')" stroke="#ffffff" stroke-width="1.1"/>' +
        '<circle cx="21" cy="23" r="2.7" fill="#ffffff"/>' +
        '<circle cx="30" cy="23" r="2.7" fill="#ffffff"/>' +
        '<circle cx="39" cy="23" r="2.7" fill="#ffffff"/>' +
        '<rect x="31" y="37" width="17" height="3.2" rx="1.6" fill="#00a854"/>' +
        '</svg>',

      image: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="imS_' + u + '" x1="10" y1="10" x2="54" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#38bdf8"/><stop offset="1" stop-color="#0f172a"/></linearGradient>' +
        '<linearGradient id="imM_' + u + '" x1="12" y1="30" x2="52" y2="52" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="1" stop-color="#007a3d"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="22" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="10" y="14" width="46" height="38" rx="9" fill="#0f172a"/>' +
        '<rect x="8" y="11" width="46" height="38" rx="9" fill="url(#imS_' + u + ')" stroke="#ffffff" stroke-width="2.2"/>' +
        '<circle cx="21" cy="22" r="4.8" fill="#fde047"/>' +
        '<path d="M10 43l11-12.5a2.6 2.6 0 0 1 4 0l6 6.8 5.2-5.4a2.6 2.6 0 0 1 3.8 0L52 44.5v1a4 4 0 0 1-4 4H14a4 4 0 0 1-4-4V43z" fill="url(#imM_' + u + ')"/>' +
        '</svg>',

      mail: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="mlB_' + u + '" x1="8" y1="16" x2="56" y2="50" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#cbd5e1"/></linearGradient>' +
        '<linearGradient id="mlF_' + u + '" x1="10" y1="16" x2="54" y2="38" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="1" stop-color="#00a854"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="22" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="9" y="18" width="46" height="33" rx="8" transform="translate(2,3)" fill="#1e293b"/>' +
        '<rect x="7" y="16" width="46" height="33" rx="8" fill="url(#mlB_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<path d="M9 18l21 15.5L51 18" fill="url(#mlF_' + u + ')" stroke="#007a3d" stroke-width="1.4" stroke-linejoin="round"/>' +
        '<circle cx="51" cy="17" r="7.5" fill="#00e676" stroke="#ffffff" stroke-width="2"/>' +
        '</svg>',

      calc: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="ca_' + u + '" x1="14" y1="8" x2="50" y2="56" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#f8fafc"/><stop offset="1" stop-color="#94a3b8"/></linearGradient>' +
        '<linearGradient id="caD_' + u + '" x1="20" y1="14" x2="44" y2="26" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#7affbe"/><stop offset="1" stop-color="#008c47"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="57" rx="17" ry="3.8" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="16" y="10" width="34" height="45" rx="8" fill="#1e293b"/>' +
        '<rect x="14" y="7" width="34" height="45" rx="8" fill="url(#ca_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<rect x="19" y="13" width="24" height="10" rx="3" fill="url(#caD_' + u + ')" stroke="#052e16" stroke-width="1"/>' +
        '<circle cx="22" cy="31" r="2.8" fill="#1e293b"/><circle cx="31" cy="31" r="2.8" fill="#1e293b"/><circle cx="40" cy="31" r="2.8" fill="#00a854"/>' +
        '<circle cx="22" cy="39" r="2.8" fill="#1e293b"/><circle cx="31" cy="39" r="2.8" fill="#1e293b"/><circle cx="40" cy="39" r="2.8" fill="#00a854"/>' +
        '<rect x="19" y="45" width="24" height="4" rx="2" fill="#00c96b"/>' +
        '</svg>',

      tele: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="tl_' + u + '" x1="8" y1="12" x2="54" y2="44" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#1e293b"/><stop offset="1" stop-color="#05070a"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="18" ry="3.8" fill="#000" fill-opacity="0.38"/>' +
        '<rect x="10" y="14" width="44" height="30" rx="7" transform="translate(2,3)" fill="#004d26"/>' +
        '<rect x="8" y="11" width="46" height="31" rx="7" fill="url(#tl_' + u + ')" stroke="#ffffff" stroke-width="2"/>' +
        '<rect x="15" y="18" width="32" height="4" rx="2" fill="#00e676"/>' +
        '<rect x="15" y="25.5" width="24" height="4" rx="2" fill="#7affbe"/>' +
        '<rect x="15" y="33" width="16" height="3.5" rx="1.7" fill="#ffffff" fill-opacity="0.7"/>' +
        '<rect x="28" y="42" width="6" height="9" rx="2" fill="#cbd5e1"/>' +
        '<rect x="20" y="50" width="22" height="4.5" rx="2.2" fill="#00e676"/>' +
        '</svg>',

      vault: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="vt_' + u + '" x1="14" y1="8" x2="50" y2="54" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#006e38"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="56" rx="18" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M16 11h32a5 5 0 0 1 5 5v36l-21-11-21 11V16a5 5 0 0 1 5-5z" transform="translate(2,3)" fill="#04331b"/>' +
        '<path d="M14 9h34a5 5 0 0 1 5 5v36L31 39 9 50V14a5 5 0 0 1 5-5z" fill="url(#vt_' + u + ')" stroke="#e2fff0" stroke-width="1.4" stroke-linejoin="round"/>' +
        '<path d="M31 19v13M24.5 25.5h13" stroke="#ffffff" stroke-width="4.2" stroke-linecap="round"/>' +
        '</svg>',

      academy: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="acT_' + u + '" x1="8" y1="12" x2="56" y2="36" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#007a3d"/></linearGradient>' +
        '<linearGradient id="acB_' + u + '" x1="18" y1="30" x2="46" y2="48" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#ffffff"/><stop offset="1" stop-color="#94a3b8"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="55" rx="20" ry="4" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M18 32v11c4.5 5 23.5 5 28 0V32l-14 7-14-7z" fill="url(#acB_' + u + ')" stroke="#ffffff" stroke-width="1.2"/>' +
        '<path d="M32 13L7 25l25 12 25-12-25-12z" transform="translate(0,2.5)" fill="#04331b"/>' +
        '<path d="M32 11L7 23l25 12 25-12-25-12z" fill="url(#acT_' + u + ')" stroke="#ffffff" stroke-width="1.3" stroke-linejoin="round"/>' +
        '<path d="M53 25v14" stroke="#facc15" stroke-width="3.2" stroke-linecap="round"/>' +
        '<circle cx="53" cy="40" r="3.4" fill="#facc15"/>' +
        '</svg>',

      shield: '<svg viewBox="0 0 64 64" fill="none">' +
        '<defs>' +
        '<linearGradient id="sh_' + u + '" x1="14" y1="8" x2="50" y2="56" gradientUnits="userSpaceOnUse"><stop offset="0" stop-color="#80ffbd"/><stop offset="0.5" stop-color="#00e676"/><stop offset="1" stop-color="#006e38"/></linearGradient>' +
        '</defs>' +
        '<ellipse cx="32" cy="57" rx="18" ry="3.8" fill="#000" fill-opacity="0.38"/>' +
        '<path d="M32 9l20 8v15c0 12.2-8.4 21.6-20 25-11.6-3.4-20-12.8-20-25V17l20-8z" transform="translate(2,3)" fill="#04331b"/>' +
        '<path d="M31 7l20 8v15c0 12.2-8.4 21.6-20 25-11.6-3.4-20-12.8-20-25V15l20-8z" fill="url(#sh_' + u + ')" stroke="#ffffff" stroke-width="1.6" stroke-linejoin="round"/>' +
        '<circle cx="31" cy="27" r="5.5" fill="#facc15" stroke="#ffffff" stroke-width="1.4"/>' +
        '<path d="M31 32.5V43M31 38h4.5" stroke="#ffffff" stroke-width="3.2" stroke-linecap="round"/>' +
        '</svg>',

      home: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>',
      coffee: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 8h1a4 4 0 1 1 0 8h-1"/><path d="M3 8h14v9a4 4 0 0 1-4 4H7a4 4 0 0 1-4-4Z"/><line x1="6" y1="2" x2="6" y2="4"/><line x1="10" y1="2" x2="10" y2="4"/><line x1="14" y1="2" x2="14" y2="4"/></svg>',
      star: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>',
      'star-filled': '<svg viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round"><polygon points="12 2 15.09 8.26 22 9.27 17 14.14 18.18 21.02 12 17.77 5.82 21.02 7 14.14 2 9.27 8.91 8.26 12 2"/></svg>'
    };
    return icons[key] || icons.video;
  }

  // Setup dynamic PWA manifest when hosted on HTTPS
  try {
    if (window.location && window.location.protocol && window.location.protocol.indexOf('http') === 0) {
      var manifestData = {
        name: 'Lemari Kangbas · Pusat Alat & Sumber Daya Kreator',
        short_name: 'Lemari Kangbas',
        start_url: './',
        display: 'standalone',
        background_color: '#05070a',
        theme_color: '#00e676',
        icons: [{
          src: "data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 192 192'%3E%3Crect width='192' height='192' rx='42' fill='%2305070a'/%3E%3Crect x='10' y='10' width='172' height='172' rx='34' fill='none' stroke='%2300e676' stroke-width='8'/%3E%3Ccircle cx='144' cy='48' r='14' fill='%2300e676'/%3E%3Ctext x='96' y='124' font-family='sans-serif' font-size='92' font-weight='800' text-anchor='middle' fill='%23ffffff'%3EK%3C/text%3E%3C/svg%3E",
          sizes: '192x192',
          type: 'image/svg+xml'
        }]
      };
      var mBlob = new Blob([JSON.stringify(manifestData)], { type: 'application/manifest+json' });
      var mLink = document.createElement('link');
      mLink.rel = 'manifest';
      mLink.href = URL.createObjectURL(mBlob);
      document.head.appendChild(mLink);
      if ('serviceWorker' in navigator && window.location.protocol === 'https:') {
        navigator.serviceWorker.register('/sw.js').catch(function () {});
      }
    }
  } catch (e) {}

  var CATEGORIES = [
    {
      id: 'video_ngaji',
      title: 'Video & Ngaji',
      items: [
        { id: 'android-app', title: 'APLIKASI ANDROID', iconKey: 'android', keywords: 'aplikasi android apk pwa mobile hp install' },
        { id: 'mod:ngaji', title: 'KONTEN NGAJI', iconKey: 'ngaji', keywords: 'quran ngaji murottal ayat arab rtl religi' },
        { id: 'mod:video', title: 'TEXT TO VIDEO', iconKey: 'video', keywords: 'video text to video image to video ai kie suno kangbas' },
        { id: 'mod:animasi', title: 'ANIMASI FOTO', iconKey: 'animasi', keywords: 'animasi foto 28 efek teks otomatis subtitle 14 font musik 0 kredit' },
        { id: 'video-gen', title: 'VIDEO CEPAT', iconKey: 'video-fast', keywords: 'seedance wan kling veo kie video' }
      ]
    },
    {
      id: 'music_audio',
      title: 'Musik',
      items: [
        { id: 'mod:music', title: 'STUDIO MUSIK PRO', iconKey: 'music', keywords: 'musik suno kie lagu audio cover' },
        { id: 'tool-music', title: 'KAMPUNG MUSIC', iconKey: 'mic', keywords: 'lirik lagu voiceover prompt suno' }
      ]
    },
    {
      id: 'youtube_seo',
      title: 'YouTube & AI',
      items: [
        { id: 'mod:sniper', title: 'SNIPER YT', iconKey: 'sniper', keywords: 'sniper youtube vph srt kompetitor riset' },
        { id: 'tool-seo', title: 'ASISTEN SEO YT', iconKey: 'seo', keywords: 'seo judul deskripsi tag thumbnail youtube' },
        { id: 'tool-plan', title: 'PLAN KONTEN', iconKey: 'plan', keywords: 'plan jadwal konten kalender 30 hari' },
        { id: 'tool-script', title: 'SCRIPT & HOOK', iconKey: 'script', keywords: 'script naskah hook shorts reels tiktok' },
        { id: 'ai-chat', title: 'AI CHAT', iconKey: 'chat', keywords: 'ai chat konsultan gpt gemini obrolan' },
        { id: 'tool-gambarku', title: 'GAMBARKU AI', iconKey: 'image', keywords: 'gambar thumbnail ilustrasi visual prompt gambarku' }
      ]
    },
    {
      id: 'util_email',
      title: 'Utilitas',
      items: [
        { id: 'mod:email', title: 'KILATMAIL', iconKey: 'mail', keywords: 'kilatmail email otp kangbas my id temp mail' },
        { id: 'calc-cuan', title: 'KALKULATOR CUAN', iconKey: 'calc', keywords: 'kalkulator adsense rpm jam tayang cuan' },
        { id: 'teleprompter', title: 'TELEPROMPTER YT', iconKey: 'tele', keywords: 'teleprompter baca naskah judul seo' },
        { id: 'vault', title: 'GUDANG KONTEN', iconKey: 'vault', keywords: 'gudang vault simpan catatan arsip' },
        { id: 'academy', title: 'AKADEMI KREATOR', iconKey: 'academy', keywords: 'akademi panduan edukasi belajar' },
        { id: 'settings', title: 'PENGATURAN KUNCI', iconKey: 'shield', keywords: 'pengaturan kunci aman aja setting api key kie suno gemini saldo tema brankas' }
      ]
    }
  ];

  var ACADEMY_GUIDES = [
    {
      title: 'Rahasia SEO YouTube & CTR Thumbnail Tinggi',
      cat: 'Optimasi Pencarian · 5 mnt',
      tool: 'tool-seo',
      points: [
        'Letakkan kata kunci utama di 40 karakter pertama judul video.',
        'Gunakan maksimal 3–4 kata besar dan kontras pada thumbnail agar terbaca di layar ponsel.',
        'Paragraf pertama deskripsi wajib mengulang kata kunci utama secara natural.'
      ]
    },
    {
      title: 'Strategi Konsisten 30 Hari ala Kampung Kreator',
      cat: 'Manajemen Konten · 6 mnt',
      tool: 'tool-plan',
      points: [
        'Bagi konten menjadi 4 pilar: Edukasi (40%), Cerita (25%), Tips Kilat (25%), dan Studi Kasus (10%).',
        'Batching produksi: riset 7 ide di hari Minggu, rekam 3 video sekaligus.',
        'Pecah 1 video panjang menjadi 3 video Shorts/Reels untuk distribusi cepat.'
      ]
    },
    {
      title: 'Formula Hook 3 Detik untuk Shorts, Reels & TikTok',
      cat: 'Pertumbuhan Cepat · 4 mnt',
      tool: 'tool-script',
      points: [
        'Mulai langsung dengan masalah nyata atau hasil akhir, hindari salam pembuka panjang.',
        'Gunakan pola: Masalah Nyata + Janji Solusi Cepat + Bukti Visual.',
        'Tambahkan teks layar pada detik 0–3 untuk mempertahankan retensi.'
      ]
    },
    {
      title: 'Audio, Voiceover & Keamanan Hak Cipta',
      cat: 'Audio & Musik · 5 mnt',
      tool: 'tool-music',
      points: [
        'Gunakan audio/musik AI orisinal agar aman dari klaim hak cipta monetisasi.',
        'Atur volume musik latar di -18dB hingga -24dB di bawah suara narasi utama.'
      ]
    }
  ];

  function escHtml(str) {
    return String(str || '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function showToast(msg) {
    var el = document.getElementById('toastEl');
    if (!el) return;
    el.textContent = msg;
    el.style.display = 'block';
    clearTimeout(window.__toastTimer);
    window.__toastTimer = setTimeout(function () { el.style.display = 'none'; }, 2800);
  }

  function copyText(text, label) {
    if (!text) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () {
        showToast((label || 'Teks') + ' disalin');
      }).catch(function () {
        fallbackCopy(text, label);
      });
    } else {
      fallbackCopy(text, label);
    }
  }

  function fallbackCopy(text, label) {
    var ta = document.createElement('textarea');
    ta.value = text;
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand('copy'); } catch (e) {}
    document.body.removeChild(ta);
    showToast((label || 'Teks') + ' disalin');
  }

  function normalizeThemeId(raw) {
    if (!raw || raw === 'dark') return 'kangbas_classic';
    if (raw === 'light') return 'merah_putih_light';
    for (var i = 0; i < THEME_PRESETS.length; i++) {
      if (THEME_PRESETS[i].id === raw) return raw;
    }
    return 'kangbas_classic';
  }

  function findThemePreset(id) {
    var norm = normalizeThemeId(id);
    for (var i = 0; i < THEME_PRESETS.length; i++) {
      if (THEME_PRESETS[i].id === norm) return THEME_PRESETS[i];
    }
    return THEME_PRESETS[0];
  }

  function getSavedTheme() {
    try { return normalizeThemeId(localStorage.getItem('kangbas_web_theme_v1')); } catch (e) { return 'kangbas_classic'; }
  }

  function applyTheme(t) {
    var preset = findThemePreset(t);
    document.documentElement.setAttribute('data-theme', preset.id);
    var bgLayer = document.getElementById('themeBgLayer');
    if (bgLayer && preset.img) {
      bgLayer.style.backgroundImage = 'url("' + preset.img + '")';
    }
    try { localStorage.setItem('kangbas_web_theme_v1', preset.id); } catch (e) {}
    renderThemeGrid();
  }

  function renderThemeGrid() {
    var grid = document.getElementById('themePickerGrid');
    if (!grid) return;
    var activeId = getSavedTheme();
    var html = '';
    for (var i = 0; i < THEME_PRESETS.length; i++) {
      var p = THEME_PRESETS[i];
      var isAct = p.id === activeId;
      var swHtml = '';
      for (var s = 0; s < p.swatches.length; s++) {
        swHtml += '<span class="theme-swatch-dot" style="background:' + p.swatches[s] + '"></span>';
      }
      html += '<button type="button" class="theme-pick-card ' + (isAct ? 'active' : '') + '" ' +
        'style="background-image:url(\'' + p.img + '\')" onclick="selectStudioTheme(\'' + p.id + '\')">' +
        '<span class="theme-pick-swatches">' + swHtml + '</span>' +
        (isAct ? '<span class="theme-pick-badge">✓ Aktif</span>' : '') +
        '<div class="theme-pick-overlay">' +
        '<div class="theme-pick-name">' + escHtml(p.title) + '</div>' +
        '<div class="theme-pick-desc">' + escHtml(p.subtitle) + '</div>' +
        '</div></button>';
    }
    grid.innerHTML = html;
  }

  window.openThemeModal = function () {
    var wm = document.getElementById('welcomeModal');
    if (wm) wm.classList.remove('open');
    var qm = document.getElementById('qrisModal');
    if (qm) qm.classList.remove('open');
    renderThemeGrid();
    var tm = document.getElementById('themeModal');
    if (tm) tm.classList.add('open');
    updateFloatingBtnVisibility();
  };

  window.closeThemeModal = function () {
    var tm = document.getElementById('themeModal');
    if (tm) tm.classList.remove('open');
    updateFloatingBtnVisibility();
  };

  window.selectStudioTheme = function (themeId) {
    applyTheme(themeId);
    var p = findThemePreset(themeId);
    showToast('Tema aktif: ' + p.title + ' 🎨');
    closeThemeModal();
  };

  /* Deteksi Real Pengunjung & Sesi Aktif Masuk Web */
  var presenceTabId = 'tab_' + Math.random().toString(36).slice(2, 10) + '_' + Date.now();
  var presenceState = {
    activeTabs: 1,
    deviceVisits: 1,
    globalVisits: null,
    labelIdx: 0,
    isLiveRemote: false
  };
  var presenceChannel = null;

  function readActiveTabsMap() {
    var map = {};
    try {
      map = JSON.parse(localStorage.getItem('kangbas_active_tabs_v1') || '{}') || {};
    } catch (e) { map = {}; }
    var now = Date.now();
    var clean = {};
    var keys = Object.keys(map);
    for (var i = 0; i < keys.length; i++) {
      var k = keys[i];
      if (now - Number(map[k] || 0) < 18000) clean[k] = map[k];
    }
    return clean;
  }

  function heartbeatPresence(broadcast) {
    var map = readActiveTabsMap();
    map[presenceTabId] = Date.now();
    try { localStorage.setItem('kangbas_active_tabs_v1', JSON.stringify(map)); } catch (e) {}
    presenceState.activeTabs = Math.max(1, Object.keys(map).length);
    if (broadcast && presenceChannel) {
      try { presenceChannel.postMessage({ type: 'ping', tabId: presenceTabId, count: presenceState.activeTabs }); } catch (e) {}
    }
    updatePresenceBadge();
  }

  function updatePresenceBadge() {
    var countEl = document.getElementById('onlineUserCount');
    var labelEl = document.getElementById('onlineUserLabel');
    var shown = presenceState.globalVisits !== null
      ? presenceState.globalVisits
      : Math.max(presenceState.activeTabs, presenceState.deviceVisits);
    if (countEl) countEl.textContent = new Intl.NumberFormat('id-ID').format(shown);
    if (labelEl) {
      if (presenceState.globalVisits !== null) {
        labelEl.textContent = presenceState.labelIdx % 2 === 0 ? 'Pengguna Online · Terdeteksi' : 'Pengunjung Masuk Web';
      } else {
        labelEl.textContent = presenceState.labelIdx % 2 === 0
          ? 'User Aktif Saat Ini (' + presenceState.activeTabs + ' tab)'
          : 'Pengunjung Masuk (' + presenceState.deviceVisits + ' sesi)';
      }
    }
  }

  window.showPresenceInfo = function () {
    var modeTxt = presenceState.isLiveRemote ? 'Sinkron Global + Perangkat' : 'Deteksi Perangkat & Tab Aktif';
    var msg = modeTxt + ' · ' + presenceState.activeTabs + ' tab aktif · ' + presenceState.deviceVisits + ' kunjungan browser';
    if (presenceState.globalVisits !== null) {
      msg += ' · ' + new Intl.NumberFormat('id-ID').format(presenceState.globalVisits) + ' total masuk web';
    }
    showToast(msg);
  };

  function initVisitorDetection() {
    try {
      var vCount = Number(localStorage.getItem('kangbas_device_visits_v1') || '0');
      if (!sessionStorage.getItem('kangbas_session_counted_v1')) {
        vCount = vCount + 1;
        localStorage.setItem('kangbas_device_visits_v1', String(vCount));
        sessionStorage.setItem('kangbas_session_counted_v1', '1');
      }
      presenceState.deviceVisits = Math.max(1, vCount);
    } catch (e) { presenceState.deviceVisits = 1; }

    try {
      if ('BroadcastChannel' in window) {
        presenceChannel = new BroadcastChannel('kangbas_presence_v1');
        presenceChannel.onmessage = function (ev) {
          if (ev && ev.data && ev.data.type === 'ping') {
            var map = readActiveTabsMap();
            presenceState.activeTabs = Math.max(1, Object.keys(map).length);
            updatePresenceBadge();
          } else if (ev && ev.data && ev.data.type === 'leave') {
            setTimeout(function () {
              var map = readActiveTabsMap();
              presenceState.activeTabs = Math.max(1, Object.keys(map).length);
              updatePresenceBadge();
            }, 60);
          }
        };
      }
    } catch (e) {}

    window.addEventListener('storage', function (ev) {
      if (ev && ev.key === 'kangbas_active_tabs_v1') {
        var map = readActiveTabsMap();
        presenceState.activeTabs = Math.max(1, Object.keys(map).length);
        updatePresenceBadge();
      }
    });

    window.addEventListener('beforeunload', function () {
      try {
        var map = readActiveTabsMap();
        delete map[presenceTabId];
        localStorage.setItem('kangbas_active_tabs_v1', JSON.stringify(map));
        if (presenceChannel) presenceChannel.postMessage({ type: 'leave', tabId: presenceTabId });
      } catch (e) {}
    });

    heartbeatPresence(true);
    setInterval(function () {
      presenceState.labelIdx++;
      heartbeatPresence(true);
    }, 5500);

    try {
      if (navigator.onLine && window.location && window.location.protocol && window.location.protocol.indexOf('http') === 0) {
        var hitFlag = sessionStorage.getItem('kangbas_remote_hit_v1');
        var apiUrl = hitFlag
          ? 'https://api.counterapi.dev/v1/kangbas-my-id/lemari-visits'
          : 'https://api.counterapi.dev/v1/kangbas-my-id/lemari-visits/up';
        var ctrl = typeof AbortController !== 'undefined' ? new AbortController() : null;
        if (ctrl) setTimeout(function () { try { ctrl.abort(); } catch (e) {} }, 4000);
        fetch(apiUrl, ctrl ? { signal: ctrl.signal } : {})
          .then(function (r) { return r.ok ? r.json() : null; })
          .then(function (d) {
            if (d && typeof d.count === 'number') {
              presenceState.globalVisits = d.count;
              presenceState.isLiveRemote = true;
              try { sessionStorage.setItem('kangbas_remote_hit_v1', '1'); } catch (e) {}
              updatePresenceBadge();
            }
          })
          .catch(function () {});
      }
    } catch (e) {}
  }

  function getFavorites() {
    try {
      var parsed = JSON.parse(localStorage.getItem('lemari_kangbas_favorites_v1') || '[]');
      return Array.isArray(parsed) ? parsed : [];
    } catch (e) { return []; }
  }

  window.toggleFavorite = function (ev, itemId) {
    if (ev && ev.stopPropagation) ev.stopPropagation();
    var favs = getFavorites();
    var idx = favs.indexOf(itemId);
    if (idx === -1) {
      favs.push(itemId);
      showToast('Ditambahkan ke Favorit ★');
    } else {
      favs.splice(idx, 1);
      showToast('Dihapus dari Favorit');
    }
    try { localStorage.setItem('lemari_kangbas_favorites_v1', JSON.stringify(favs)); } catch (e) {}
    if (currentView === 'home') renderHome(document.getElementById('contentArea'));
  };

  var WEB_PROVIDER_LIST = [
    { id: 'kie_ai', label: 'Kie.ai', badge: 'KIE.AI', code: 'KIE', baseKey: 'kieBaseUrl', defUrl: 'https://api.kie.ai', portal: 'https://kie.ai/api-key' },
    { id: 'suno_api', label: 'Suno API', badge: 'SUNO API', code: 'SUNO', baseKey: 'sunoBaseUrl', defUrl: 'https://api.sunoapi.org', portal: 'https://sunoapi.org' },
    { id: 'fal_ai', label: 'fal.ai', badge: 'FAL.AI', code: 'FAL', baseKey: 'falBaseUrl', defUrl: 'https://api.fal.ai', portal: 'https://fal.ai/dashboard/keys' },
    { id: 'replicate', label: 'Replicate', badge: 'REPLICATE', code: 'REP', baseKey: 'replicateBaseUrl', defUrl: 'https://api.replicate.com', portal: 'https://replicate.com/account/api-tokens' },
    { id: 'aiml_api', label: 'AI/ML API', badge: 'AI/ML API', code: 'AIML', baseKey: 'aimlBaseUrl', defUrl: 'https://api.aimlapi.com', portal: 'https://aimlapi.com/app/keys' },
    { id: 'runway', label: 'Runway', badge: 'RUNWAY', code: 'RNWY', baseKey: 'runwayBaseUrl', defUrl: 'https://api.dev.runwayml.com', portal: 'https://dev.runwayml.com' },
    { id: 'musicapi', label: 'MusicAPI.ai', badge: 'MUSICAPI', code: 'MUSAPI', baseKey: 'musicApiBaseUrl', defUrl: 'https://api.musicapi.ai', portal: 'https://musicapi.ai' },
    { id: 'piapi', label: 'PiAPI', badge: 'PIAPI', code: 'PIAPI', baseKey: 'piApiBaseUrl', defUrl: 'https://api.piapi.ai', portal: 'https://piapi.ai/workspace' },
    { id: 'elevenlabs', label: 'ElevenLabs', badge: 'ELEVENLABS', code: '11L', baseKey: 'elevenLabsBaseUrl', defUrl: 'https://api.elevenlabs.io', portal: 'https://elevenlabs.io/app/settings/api-keys' }
  ];

  function getWebProviderMeta(id) {
    var norm = normalizeWebProviderId(id);
    for (var i = 0; i < WEB_PROVIDER_LIST.length; i++) {
      if (WEB_PROVIDER_LIST[i].id === norm) return WEB_PROVIDER_LIST[i];
    }
    return { id: 'auto', label: 'Otomatis', badge: 'AUTO', code: 'AUTO', baseKey: '', defUrl: '', portal: '' };
  }

  function normalizeWebProviderId(raw) {
    var s = String(raw || '').trim().toLowerCase();
    if (!s || s === 'auto' || s === 'otomatis') return 'auto';
    if (s === 'kie' || s === 'kie_ai' || s === 'kie.ai' || s === 'kie ai') return 'kie_ai';
    if (s === 'suno' || s === 'suno_api' || s === 'sunoapi' || s === 'suno.org') return 'suno_api';
    if (s === 'fal' || s === 'fal_ai' || s === 'fal.ai' || s === 'falai') return 'fal_ai';
    if (s === 'rep' || s === 'replicate' || s === 'replicate.com') return 'replicate';
    if (s === 'aiml' || s === 'aiml_api' || s === 'aimlapi' || s === 'ai/ml' || s === 'ai/ml api' || s === 'ai_ml') return 'aiml_api';
    if (s === 'rnwy' || s === 'runway' || s === 'runwayml' || s === 'runway_api' || s === 'runway ml') return 'runway';
    if (s === 'musapi' || s === 'musicapi' || s === 'musicapi.ai' || s === 'music_api') return 'musicapi';
    if (s === 'piapi' || s === 'pi_api' || s === 'piapi.ai') return 'piapi';
    if (s === '11l' || s === 'elevenlabs' || s === 'eleven_labs' || s === 'elevenlabs.io' || s === 'eleven labs') return 'elevenlabs';
    return 'auto';
  }

  function inferWebProviderFromKey(tok) {
    var k = String(tok || '').trim();
    if (!k) return null;
    if (k.indexOf('r8_') === 0 && k.length >= 20) return 'replicate';
    if (k.indexOf('sk_') === 0 && k.indexOf('sk-') !== 0 && k.length >= 24) return 'elevenlabs';
    if (k.indexOf('key_') === 0 && k.length >= 24) return 'runway';
    if (/^[A-Za-z0-9_-]{8,}:[A-Za-z0-9_-]{8,}$/.test(k)) return 'fal_ai';
    return null;
  }

  function detectWebLineHint(line) {
    var s = String(line || '').toLowerCase();
    if (/\bfal(\.ai|ai)?\b/.test(s)) return 'fal_ai';
    if (/\breplicate\b/.test(s)) return 'replicate';
    if (/\b(aimlapi|aiml|ai\/ml)\b/.test(s)) return 'aiml_api';
    if (/\brunway(ml)?\b/.test(s)) return 'runway';
    if (/\bmusicapi(\.ai)?\b/.test(s)) return 'musicapi';
    if (/\bpiapi\b/.test(s)) return 'piapi';
    if (/\belevenlabs\b/.test(s)) return 'elevenlabs';
    if (/\bsuno(api)?\b/.test(s)) return 'suno_api';
    if (/\bkie(\.ai|ai)?\b/.test(s)) return 'kie_ai';
    return null;
  }

  function normalizeKeyRecords() {
    var pool = [];
    try { pool = JSON.parse(localStorage.getItem('kangbas_kie_api_key_pool_v1') || '[]') || []; } catch (e) { pool = []; }
    var provMap = {};
    try { provMap = JSON.parse(localStorage.getItem('kangbas_key_providers_v1') || '{}') || {}; } catch (e) { provMap = {}; }
    var musicArr = [];
    try { musicArr = JSON.parse(localStorage.getItem('nk_direct_api_keys_v2') || '[]') || []; } catch (e) { musicArr = []; }

    var byKey = Object.create(null);
    var order = [];

    function upsert(k, prov, status, credits, note) {
      var clean = String(k || '').trim();
      if (!clean) return;
      var p = normalizeWebProviderId(prov || provMap[clean] || inferWebProviderFromKey(clean) || 'auto');
      if (!byKey[clean]) {
        byKey[clean] = {
          key: clean,
          provider: p,
          status: status || 'ready',
          credits: (typeof credits === 'number' && !isNaN(credits)) ? credits : null,
          statusNote: note || ''
        };
        order.push(clean);
      } else {
        if (p !== 'auto') byKey[clean].provider = p;
        if (status) byKey[clean].status = status;
        if (typeof credits === 'number' && !isNaN(credits)) byKey[clean].credits = credits;
        if (note) byKey[clean].statusNote = note;
      }
    }

    if (Array.isArray(musicArr)) {
      for (var i = 0; i < musicArr.length; i++) {
        var item = musicArr[i];
        if (typeof item === 'string') upsert(item, null, 'ready', null, '');
        else if (item && item.key) upsert(item.key, item.provider, item.status, item.credits, item.statusNote);
      }
    }
    if (Array.isArray(pool)) {
      for (var j = 0; j < pool.length; j++) {
        upsert(pool[j], provMap[pool[j]], null, null, '');
      }
    }

    var out = [];
    for (var m = 0; m < order.length; m++) out.push(byKey[order[m]]);
    return out;
  }

  function persistKeyRecords(records) {
    var pool = [];
    var provMap = {};
    var musicArr = [];
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      if (!r || !r.key) continue;
      pool.push(r.key);
      var p = normalizeWebProviderId(r.provider || 'auto');
      provMap[r.key] = getWebProviderMeta(p).code;
      musicArr.push({
        key: r.key,
        provider: p,
        status: r.status || 'ready',
        credits: (typeof r.credits === 'number' && !isNaN(r.credits)) ? r.credits : null,
        statusNote: r.statusNote || ''
      });
    }
    try {
      localStorage.setItem('kangbas_kie_api_key_pool_v1', JSON.stringify(pool));
      localStorage.setItem('kangbas_key_providers_v1', JSON.stringify(provMap));
      localStorage.setItem('nk_direct_api_keys_v2', JSON.stringify(musicArr));
      if (pool.length > 0) localStorage.setItem('nk_direct_api_key_v1', pool[0]);
      else localStorage.removeItem('nk_direct_api_key_v1');
    } catch (e) {}
    recomputeCreditSummaryFromRecords(records);
  }

  function getKeyPool() {
    var recs = normalizeKeyRecords();
    var res = [];
    for (var i = 0; i < recs.length; i++) res.push(recs[i].key);
    return res;
  }
  function getKeyProviders() {
    var recs = normalizeKeyRecords();
    var map = {};
    for (var i = 0; i < recs.length; i++) map[recs[i].key] = recs[i].provider || 'auto';
    return map;
  }
  function getGeminiKey() {
    try { return (localStorage.getItem('kangbas_gemini_api_key_v1') || '').trim(); } catch (e) { return ''; }
  }
  function getOpenAiKey() {
    try { return (localStorage.getItem('kangbas_openai_api_key_v1') || '').trim(); } catch (e) { return ''; }
  }
  function getBaseUrls() {
    try { return JSON.parse(localStorage.getItem('nk_provider_base_urls_v1') || '{}') || {}; } catch (e) { return {}; }
  }
  function getVaultItems() {
    try { return JSON.parse(localStorage.getItem('kangbas_web_vault_v1') || '[]') || []; } catch (e) { return []; }
  }
  function saveVaultItem(toolLabel, title, body) {
    var items = getVaultItems();
    items.unshift({
      id: 'v_' + Date.now(),
      tool: toolLabel,
      title: title || toolLabel,
      body: body,
      pinned: false,
      createdAt: new Date().toLocaleString('id-ID')
    });
    try { localStorage.setItem('kangbas_web_vault_v1', JSON.stringify(items.slice(0, 120))); } catch (e) {}
    showToast('Disimpan ke Gudang Konten');
  }

  function formatCreditsNum(val) {
    if (typeof val !== 'number' || isNaN(val)) return '0';
    return Math.abs(val % 1) < 0.01 ? String(Math.round(val)) : val.toFixed(1);
  }

  function recomputeCreditSummaryFromRecords(records) {
    var totalAll = 0;
    var hasAnyNumeric = false;
    var activeCount = 0;
    var providerTotals = {};
    var providerCounts = {};
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      if (!r || r.status === 'error') continue;
      activeCount++;
      var p = normalizeWebProviderId(r.provider || 'auto');
      providerCounts[p] = (providerCounts[p] || 0) + 1;
      if (typeof r.credits === 'number' && !isNaN(r.credits)) {
        totalAll += r.credits;
        hasAnyNumeric = true;
        providerTotals[p] = (providerTotals[p] || 0) + r.credits;
      }
    }
    var summary = {
      combined: hasAnyNumeric ? totalAll : null,
      kie: typeof providerTotals.kie_ai === 'number' ? providerTotals.kie_ai : null,
      suno: typeof providerTotals.suno_api === 'number' ? providerTotals.suno_api : null,
      providerTotals: providerTotals,
      providerCounts: providerCounts,
      activeKeyCount: activeCount,
      updatedAt: Date.now()
    };
    try { localStorage.setItem('kangbas_credit_summary_v1', JSON.stringify(summary)); } catch (e) {}
    updateTopbarCreditUi(summary);
    return summary;
  }

  function getCachedCreditSummary() {
    var recs = normalizeKeyRecords();
    var computed = recomputeCreditSummaryFromRecords(recs);
    try {
      var saved = JSON.parse(localStorage.getItem('kangbas_credit_summary_v1') || 'null');
      if (saved && typeof saved.combined === 'number' && computed.combined === null) {
        return saved;
      }
    } catch (e) {}
    return computed;
  }

  function buildProviderBreakdownHtml(s) {
    var parts = [];
    var totals = (s && s.providerTotals) || {};
    var counts = (s && s.providerCounts) || {};
    for (var i = 0; i < WEB_PROVIDER_LIST.length; i++) {
      var pm = WEB_PROVIDER_LIST[i];
      var cnt = counts[pm.id] || 0;
      var val = totals[pm.id];
      if (cnt > 0 || typeof val === 'number') {
        var valTxt = typeof val === 'number' ? formatCreditsNum(val) : 'Aktif';
        parts.push('<span style="display:inline-block;padding:2px 8px;border-radius:999px;background:rgba(255,255,255,0.06);border:1px solid rgba(255,179,0,0.3);font-size:11px">' + escHtml(pm.label) + ': <b>' + escHtml(valTxt) + '</b></span>');
      }
    }
    if ((counts.auto || 0) > 0 || typeof totals.auto === 'number') {
      var autoTxt = typeof totals.auto === 'number' ? formatCreditsNum(totals.auto) : 'Cek';
      parts.push('<span style="display:inline-block;padding:2px 8px;border-radius:999px;background:rgba(255,255,255,0.06);border:1px solid rgba(255,179,0,0.3);font-size:11px">Auto: <b>' + escHtml(autoTxt) + '</b></span>');
    }
    return parts.join(' ');
  }

  function updateTopbarCreditUi(summaryArg) {
    var s = summaryArg || getCachedCreditSummary();
    var valEl = document.getElementById('topbarCreditValue');
    if (valEl) {
      if (typeof s.combined === 'number') {
        valEl.textContent = formatCreditsNum(s.combined);
      } else if (s.activeKeyCount > 0) {
        valEl.textContent = 'Cek (' + s.activeKeyCount + ')';
      } else {
        valEl.textContent = '0';
      }
    }
    var boxSummary = document.getElementById('settingsCreditSummaryBox');
    if (boxSummary) {
      var totalStr = typeof s.combined === 'number' ? formatCreditsNum(s.combined) + ' kredit' : (s.activeKeyCount > 0 ? s.activeKeyCount + ' kunci aktif' : '0 kredit');
      var brk = buildProviderBreakdownHtml(s);
      boxSummary.innerHTML = '<div><b>Kolom Kredit (Total Semua API Key)</b>: <span style="color:#ffb300;font-weight:800;font-size:14px">' + totalStr + '</span></div>' +
        (brk ? '<div style="margin-top:6px;display:flex;flex-wrap:wrap;gap:5px">' + brk + '</div>' : '');
    }
  }

  function extractNumericCreditJson(obj, depth) {
    if (!obj || (depth || 0) > 4) return null;
    if (typeof obj === 'number' && !isNaN(obj)) return obj;
    if (typeof obj === 'object') {
      var keys = ['credits', 'credit', 'balance', 'remaining_credits', 'remainingCredits', 'credit_balance', 'creditBalance', 'credits_left', 'creditsLeft', 'total_credits', 'totalCredits', 'available_credits', 'availableCredits', 'left_credits', 'remaining_balance', 'equivalent_in_usd', 'quota', 'points', 'data'];
      for (var i = 0; i < keys.length; i++) {
        var k = keys[i];
        if (!(k in obj)) continue;
        var v = obj[k];
        if (typeof v === 'number' && !isNaN(v)) return v;
        if (typeof v === 'string' && v.trim() !== '' && !isNaN(Number(v))) return Number(v);
        if (v && typeof v === 'object') {
          var nested = extractNumericCreditJson(v, (depth || 0) + 1);
          if (nested !== null) return nested;
        }
      }
    }
    return null;
  }

  async function webFetchWithCors(url, options) {
    try {
      return await fetch(url, options);
    } catch (e) {
      if (location && location.protocol && location.protocol.indexOf('http') === 0 && location.hostname !== 'appassets.androidplatform.net') {
        return await fetch('/proxy?mode=api&target=' + encodeURIComponent(url), options);
      }
      throw e;
    }
  }

  async function webFetchJsonWithCors(url, headers) {
    return await webFetchWithCors(url, { method: 'GET', headers: headers });
  }

  function resolveWebBaseUrl(provId, bases) {
    var m = getWebProviderMeta(provId);
    var custom = (bases && m.baseKey && bases[m.baseKey]) ? String(bases[m.baseKey]).trim() : '';
    return (custom || m.defUrl || '').replace(/\/+$/, '');
  }

  async function querySingleProviderCreditWeb(prov, key, bases) {
    var base = resolveWebBaseUrl(prov, bases);
    var authH = { 'Accept': 'application/json', 'Authorization': 'Bearer ' + key };
    var attempts = [];
    if (prov === 'kie_ai') {
      attempts = [
        { url: base + '/api/v1/chat/credit', headers: authH },
        { url: base + '/api/v1/generate/credit', headers: authH }
      ];
    } else if (prov === 'suno_api') {
      attempts = [
        { url: base + '/api/v1/generate/credit', headers: authH },
        { url: base + '/api/get_limit', headers: authH }
      ];
    } else if (prov === 'fal_ai') {
      attempts = [
        { url: base + '/v1/billing?expand=credits', headers: { 'Accept': 'application/json', 'Authorization': 'Key ' + key } },
        { url: 'https://rest.alpha.fal.ai/tokens/current', headers: { 'Accept': 'application/json', 'Authorization': 'Key ' + key }, noteOnOk: 'Aktif · fal.ai' }
      ];
    } else if (prov === 'replicate') {
      attempts = [
        { url: base + '/v1/account', headers: authH, isReplicate: true }
      ];
    } else if (prov === 'aiml_api') {
      attempts = [
        { url: base + '/v2/billing', headers: authH },
        { url: base + '/v1/billing/balance', headers: authH }
      ];
    } else if (prov === 'runway') {
      attempts = [
        { url: base + '/v1/organization', headers: { 'Accept': 'application/json', 'Authorization': 'Bearer ' + key, 'X-Runway-Version': '2024-11-06' } }
      ];
    } else if (prov === 'musicapi') {
      attempts = [
        { url: base + '/api/v1/get-credits', headers: authH, isMusicApi: true }
      ];
    } else if (prov === 'piapi') {
      attempts = [
        { url: base + '/account/info', headers: { 'Accept': 'application/json', 'X-API-Key': key } },
        { url: base + '/account/info', headers: authH }
      ];
    } else if (prov === 'elevenlabs') {
      attempts = [
        { url: base + '/v1/user/subscription', headers: { 'Accept': 'application/json', 'xi-api-key': key }, isElevenLabs: true }
      ];
    }

    for (var i = 0; i < attempts.length; i++) {
      var att = attempts[i];
      try {
        var resp = await webFetchJsonWithCors(att.url, att.headers);
        if (!resp.ok) continue;
        var j = await resp.json();
        if (j && typeof j.code === 'number' && j.code !== 200 && j.code !== 0) continue;
        if (att.isReplicate) {
          var uname = j && j.username ? ('Aktif · @' + j.username + ' (Replicate)') : 'Aktif (Replicate)';
          return { ok: true, provider: prov, credits: null, statusNote: uname };
        }
        if (att.isElevenLabs) {
          var rem = (j && typeof j.character_limit === 'number')
            ? Math.max(0, Number(j.character_limit) - Number(j.character_count || 0))
            : extractNumericCreditJson(j, 0);
          return { ok: true, provider: prov, credits: rem, statusNote: rem !== null ? ('Sisa ' + formatCreditsNum(rem) + ' karakter') : 'Aktif (ElevenLabs)' };
        }
        if (att.isMusicApi && j && j.data && (typeof j.data.credits === 'number' || typeof j.data.extra_credits === 'number')) {
          var mc = Number(j.data.credits || 0) + Number(j.data.extra_credits || 0);
          return { ok: true, provider: prov, credits: mc, statusNote: '' };
        }
        var c = extractNumericCreditJson(j, 0);
        if (c !== null) {
          return { ok: true, provider: prov, credits: c, statusNote: '' };
        }
        if (att.noteOnOk) {
          return { ok: true, provider: prov, credits: null, statusNote: att.noteOnOk };
        }
      } catch (e) {}
    }
    return null;
  }

  async function probeSingleCreditRecord(rec, bases) {
    var guessed = inferWebProviderFromKey(rec.key);
    var p = normalizeWebProviderId(rec.provider || 'auto');
    var tryProviders = [];
    if (guessed) tryProviders.push(guessed);
    if (p !== 'auto' && tryProviders.indexOf(p) === -1) tryProviders.push(p);
    var defaultsOrder = ['kie_ai', 'suno_api', 'fal_ai', 'aiml_api', 'musicapi', 'piapi', 'runway', 'elevenlabs', 'replicate'];
    for (var d = 0; d < defaultsOrder.length; d++) {
      if (tryProviders.indexOf(defaultsOrder[d]) === -1) tryProviders.push(defaultsOrder[d]);
    }
    if (p !== 'auto') {
      // If user explicitly set a non-auto provider (besides guessed), try it first, and only probe all others if needed
      tryProviders = [p];
      if (guessed && guessed !== p) tryProviders.unshift(guessed);
      if (p === 'kie_ai' || p === 'suno_api') {
        var peer = p === 'kie_ai' ? 'suno_api' : 'kie_ai';
        if (tryProviders.indexOf(peer) === -1) tryProviders.push(peer);
      }
    }

    for (var i = 0; i < tryProviders.length; i++) {
      var res = await querySingleProviderCreditWeb(tryProviders[i], rec.key, bases);
      if (res && res.ok) {
        var c = res.credits;
        var st = (typeof c === 'number' && c <= 0) ? 'exhausted' : 'ready';
        return { key: rec.key, provider: res.provider, status: st, credits: c, statusNote: res.statusNote || '' };
      }
    }
    return rec;
  }

  var creditCheckRunning = false;
  var lastWebCreditRefreshMs = 0;
  window.refreshTopbarCreditsIfStale = function () {
    if (Date.now() - lastWebCreditRefreshMs >= 45000) {
      window.refreshTopbarCredits(false);
    }
  };
  window.refreshTopbarCredits = async function (showDoneToast) {
    if (creditCheckRunning) return;
    var recs = normalizeKeyRecords();
    recomputeCreditSummaryFromRecords(recs);
    if (!recs.length) {
      if (showDoneToast) showToast('Belum ada API Key tersimpan.');
      return;
    }
    creditCheckRunning = true;
    var btn = document.getElementById('settingsCheckCreditBtn');
    if (btn) { btn.disabled = true; btn.textContent = '⏳ Mengecek Semua...'; }
    try {
      var bases = getBaseUrls();
      var updated = await Promise.all(recs.map(function (r) { return probeSingleCreditRecord(r, bases); }));
      lastWebCreditRefreshMs = Date.now();
      persistKeyRecords(updated);
      if (currentView === 'settings') renderSettings(document.getElementById('contentArea'));
      if (showDoneToast) {
        var s = getCachedCreditSummary();
        showToast('Total Kredit (Semua Kunci): ' + (typeof s.combined === 'number' ? formatCreditsNum(s.combined) + ' kredit' : 'Selesai dicek'));
      }
    } finally {
      creditCheckRunning = false;
      var btnAfter = document.getElementById('settingsCheckCreditBtn');
      if (btnAfter) { btnAfter.disabled = false; btnAfter.textContent = '↻ Cek Saldo Semua'; }
    }
  };

  function getKieCandidates() {
    var recs = normalizeKeyRecords();
    var preferred = [];
    var fallback = [];
    for (var i = 0; i < recs.length; i++) {
      var r = recs[i];
      if (r.status === 'error') continue;
      if (r.provider === 'kie_ai' || r.provider === 'auto') preferred.push(r.key);
      else fallback.push(r.key);
    }
    return preferred.concat(fallback);
  }

  function pickKieKey() {
    var cands = getKieCandidates();
    return cands[0] || '';
  }

  function getAiChatEngineBadge(mode) {
    var hasNative = !!window.KangbasNativeGemini;
    var gemKey = getGeminiKey();
    var oaiKey = getOpenAiKey();
    var kieCount = getKieCandidates().length;
    if (mode === 'gemini') {
      if (gemKey) return 'Aktif: Gemini API Key';
      if (hasNative) return 'Aktif: Firebase AI (Login Google)';
      if (kieCount > 0) return 'Otomatis: Kredit Kie.ai (' + kieCount + ' kunci)';
      return 'Perlu Gemini Key / Kie.ai';
    }
    if (oaiKey && mode !== 'gpt-5-2') return 'Aktif: OpenAI Key (sk-...)';
    if (kieCount > 0) return 'Otomatis: Kredit Kie.ai (' + kieCount + ' kunci)';
    if (oaiKey) return 'Aktif: OpenAI Key (sk-...)';
    return 'Perlu Kie.ai / OpenAI Key';
  }

  async function callChatEngine(historyList, mode) {
    var recent = historyList.slice(-12);
    var latestMsg = recent.length ? recent[recent.length - 1].text : '';
    var isGemini = mode === 'gemini';
    var sysPrompt = isGemini
      ? 'Kamu adalah asisten AI bergaya Google Gemini di platform Lemari Kangbas (kangbas.my.id). Jawab cerdas, rapi, terstruktur dengan poin jelas, ramah, dan gunakan Bahasa Indonesia kecuali pengguna meminta bahasa lain.'
      : 'Kamu adalah asisten AI bergaya ChatGPT (OpenAI GPT) di platform Lemari Kangbas (kangbas.my.id). Jawab analitis, ringkas, to-the-point, dan solutif dalam Bahasa Indonesia kecuali pengguna meminta bahasa lain.';

    var lastGemChatErr = '';
    if (isGemini) {
      var gemKey = getGeminiKey();
      if (gemKey) {
        var isAq = gemKey.indexOf('AQ.') === 0;
        var encGem = encodeURIComponent(gemKey);
        var gemModels = ['gemini-3.8-flash', 'gemini-2.5-flash'];
        var gContents = [];
        for (var gIdx = 0; gIdx < recent.length; gIdx++) {
          var gm = recent[gIdx];
          if (!gm || !gm.text || (gIdx === 0 && gm.role === 'bot')) continue;
          gContents.push({ role: gm.role === 'user' ? 'user' : 'model', parts: [{ text: gm.text }] });
        }
        if (!gContents.length) gContents.push({ role: 'user', parts: [{ text: latestMsg }] });
        for (var gmIdx = 0; gmIdx < gemModels.length; gmIdx++) {
          var gmModel = gemModels[gmIdx];
          var eps = isAq
            ? [
                'https://aiplatform.googleapis.com/v1/publishers/google/models/' + gmModel + ':generateContent?key=' + encGem,
                'https://generativelanguage.googleapis.com/v1beta/models/' + gmModel + ':generateContent?key=' + encGem
              ]
            : [
                'https://generativelanguage.googleapis.com/v1beta/models/' + gmModel + ':generateContent?key=' + encGem,
                'https://aiplatform.googleapis.com/v1/publishers/google/models/' + gmModel + ':generateContent?key=' + encGem
              ];
          for (var eIdx = 0; eIdx < eps.length; eIdx++) {
            try {
              var gResp = await webFetchWithCors(eps[eIdx], {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'x-goog-api-key': gemKey },
                body: JSON.stringify({
                  systemInstruction: { parts: [{ text: sysPrompt }] },
                  contents: gContents
                })
              });
              var gJson = await gResp.json().catch(function () { return {}; });
              var gTxt = gJson && gJson.candidates && gJson.candidates[0] && gJson.candidates[0].content && gJson.candidates[0].content.parts && gJson.candidates[0].content.parts[0] && gJson.candidates[0].content.parts[0].text;
              if (gResp.ok && gTxt) return gTxt;
              if (gJson && gJson.error && gJson.error.message) lastGemChatErr = gJson.error.message;
            } catch (gemErr) {
              lastGemChatErr = (gemErr && gemErr.message) ? gemErr.message : lastGemChatErr;
            }
          }
        }
      }

      if (window.KangbasNativeGemini) {
        try {
          var convLines = [];
          for (var nIdx = 0; nIdx < recent.length - 1; nIdx++) {
            var nm = recent[nIdx];
            if (!nm || !nm.text || (nIdx === 0 && nm.role === 'bot')) continue;
            convLines.push((nm.role === 'user' ? 'User: ' : 'Asisten: ') + nm.text);
          }
          var fullPrompt = convLines.length
            ? ('Riwayat percakapan:\n' + convLines.join('\n') + '\n\nPertanyaan terbaru:\n' + latestMsg)
            : latestMsg;
          return await window.KangbasNativeGemini({
            prompt: fullPrompt,
            systemInstruction: sysPrompt,
            temperature: 0.65
          });
        } catch (nativeErr) {}
      }
    }

    var openaiMsgs = [{ role: 'system', content: sysPrompt }];
    for (var mIdx = 0; mIdx < recent.length; mIdx++) {
      var cm = recent[mIdx];
      if (!cm || !cm.text || (mIdx === 0 && cm.role === 'bot')) continue;
      openaiMsgs.push({ role: cm.role === 'user' ? 'user' : 'assistant', content: cm.text });
    }

    var targetModel = mode === 'gpt-4o' ? 'gpt-4o' : (mode === 'gpt-5-2' ? 'gpt-5.2' : (mode === 'gpt-4o-mini' ? 'gpt-4o-mini' : 'gemini-3-8-flash-openai'));
    var openAiKey = getOpenAiKey();
    if (!isGemini && openAiKey) {
      try {
        var directModel = targetModel === 'gpt-5.2' ? 'gpt-4o' : targetModel;
        var oResp = await webFetchWithCors('https://api.openai.com/v1/chat/completions', {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'Authorization': 'Bearer ' + openAiKey
          },
          body: JSON.stringify({ model: directModel, messages: openaiMsgs, temperature: 0.65 })
        });
        var oJson = await oResp.json();
        var oReply = oJson && oJson.choices && oJson.choices[0] && oJson.choices[0].message && oJson.choices[0].message.content;
        if (oReply) return oReply;
        if (oJson && oJson.error && oJson.error.message && !getKieCandidates().length) {
          throw new Error(oJson.error.message);
        }
      } catch (oErr) {
        if (!getKieCandidates().length) throw oErr;
      }
    }

    var kieKeys = getKieCandidates();
    if (kieKeys.length > 0) {
      var base = (getBaseUrls().kieBaseUrl || 'https://api.kie.ai').replace(/\/+$/, '');
      var kieAttempts = isGemini
        ? [
            { url: base + '/gemini-3-8-flash-openai/v1/chat/completions', model: 'gemini-3-8-flash-openai' },
            { url: base + '/gemini-3-6-flash-openai/v1/chat/completions', model: 'gemini-3-6-flash-openai' },
            { url: base + '/gemini-3-flash/v1/chat/completions', model: 'gemini-3-flash' },
            { url: base + '/gemini-3-pro/v1/chat/completions', model: 'gemini-3-pro' },
            { url: base + '/gpt-5-2/v1/chat/completions', model: 'gpt-5-2' },
            { url: base + '/gemini-2.5-flash/v1/chat/completions', model: 'gemini-2.5-flash' },
            { url: base + '/v1/chat/completions', model: 'gpt-4o-mini' }
          ]
        : [
            { url: base + '/gpt-5-2/v1/chat/completions', model: 'gpt-5-2' },
            { url: base + '/gemini-3-8-flash-openai/v1/chat/completions', model: 'gemini-3-8-flash-openai' },
            { url: base + '/gemini-3-flash/v1/chat/completions', model: 'gemini-3-flash' },
            { url: base + '/v1/chat/completions', model: targetModel },
            { url: base + '/v1/chat/completions', model: 'gpt-4o-mini' }
          ];
      var lastErr = 'Gagal memanggil API Kie.ai.';
      for (var i = 0; i < kieKeys.length; i++) {
        for (var md = 0; md < kieAttempts.length; md++) {
          try {
            var att = kieAttempts[md];
            var kResp = await webFetchWithCors(att.url, {
              method: 'POST',
              headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer ' + kieKeys[i]
              },
              body: JSON.stringify({ model: att.model, messages: openaiMsgs, stream: false })
            });
            var kJson = await kResp.json().catch(function () { return {}; });
            var reply = (kJson && kJson.choices && kJson.choices[0] && kJson.choices[0].message && kJson.choices[0].message.content) ||
              (kJson && typeof kJson.output_text === 'string' && kJson.output_text);
            if (kResp.ok && reply) return reply;
            lastErr = (kJson && (kJson.msg || (kJson.error && kJson.error.message))) || ('HTTP ' + kResp.status);
          } catch (err) {
            lastErr = err && err.message ? err.message : lastErr;
          }
        }
      }
      throw new Error(lastGemChatErr ? (lastErr + ' (' + lastGemChatErr + ')') : lastErr);
    }

    if (lastGemChatErr) throw new Error(lastGemChatErr);
    if (isGemini) {
      throw new Error('Belum ada API Key Gemini atau Kie.ai. Buka menu Pengaturan Kunci untuk menempelkan Gemini API Key (AIza...) atau kunci Kie.ai.');
    }
    throw new Error('Belum ada API Key untuk ChatGPT. Tempel kunci Kie.ai (otomatis jalan untuk GPT-4o / GPT-4o Mini / GPT-5.2) atau OpenAI Key (sk-...) di Pengaturan Kunci.');
  }

  async function callStudioAi(prompt, systemInstruction) {
    if (window.KangbasNativeGemini) {
      try {
        return await window.KangbasNativeGemini({
          prompt: prompt,
          systemInstruction: systemInstruction || '',
          temperature: 0.55
        });
      } catch (nativeErr) {}
    }

    var lastGemErr = '';
    var gemKey = getGeminiKey();
    if (gemKey) {
      var isAq = gemKey.indexOf('AQ.') === 0;
      var encGem = encodeURIComponent(gemKey);
      var gemModels = ['gemini-3.8-flash', 'gemini-2.5-flash'];
      var payload = {
        contents: [{ role: 'user', parts: [{ text: (systemInstruction ? systemInstruction + '\n\n' : '') + prompt }] }]
      };
      for (var gmIdx = 0; gmIdx < gemModels.length; gmIdx++) {
        var gmModel = gemModels[gmIdx];
        var eps = isAq
          ? [
              'https://aiplatform.googleapis.com/v1/publishers/google/models/' + gmModel + ':generateContent?key=' + encGem,
              'https://generativelanguage.googleapis.com/v1beta/models/' + gmModel + ':generateContent?key=' + encGem
            ]
          : [
              'https://generativelanguage.googleapis.com/v1beta/models/' + gmModel + ':generateContent?key=' + encGem,
              'https://aiplatform.googleapis.com/v1/publishers/google/models/' + gmModel + ':generateContent?key=' + encGem
            ];
        for (var eIdx = 0; eIdx < eps.length; eIdx++) {
          try {
            var gResp = await webFetchWithCors(eps[eIdx], {
              method: 'POST',
              headers: { 'Content-Type': 'application/json', 'x-goog-api-key': gemKey },
              body: JSON.stringify(payload)
            });
            var gJson = await gResp.json().catch(function () { return {}; });
            var txt = gJson && gJson.candidates && gJson.candidates[0] && gJson.candidates[0].content && gJson.candidates[0].content.parts && gJson.candidates[0].content.parts[0] && gJson.candidates[0].content.parts[0].text;
            if (gResp.ok && txt) return txt;
            if (gJson && gJson.error && gJson.error.message) lastGemErr = gJson.error.message;
          } catch (gErr) {
            lastGemErr = (gErr && gErr.message) ? gErr.message : lastGemErr;
          }
        }
      }
    }

    var kieKeys = getKieCandidates();
    if (kieKeys.length > 0) {
      var base = (getBaseUrls().kieBaseUrl || 'https://api.kie.ai').replace(/\/+$/, '');
      var msgs = [];
      if (systemInstruction) msgs.push({ role: 'system', content: systemInstruction });
      msgs.push({ role: 'user', content: prompt });
      var kieStudioRoutes = [
        { url: base + '/gemini-3-8-flash-openai/v1/chat/completions', model: 'gemini-3-8-flash-openai' },
        { url: base + '/gemini-3-6-flash-openai/v1/chat/completions', model: 'gemini-3-6-flash-openai' },
        { url: base + '/gemini-3-flash/v1/chat/completions', model: 'gemini-3-flash' },
        { url: base + '/gemini-3-pro/v1/chat/completions', model: 'gemini-3-pro' },
        { url: base + '/gpt-5-2/v1/chat/completions', model: 'gpt-5-2' },
        { url: base + '/gemini-2.5-flash/v1/chat/completions', model: 'gemini-2.5-flash' },
        { url: base + '/v1/chat/completions', model: 'gpt-4o-mini' },
        { url: base + '/v1/chat/completions', model: 'gpt-4o' }
      ];
      var lastErr = 'Gagal memanggil API Kie.ai.';
      for (var i = 0; i < kieKeys.length; i++) {
        for (var r = 0; r < kieStudioRoutes.length; r++) {
          try {
            var route = kieStudioRoutes[r];
            var kResp = await webFetchWithCors(route.url, {
              method: 'POST',
              headers: {
                'Content-Type': 'application/json',
                'Authorization': 'Bearer ' + kieKeys[i]
              },
              body: JSON.stringify({ model: route.model, messages: msgs, stream: false })
            });
            var kJson = await kResp.json().catch(function () { return {}; });
            var reply = (kJson && kJson.choices && kJson.choices[0] && kJson.choices[0].message && kJson.choices[0].message.content) ||
              (kJson && typeof kJson.output_text === 'string' && kJson.output_text);
            if (kResp.ok && reply) return reply;
            lastErr = (kJson && (kJson.msg || (kJson.error && kJson.error.message))) || ('HTTP ' + kResp.status);
          } catch (err) {
            lastErr = err && err.message ? err.message : lastErr;
          }
        }
      }
      throw new Error(lastGemErr ? (lastErr + ' (' + lastGemErr + ')') : lastErr);
    }

    if (lastGemErr) throw new Error(lastGemErr);
    throw new Error('Belum ada API Key. Buka menu Pengaturan Kunci untuk menempelkan kunci Kie.ai atau Gemini.');
  }

  function decodeBase64Utf8(b64) {
    var bin = atob(b64);
    var bytes = new Uint8Array(bin.length);
    for (var i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    return new TextDecoder('utf-8').decode(bytes);
  }

  function findItemMeta(viewId) {
    for (var i = 0; i < CATEGORIES.length; i++) {
      for (var j = 0; j < CATEGORIES[i].items.length; j++) {
        if (CATEGORIES[i].items[j].id === viewId) return CATEGORIES[i].items[j];
      }
    }
    return null;
  }

  var ignoreNextPopstateCount = 0;

  function isNativeWebViewEnv() {
    return !!(window.KangbasAndroid && window.KangbasAndroid.setPortalBackState);
  }

  function hasOpenPortalModal() {
    var wm = document.getElementById('welcomeModal');
    var qm = document.getElementById('qrisModal');
    var tm = document.getElementById('themeModal');
    return Boolean(
      (wm && wm.classList.contains('open')) ||
      (qm && qm.classList.contains('open')) ||
      (tm && tm.classList.contains('open'))
    );
  }

  function syncPortalBackState() {
    var hasInternalBack = hasOpenPortalModal() || currentView !== 'home';
    try {
      if (window.KangbasAndroid && window.KangbasAndroid.setPortalBackState) {
        window.KangbasAndroid.setPortalBackState(hasInternalBack);
      }
    } catch (e) {}
  }

  window.__kangbasHandleBack = function () {
    var tm = document.getElementById('themeModal');
    if (tm && tm.classList.contains('open')) {
      closeThemeModal();
      return true;
    }
    var qm = document.getElementById('qrisModal');
    if (qm && qm.classList.contains('open')) {
      closeQrisModal();
      return true;
    }
    var wm = document.getElementById('welcomeModal');
    if (wm && wm.classList.contains('open')) {
      wm.classList.remove('open');
      updateFloatingBtnVisibility();
      return true;
    }
    if (currentView !== 'home') {
      openView('home', false);
      return true;
    }
    syncPortalBackState();
    return false;
  };

  function buildEmbeddedFrameHtml(rawHtml) {
    var bridgeTag = '<script>' +
      '(function(){' +
      'if(!window.parent||window.parent===window)return;' +
      'try{if(!window.KangbasAndroid&&window.parent.KangbasAndroid){window.KangbasAndroid=window.parent.KangbasAndroid;}}catch(e){}' +
      'try{if(!window.KangbasNativeGemini&&window.parent.KangbasNativeGemini){window.KangbasNativeGemini=window.parent.KangbasNativeGemini;}}catch(e){}' +
      'try{' +
      'if(typeof window.parent.fetch==="function"){' +
      'var pFetch=window.parent.fetch.bind(window.parent);' +
      'var origFetch=typeof window.fetch==="function"?window.fetch.bind(window):null;' +
      'var hasNativeBridge=!!window.parent.__kangbasEarlyBridgeInstalled;' +
      'var parentOrigin="";try{parentOrigin=window.parent.location&&window.parent.location.origin?window.parent.location.origin:"";}catch(e){parentOrigin="";}' +
      'window.fetch=function(input,init){' +
      'var url="";try{url=typeof input==="string"?input:(input&&input.url?String(input.url):String(input||""));}catch(e){url="";}' +
      'if(url.indexOf("/quran-proxy?")===0||url.indexOf("/youtube-proxy?")===0||url.indexOf("/proxy?")===0||url.indexOf("/api/")===0){' +
      'var relTarget=(parentOrigin&&parentOrigin!=="null")?(parentOrigin+url):url;' +
      'return pFetch(typeof input==="string"?relTarget:input,init);' +
      '}' +
      'if(/^https?:\\/\\//i.test(url)){' +
      'if(hasNativeBridge){return pFetch(input,init);}' +
      'return (origFetch?origFetch(input,init):pFetch(input,init)).catch(function(err){' +
      'if(parentOrigin&&parentOrigin.indexOf("http")===0&&parentOrigin.indexOf("appassets.androidplatform.net")===-1){' +
      'var proxyUrl=parentOrigin+"/proxy?mode=api&target="+encodeURIComponent(url);' +
      'return pFetch(proxyUrl,init);' +
      '}' +
      'throw err;' +
      '});' +
      '}' +
      'return origFetch?origFetch(input,init):pFetch(input,init);' +
      '};' +
      '}' +
      '}catch(e){}' +
      '})();' +
      '<' + '/script>';
    if (/<head>/i.test(rawHtml)) {
      return rawHtml.replace(/<head>/i, '<head>\n' + bridgeTag);
    }
    return bridgeTag + '\n' + rawHtml;
  }

  function updateFloatingBtnVisibility() {
    var fb = document.getElementById('floatingQrisBtn');
    var modalOpen = hasOpenPortalModal();
    var inIframe = currentView.indexOf('mod:') === 0;
    if (fb) {
      fb.style.display = (modalOpen || inIframe) ? 'none' : 'inline-flex';
    }
    syncPortalBackState();
  }

  window.openView = function (viewId, fromPopstate) {
    var targetView = viewId || 'home';
    currentView = targetView;

    if (!isNativeWebViewEnv() && typeof window.history !== 'undefined' && window.history.pushState) {
      try {
        if (targetView === 'home') {
          if (!fromPopstate && window.history.state && window.history.state.kangbasPortal === 'subview') {
            ignoreNextPopstateCount++;
            setTimeout(function () { if (ignoreNextPopstateCount > 0) ignoreNextPopstateCount--; }, 350);
            window.history.back();
          } else {
            window.history.replaceState({ kangbasPortal: 'home' }, '', window.location.pathname + window.location.search);
          }
        } else if (!fromPopstate) {
          var subUrl = window.location.pathname + window.location.search + '#menu-' + encodeURIComponent(targetView);
          if (!window.history.state || window.history.state.kangbasPortal !== 'subview') {
            window.history.pushState({ kangbasPortal: 'subview', viewId: targetView }, '', subUrl);
          } else {
            window.history.replaceState({ kangbasPortal: 'subview', viewId: targetView }, '', subUrl);
          }
        }
      } catch (e) {}
    }

    var backBtn = document.getElementById('topbarBackBtn');
    var brandChip = document.getElementById('topbarBrandChip');
    if (backBtn) backBtn.style.display = currentView === 'home' ? 'none' : 'inline-flex';
    if (brandChip) brandChip.style.display = currentView === 'home' ? 'inline-flex' : 'none';

    var area = document.getElementById('contentArea');
    var titleEl = document.getElementById('topbarTitle');
    var meta = findItemMeta(currentView);
    if (titleEl) titleEl.textContent = currentView === 'home' ? 'Lemari Kangbas' : (meta ? meta.title : 'Lemari Kangbas');
    updateTopbarCreditUi();
    updateFloatingBtnVisibility();

    if (currentView.indexOf('mod:') === 0) {
      area.classList.add('iframe-mode');
      var modId = currentView.substring(4);
      var mod = null;
      for (var i = 0; i < EMBEDDED_MODULES.length; i++) {
        if (EMBEDDED_MODULES[i].id === modId) { mod = EMBEDDED_MODULES[i]; break; }
      }
      if (!mod) { openView('home', fromPopstate); return; }
      if (!decodedCache[mod.id]) decodedCache[mod.id] = decodeBase64Utf8(mod.b64);
      area.innerHTML = '<iframe id="studioFrame" title="' + escHtml(mod.title) + '" sandbox="allow-scripts allow-same-origin allow-forms allow-popups allow-modals allow-downloads"></iframe>';
      document.getElementById('studioFrame').srcdoc = buildEmbeddedFrameHtml(decodedCache[mod.id]);
      return;
    }

    area.classList.remove('iframe-mode');
    area.scrollTop = 0;
    if (currentView === 'home') renderHome(area);
    else if (currentView === 'ai-chat') renderAiChat(area);
    else if (currentView === 'video-gen') renderVideoGen(area);
    else if (currentView === 'tool-seo') renderStructuredTool(area, 'SEO');
    else if (currentView === 'tool-plan') renderStructuredTool(area, 'PLAN');
    else if (currentView === 'tool-music') renderStructuredTool(area, 'MUSIC');
    else if (currentView === 'tool-script') renderStructuredTool(area, 'SCRIPT');
    else if (currentView === 'tool-gambarku') renderStructuredTool(area, 'GAMBARKU');
    else if (currentView === 'calc-cuan') renderCalculator(area);
    else if (currentView === 'teleprompter') renderTeleprompter(area);
    else if (currentView === 'vault') renderVault(area);
    else if (currentView === 'academy') renderAcademy(area);
    else if (currentView === 'android-app') renderAndroidApp(area);
    else if (currentView === 'settings') { renderSettings(area); refreshTopbarCreditsIfStale(); }
    else renderHome(area);
  };

  window.addEventListener('popstate', function () {
    if (ignoreNextPopstateCount > 0) {
      ignoreNextPopstateCount--;
      return;
    }
    if (hasOpenPortalModal()) {
      var tm = document.getElementById('themeModal');
      if (tm && tm.classList.contains('open')) closeThemeModal();
      var qm = document.getElementById('qrisModal');
      if (qm && qm.classList.contains('open')) closeQrisModal();
      var wm = document.getElementById('welcomeModal');
      if (wm && wm.classList.contains('open')) {
        wm.classList.remove('open');
        updateFloatingBtnVisibility();
      }
      if (!isNativeWebViewEnv() && currentView !== 'home') {
        try {
          var keepUrl = window.location.pathname + window.location.search + '#menu-' + encodeURIComponent(currentView);
          window.history.pushState({ kangbasPortal: 'subview', viewId: currentView }, '', keepUrl);
        } catch (e) {}
      }
      return;
    }
    if (currentView !== 'home') {
      openView('home', true);
    }
  });

  window.addEventListener('message', function (ev) {
    if (ev && ev.data && ev.data.type === 'kangbas_open_settings') {
      openView('settings');
    }
  });

  var typingPhrases = [
    'Musik, Visual, SEO & Script AI',
    'Tools gratis untuk kreator YouTube',
    'Konten Ngaji, Kilatmail & Video AI'
  ];
  var typingState = { phraseIdx: 0, charIdx: 0, deleting: false, timer: null };

  function startHeroTyping() {
    if (typingState.timer) return;
    function tick() {
      var el = document.getElementById('heroTypingText');
      if (!el) { typingState.timer = setTimeout(tick, 600); return; }
      var phrase = typingPhrases[typingState.phraseIdx % typingPhrases.length];
      if (!typingState.deleting) {
        typingState.charIdx++;
        el.textContent = phrase.slice(0, typingState.charIdx);
        if (typingState.charIdx >= phrase.length) {
          typingState.deleting = true;
          typingState.timer = setTimeout(tick, 1800);
          return;
        }
        typingState.timer = setTimeout(tick, 55);
      } else {
        typingState.charIdx--;
        el.textContent = phrase.slice(0, Math.max(0, typingState.charIdx));
        if (typingState.charIdx <= 0) {
          typingState.deleting = false;
          typingState.phraseIdx = (typingState.phraseIdx + 1) % typingPhrases.length;
          typingState.timer = setTimeout(tick, 320);
          return;
        }
        typingState.timer = setTimeout(tick, 30);
      }
    }
    tick();
  }

  function renderHome(area) {
    var favList = getFavorites();
    var totalTools = 0;
    for (var c = 0; c < CATEGORIES.length; c++) totalTools += CATEGORIES[c].items.length;

    var chipsHtml = '<button type="button" class="filter-chip ' + (selectedCategory === 'all' ? 'active' : '') + '" onclick="setHomeCat(\'all\')">Semua (' + totalTools + ')</button>';
    for (var i = 0; i < CATEGORIES.length; i++) {
      var cat = CATEGORIES[i];
      chipsHtml += '<button type="button" class="filter-chip ' + (selectedCategory === cat.id ? 'active' : '') + '" onclick="setHomeCat(\'' + cat.id + '\')">' + escHtml(cat.title) + '</button>';
    }

    var q = searchQuery.trim().toLowerCase();
    var cardsHtml = '';
    for (var s = 0; s < CATEGORIES.length; s++) {
      var sec = CATEGORIES[s];
      if (selectedCategory !== 'all' && selectedCategory !== 'favorites' && selectedCategory !== sec.id) continue;
      for (var k = 0; k < sec.items.length; k++) {
        var item = sec.items[k];
        var favActive = favList.indexOf(item.id) !== -1;
        if (selectedCategory === 'favorites' && !favActive) continue;
        var hay = (item.title + ' ' + item.keywords + ' ' + sec.title).toLowerCase();
        if (q && hay.indexOf(q) === -1) continue;
        cardsHtml += '<div class="tool-card" role="button" tabindex="0" onclick="openView(\'' + item.id + '\')" onkeydown="if(event.key===\'Enter\'||event.key===\' \'){event.preventDefault();openView(\'' + item.id + '\');}">' +
          '<span class="tool-card-blur-bg" aria-hidden="true">' + getToolSvg(item.iconKey, 'bg_' + item.id) + '</span>' +
          '<span class="tool-card-scrim" aria-hidden="true"></span>' +
          '<button type="button" class="fav-star-btn ' + (favActive ? 'is-fav' : '') + '" onclick="toggleFavorite(event, \'' + item.id + '\')" title="' + (favActive ? 'Hapus dari Favorit' : 'Tandai Favorit') + '" aria-label="Favorit ' + escHtml(item.title) + '">' +
          getToolSvg(favActive ? 'star-filled' : 'star', 'fav_' + item.id) +
          '</button>' +
          '<span class="tool-card-icon">' + getToolSvg(item.iconKey, 'fg_' + item.id) + '</span>' +
          '<div class="tool-card-title">' + escHtml(item.title) + '</div>' +
          '</div>';
      }
    }

    var gridBlock = cardsHtml
      ? '<div class="tools-grid" id="toolsDirectory">' + cardsHtml + '</div>'
      : '<div class="panel" id="toolsDirectory"><p style="margin:0;color:var(--text-muted);text-align:center">' +
        (selectedCategory === 'favorites' && !q
          ? 'Belum ada menu favorit. Klik ikon bintang (☆) di pojok kiri kartu untuk menandai alat andalan.'
          : 'Tidak ada menu yang cocok dengan "' + escHtml(searchQuery) + '".') +
        '</p></div>';

    area.innerHTML = '<div class="container">' +
      '<section class="hero-card">' +
      '<div class="hero-top-actions">' +
      '<button type="button" class="hero-mini-btn theme-menu-btn" id="themeMenuBtn" onclick="openThemeModal()" title="Menu Tema Bergambar" aria-label="Menu Tema Bergambar">🎨</button>' +
      '<button type="button" class="hero-mini-btn" onclick="openWelcomeModal()" title="Ucapan Selamat Datang">👋</button>' +
      '<button type="button" class="hero-mini-btn" onclick="openQrisModal()" title="Dukungan Uang Kopi QRIS">☕</button>' +
      '</div>' +
      '<div class="hero-kicker"><span class="hero-kicker-dot"></span><span>' + totalTools + '+ Tools AI Konten Kreator</span></div>' +
      '<h1 class="hero-brand">Lemari <span>Kangbas</span></h1>' +
      '<p class="hero-sub">Pusat Alat &amp; Sumber Daya Konten Kreator</p>' +
      '<div class="hero-typing-pill"><span id="heroTypingText">' + escHtml(typingPhrases[0]) + '</span><span class="hero-typing-cursor"></span></div>' +
      '<div class="hero-contact-bar">' +
      '<span class="hero-avatar-k">K</span>' +
      '<a href="https://kangbas.my.id" target="_blank" rel="noopener" class="hero-contact-link">kangbas.my.id</a>' +
      '<span class="hero-contact-sep">|</span>' +
      '<a href="mailto:admin@kangbas.my.id" class="hero-contact-link">admin@kangbas.my.id</a>' +
      '</div>' +
      '<div class="hero-online-pill" role="button" tabindex="0" onclick="showPresenceInfo()" onkeydown="if(event.key===\'Enter\'||event.key===\' \'){event.preventDefault();showPresenceInfo();}" style="cursor:pointer" title="Klik untuk detail deteksi pengunjung">' +
      '<span class="status-dot"></span><b id="onlineUserCount">1</b> <span id="onlineUserLabel">User Aktif Saat Ini</span>' +
      '</div>' +
      '</section>' +
      '<section class="search-card">' +
      '<div class="search-card-label">CARI MENU ALAT</div>' +
      '<div class="search-row">' +
      '<div class="search-input-wrap">' +
      '<span class="search-icon">' + getToolSvg('seo') + '</span>' +
      '<input class="search-input" id="homeSearchInput" placeholder="Cari menu..." value="' + escHtml(searchQuery) + '" oninput="onHomeSearch(this.value)" />' +
      (searchQuery ? '<button type="button" class="search-clear-btn" onclick="onHomeSearch(\'\')" title="Bersihkan">✕</button>' : '') +
      '</div>' +
      '<button type="button" class="fav-filter-btn ' + (selectedCategory === 'favorites' ? 'active' : '') + '" onclick="setHomeCat(selectedCategory===\'favorites\'?\'all\':\'favorites\')">★ Favorit ' + favList.length + '</button>' +
      '</div>' +
      '<div class="chip-row">' + chipsHtml + '</div>' +
      '</section>' +
      gridBlock +
      '<footer class="portal-footer">Lemari Kangbas · kangbas.my.id · admin@kangbas.my.id</footer>' +
      '</div>';

    updatePresenceBadge();
    startHeroTyping();
  }

  window.openWelcomeModal = function () {
    var qm = document.getElementById('qrisModal');
    if (qm) qm.classList.remove('open');
    var tm = document.getElementById('themeModal');
    if (tm) tm.classList.remove('open');
    var wImg = document.getElementById('welcomeQrisImg');
    if (wImg && !wImg.src) wImg.src = QRIS_IMAGE_URI || 'qris-shopeepay.jpg';
    var wm = document.getElementById('welcomeModal');
    if (wm) wm.classList.add('open');
    updateFloatingBtnVisibility();
  };

  window.closeWelcomeWithThanks = function () {
    var wm = document.getElementById('welcomeModal');
    if (wm) wm.classList.remove('open');
    updateFloatingBtnVisibility();
    showToast('Selamat berkarya di Lemari Kangbas! Semoga dilipatgandakan rezekinya 🤲');
  };

  window.proceedFromWelcomeToQris = function () {
    window.closeWelcomeWithThanks();
  };

  window.selectQrisNominal = function (label, btnEl) {
    var btns = document.querySelectorAll('#qrisNominalGrid .nominal-chip, #welcomeQrisNominalGrid .nominal-chip');
    for (var i = 0; i < btns.length; i++) {
      btns[i].classList.toggle('active', btns[i].textContent.trim() === label);
    }
    var txt = '☕ ' + label + ' · Terima Kasih, Semoga Dilipatgandakan Rezekinya 🤲';
    var note1 = document.getElementById('qrisNominalNote');
    if (note1) note1.textContent = txt;
    var note2 = document.getElementById('welcomeQrisNominalNote');
    if (note2) note2.textContent = txt;
  };

  window.openQrisModal = function () {
    var wm = document.getElementById('welcomeModal');
    if (wm) wm.classList.remove('open');
    var tm = document.getElementById('themeModal');
    if (tm) tm.classList.remove('open');
    var img = document.getElementById('qrisModalImg');
    if (img && !img.src) img.src = QRIS_IMAGE_URI || 'qris-shopeepay.jpg';
    var modal = document.getElementById('qrisModal');
    if (modal) modal.classList.add('open');
    updateFloatingBtnVisibility();
  };

  window.closeQrisModal = function () {
    var modal = document.getElementById('qrisModal');
    if (modal) modal.classList.remove('open');
    updateFloatingBtnVisibility();
  };

  window.closeQrisModalWithThanks = function () {
    closeQrisModal();
    showToast('Selamat berkarya di Lemari Kangbas! Semoga dilipatgandakan rezekinya 🤲');
  };

  window.downloadQrisImage = function () {
    try {
      var a = document.createElement('a');
      a.href = QRIS_IMAGE_URI || 'qris-shopeepay.jpg';
      a.download = 'QRIS-LEMARI-KANGBAS.jpg';
      document.body.appendChild(a);
      a.click();
      document.body.removeChild(a);
      showToast('Gambar QRIS Lemari Kangbas diunduh');
    } catch (e) {
      openQrisModal();
    }
  };

  window.setHomeCat = function (catId) {
    selectedCategory = catId;
    renderHome(document.getElementById('contentArea'));
  };

  window.onHomeSearch = function (val) {
    searchQuery = val || '';
    renderHome(document.getElementById('contentArea'));
    var inp = document.getElementById('homeSearchInput');
    if (inp) {
      inp.focus();
      inp.setSelectionRange(inp.value.length, inp.value.length);
    }
  };

  function renderAndroidApp(area) {
    var isNativeBridge = !!window.KangbasAndroid || !!window.KangbasNativeGemini;
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">📱 Aplikasi Android · Lemari Kangbas</h2><p class="panel-sub">Akses penuh Lemari Kangbas (kangbas.my.id) di perangkat Android atau pasang sebagai Web App (PWA).</p></div>' +
      '<span class="status-pill"><span class="status-dot"></span>' + (isNativeBridge ? 'Berjalan di Aplikasi Android' : 'Mode Browser / Web App') + '</span></div>' +
      '<div class="output-box">' +
      '• Status Koneksi: Online (kangbas.my.id)\n' +
      '• Bridge Native Android: ' + (isNativeBridge ? 'Aktif (AI & Kunci Tersinkron)' : 'Mode Web Browser Standar') + '\n' +
      '• Email Admin: admin@kangbas.my.id\n' +
      '• Penyimpanan Favorit & Gudang: Otomatis tersimpan lokal.' +
      '</div>' +
      '<div class="btn-row">' +
      '<button class="btn gold" onclick="triggerPwaInstall()">📲 Pasang Web App ke Layar Utama</button>' +
      '<button class="btn primary" onclick="openView(\'settings\')">🔑 Kelola API Key (Pengaturan Kunci)</button>' +
      '<button class="btn" onclick="openView(\'home\')">← Kembali ke Menu Utama</button>' +
      '</div>' +
      '</div></div>';
  }

  window.triggerPwaInstall = async function () {
    if (deferredInstallPrompt) {
      try {
        deferredInstallPrompt.prompt();
        await deferredInstallPrompt.userChoice;
        deferredInstallPrompt = null;
        return;
      } catch (e) {}
    }
    showToast('Di browser HP: ketuk menu ⋮ lalu pilih "Tambahkan ke Layar Utama".');
  };

  window.setAiChatMode = function (modeId) {
    aiChatMode = modeId || 'gemini';
    renderAiChat(document.getElementById('contentArea'));
  };

  window.resetAiChat = function () {
    chatHistory = [
      { role: 'bot', text: 'Percakapan direset. Pilih Gemini AI atau ChatGPT di atas lalu kirim pertanyaan baru.' }
    ];
    renderAiChat(document.getElementById('contentArea'));
  };

  function renderAiChat(area) {
    var modes = [
      { id: 'gemini', label: '✨ Gemini AI' },
      { id: 'gpt-4o', label: '🤖 ChatGPT · GPT-4o' },
      { id: 'gpt-4o-mini', label: '⚡ ChatGPT · GPT-4o Mini' },
      { id: 'gpt-5-2', label: '🚀 GPT-5.2' }
    ];
    var modeChips = '';
    for (var mc = 0; mc < modes.length; mc++) {
      var md = modes[mc];
      modeChips += '<button type="button" class="filter-chip ' + (aiChatMode === md.id ? 'active' : '') + '" onclick="setAiChatMode(\'' + md.id + '\')">' + escHtml(md.label) + '</button>';
    }
    var engineBadge = getAiChatEngineBadge(aiChatMode);
    var msgsHtml = '';
    for (var i = 0; i < chatHistory.length; i++) {
      var m = chatHistory[i];
      var tagHtml = m.tag ? '<div style="font-size:10.5px;font-weight:800;color:var(--fanta);margin-bottom:3px">' + escHtml(m.tag) + '</div>' : '';
      msgsHtml += '<div class="msg ' + (m.role === 'user' ? 'user' : 'bot') + '">' + tagHtml + escHtml(m.text) + '</div>';
    }
    var activeLabel = aiChatMode === 'gemini' ? 'Gemini AI' : (aiChatMode === 'gpt-5-2' ? 'GPT-5.2' : (aiChatMode === 'gpt-4o-mini' ? 'ChatGPT GPT-4o Mini' : 'ChatGPT GPT-4o'));
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">🤖 AI Chat · Gemini &amp; ChatGPT</h2>' +
      '<p class="panel-sub">Gemini memakai Google/Firebase AI atau Gemini Key, sedangkan ChatGPT otomatis memakai kredit Kie.ai yang sudah tersimpan (atau OpenAI Key opsional).</p></div>' +
      '<div class="btn-row"><button class="btn" onclick="resetAiChat()">↺ Reset</button><button class="btn" onclick="openView(\'settings\')">🔑 Atur Kunci</button></div></div>' +
      '<div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:8px">' +
      '<div class="chip-row">' + modeChips + '</div>' +
      '<span class="status-pill"><span class="status-dot"></span>' + escHtml(engineBadge) + '</span>' +
      '</div>' +
      '<div class="chat-log" id="chatLog">' + msgsHtml + '</div>' +
      '<div class="form-grid" style="grid-template-columns:1fr auto;align-items:end">' +
      '<textarea class="field-textarea" id="chatInput" style="min-height:60px" placeholder="Tanya ' + escHtml(activeLabel) + ': ide konten, SEO, skrip, kode, atau konsultasi..." onkeydown="if(event.key===\'Enter\'&&!event.shiftKey){event.preventDefault();sendChatMsg();}"></textarea>' +
      '<button class="btn primary" id="chatSendBtn" onclick="sendChatMsg()">Kirim</button>' +
      '</div></div></div>';
    var log = document.getElementById('chatLog');
    if (log) log.scrollTop = log.scrollHeight;
  }

  window.sendChatMsg = async function () {
    var inp = document.getElementById('chatInput');
    var btn = document.getElementById('chatSendBtn');
    var q = (inp ? inp.value : '').trim();
    if (!q) return;
    var usedMode = aiChatMode;
    var modeTag = usedMode === 'gemini' ? '✨ Gemini AI' : (usedMode === 'gpt-5-2' ? '🚀 GPT-5.2' : (usedMode === 'gpt-4o-mini' ? '⚡ GPT-4o Mini' : '🤖 ChatGPT · GPT-4o'));
    chatHistory.push({ role: 'user', text: q });
    inp.value = '';
    renderAiChat(document.getElementById('contentArea'));
    btn = document.getElementById('chatSendBtn');
    if (btn) { btn.disabled = true; btn.textContent = 'Menjawab...'; }
    try {
      var ans = await callChatEngine(chatHistory, usedMode);
      chatHistory.push({ role: 'bot', tag: modeTag, text: ans });
      refreshTopbarCredits(false);
    } catch (err) {
      chatHistory.push({ role: 'bot', tag: modeTag, text: '⚠️ ' + (err && err.message ? err.message : 'Gagal menghubungi AI.') });
    }
    renderAiChat(document.getElementById('contentArea'));
  };

  function renderStructuredTool(area, type) {
    var configs = {
      SEO: { title: '🔍 Asisten SEO YouTube', sub: 'Hasilkan 5 judul viral, teks thumbnail CTR, deskripsi SEO, dan tag.', label: 'Topik / Kata Kunci Video', placeholder: 'Contoh: Cara setting audio murottal jernih untuk pemula', btn: 'Generate Paket SEO' },
      PLAN: { title: '📅 Plan Konten 30 Hari', sub: 'Susun peta konten harian lengkap dengan angle dan hook pembuka.', label: 'Niche & Target Audiens', placeholder: 'Contoh: Tutorial AI & editing video untuk kreator pemula (7 atau 30 hari)', btn: 'Susun Plan Konten' },
      MUSIC: { title: '🎙️ Kampung Music & Lirik', sub: 'Buat prompt AI musik (Suno/Udio), lirik lengkap & naskah voiceover.', label: 'Tema Lagu / Genre / Mood', placeholder: 'Contoh: Pop akustik santai tentang semangat berkarya di kampung halaman', btn: 'Buat Lirik & Prompt' },
      SCRIPT: { title: '✍️ Script & Hook Kilat', sub: 'Buat 3 hook 3 detik pertama, naskah Shorts/Reels, caption & hashtag.', label: 'Topik Video Pendek (Shorts/Reels)', placeholder: 'Contoh: 3 kesalahan fatal thumbnail YouTube yang bikin sepi penonton', btn: 'Buat Naskah & Hook' },
      GAMBARKU: { title: '🖼️ Gambarku AI Studio &amp; Render', sub: 'Buat gambar langsung memakai kredit Kie.ai atau susun prompt visual thumbnail sinematik.', label: 'Deskripsi Visual / Thumbnail', placeholder: 'Contoh: Kreator Indonesia di meja studio modern gelap-emas, ekspresi kagum', btn: 'Buat Prompt Visual' }
    };
    var cfg = configs[type];
    var imgBtnHtml = type === 'GAMBARKU'
      ? '<button class="btn fanta" id="runImageRenderBtn" onclick="runGambarkuRender()">🎨 Render Gambar (Kie.ai)</button>'
      : '';
    var imgPreviewHtml = type === 'GAMBARKU'
      ? '<div id="toolImagePreview" style="margin-top:8px"></div>'
      : '';
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">' + cfg.title + '</h2><p class="panel-sub">' + cfg.sub + '</p></div></div>' +
      '<div><label class="field-label">' + cfg.label + '</label>' +
      '<textarea class="field-textarea" id="toolTopicInput" placeholder="' + escHtml(cfg.placeholder) + '"></textarea></div>' +
      '<div class="btn-row">' +
      imgBtnHtml +
      '<button class="btn primary" id="runToolBtn" onclick="runStructuredAi(\'' + type + '\')">⚡ ' + cfg.btn + '</button>' +
      '<button class="btn" onclick="copyText(document.getElementById(\'toolOutput\').textContent, \'Hasil\')">📋 Salin</button>' +
      '<button class="btn" onclick="saveCurrentToolOutput(\'' + escHtml(cfg.title) + '\')">🔖 Simpan ke Gudang</button>' +
      '</div>' +
      imgPreviewHtml +
      '<div class="output-box" id="toolOutput">Hasil generasi AI akan tampil di sini...</div>' +
      '</div></div>';
  }

  window.runGambarkuRender = async function () {
    var topic = (document.getElementById('toolTopicInput').value || '').trim();
    if (!topic) { showToast('Isi deskripsi gambar terlebih dahulu'); return; }
    var kieKeys = getKieCandidates();
    var out = document.getElementById('toolOutput');
    var preview = document.getElementById('toolImagePreview');
    var btn = document.getElementById('runImageRenderBtn');
    if (!kieKeys.length) {
      out.textContent = '⚠️ Belum ada API Key Kie.ai. Tambahkan di menu Pengaturan Kunci agar dapat merender gambar dengan kredit Kie.ai.';
      return;
    }
    btn.disabled = true;
    if (preview) preview.innerHTML = '';
    out.textContent = '🎨 Mengirim tugas render gambar ke Kie.ai...';
    try {
      var base = (getBaseUrls().kieBaseUrl || 'https://api.kie.ai').replace(/\/+$/, '');
      var models = ['google/nano-banana', 'flux-2/pro-text-to-image'];
      var taskId = '';
      var activeKey = kieKeys[0];
      var lastErr = 'Gagal membuat tugas gambar.';
      outer: for (var k = 0; k < kieKeys.length; k++) {
        activeKey = kieKeys[k];
        for (var m = 0; m < models.length; m++) {
          try {
            var resp = await webFetchWithCors(base + '/api/v1/jobs/createTask', {
              method: 'POST',
              headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + activeKey },
              body: JSON.stringify({ model: models[m], input: { prompt: topic, aspect_ratio: '16:9' } })
            });
            var d = await resp.json();
            var id = d && d.data && (d.data.taskId || d.data.id);
            if (id) { taskId = id; break outer; }
            lastErr = (d && (d.msg || (d.error && d.error.message))) || lastErr;
          } catch (e) { lastErr = e && e.message ? e.message : lastErr; }
        }
      }
      if (!taskId) throw new Error(lastErr);
      out.textContent = '⏳ Gambar sedang dirender (Task: ' + taskId + ')...';
      var imageUrl = '';
      for (var p = 0; p < 24; p++) {
        await new Promise(function (r) { setTimeout(r, 2500); });
        var stResp = await webFetchWithCors(base + '/api/v1/jobs/recordInfo?taskId=' + encodeURIComponent(taskId), {
          headers: { 'Authorization': 'Bearer ' + activeKey }
        });
        var stData = await stResp.json();
        var dataObj = stData && stData.data ? stData.data : stData;
        var st = String((dataObj && (dataObj.state || dataObj.status)) || '').toLowerCase();
        var rawJson = dataObj && dataObj.resultJson;
        if (typeof rawJson === 'string' && rawJson.indexOf('{') !== -1) {
          try {
            var parsed = JSON.parse(rawJson);
            if (parsed.resultUrls && parsed.resultUrls[0]) imageUrl = parsed.resultUrls[0];
          } catch (e) {}
        }
        if (!imageUrl && dataObj && dataObj.resultUrls && dataObj.resultUrls[0]) imageUrl = dataObj.resultUrls[0];
        if (!imageUrl && dataObj && dataObj.url) imageUrl = dataObj.url;
        if (imageUrl) break;
        if (st === 'fail' || st === 'failed' || st === 'error') throw new Error((dataObj && dataObj.failMsg) || 'Render gambar gagal.');
      }
      if (!imageUrl) throw new Error('Waktu tunggu habis. Silakan cek riwayat tugas Kie.ai (' + taskId + ').');
      if (preview) {
        preview.innerHTML = '<div style="padding:10px;border:1px solid var(--border-fanta);border-radius:12px;background:var(--bg-input);text-align:center">' +
          '<img src="' + escHtml(imageUrl) + '" alt="Hasil Gambarku AI" style="max-width:100%;border-radius:10px;display:block;margin:0 auto 8px" />' +
          '<a class="btn primary" href="' + escHtml(imageUrl) + '" target="_blank" rel="noopener">⬇ Buka / Simpan Gambar</a></div>';
      }
      out.textContent = '✅ Gambar berhasil dirender via kredit Kie.ai!\nURL: ' + imageUrl;
      refreshTopbarCredits(false);
    } catch (err) {
      out.textContent = '⚠️ ' + (err && err.message ? err.message : 'Gagal merender gambar.');
    } finally {
      btn.disabled = false;
    }
  };

  window.runStructuredAi = async function (type) {
    var topic = (document.getElementById('toolTopicInput').value || '').trim();
    if (!topic) { showToast('Isi topik terlebih dahulu'); return; }
    var btn = document.getElementById('runToolBtn');
    var out = document.getElementById('toolOutput');
    btn.disabled = true;
    out.textContent = '⏳ Memproses dengan AI Studio...';
    var promptMap = {
      SEO: 'Buatkan paket SEO YouTube lengkap dalam Bahasa Indonesia untuk topik: "' + topic + '". Sertakan: 1) 5 Judul Viral CTR tinggi, 2) Teks Thumbnail 2-4 kata, 3) Deskripsi SEO terstruktur, 4) 15 Tag YouTube relevan.',
      PLAN: 'Buatkan rencana konten kreator terstruktur untuk topik/niche: "' + topic + '". Cantumkan Hari ke-N, Judul/Topik, Tipe Konten, Hook 3 detik, Angle, dan Call to Action.',
      MUSIC: 'Buatkan konsep lagu & audio untuk tema: "' + topic + '". Sertakan: Judul Lagu, Tempo & Mood, Style Prompt bahasa Inggris untuk Suno/Udio, Lirik lengkap ([Verse], [Chorus], [Bridge]), dan Naskah Voiceover pembuka.',
      SCRIPT: 'Buatkan naskah video pendek (Shorts/Reels/TikTok) untuk topik: "' + topic + '". Sertakan: 3 opsi Hook 3 detik pertama, Naskah lengkap Pembuka-Isi-Penutup, Caption, dan 10 Hashtag.',
      GAMBARKU: 'Buatkan 3 variasi prompt gambar AI detail (bahasa Inggris untuk kualitas render maksimal) + arahan komposisi teks thumbnail bahasa Indonesia untuk konsep: "' + topic + '".'
    };
    try {
      var res = await callStudioAi(promptMap[type], 'Kamu adalah asisten kreator digital Lemari Kangbas (kangbas.my.id).');
      out.textContent = res;
    } catch (err) {
      out.textContent = '⚠️ ' + (err && err.message ? err.message : 'Gagal memproses AI.');
    } finally {
      btn.disabled = false;
    }
  };

  window.saveCurrentToolOutput = function (toolLabel) {
    var topic = (document.getElementById('toolTopicInput') && document.getElementById('toolTopicInput').value || '').trim();
    var body = (document.getElementById('toolOutput') && document.getElementById('toolOutput').textContent || '').trim();
    if (!body || body.indexOf('Hasil generasi AI') === 0) { showToast('Belum ada hasil untuk disimpan'); return; }
    saveVaultItem(toolLabel, topic || toolLabel, body);
  };

  function renderVideoGen(area) {
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">📹 Video Generator Cepat (Kie.ai)</h2><p class="panel-sub">Buat video AI dengan API Key Kie.ai yang tersimpan di Pengaturan Kunci. Untuk animasi foto 28 efek, buka kartu Animasi Foto.</p></div>' +
      '<button class="btn" onclick="openView(\'mod:video\')">🎬 Buka Text to Video</button></div>' +
      '<div class="form-grid">' +
      '<div><label class="field-label">Model Video</label><select class="field-select" id="vgModel">' +
      '<option value="veo3_fast">Veo 3.1 Fast</option>' +
      '<option value="kling/v2-1-master-text-to-video">Kling Video</option>' +
      '<option value="wan/2-2-a14b-text-to-video-turbo">Wan Turbo</option>' +
      '<option value="bytedance/seedance-1-5-pro">Seedance Pro</option>' +
      '</select></div>' +
      '<div><label class="field-label">Rasio Layar</label><select class="field-select" id="vgRatio">' +
      '<option value="16:9">16:9 (YouTube)</option>' +
      '<option value="9:16">9:16 (Shorts / Reels)</option>' +
      '</select></div></div>' +
      '<div><label class="field-label">Prompt Video</label>' +
      '<textarea class="field-textarea" id="vgPrompt" placeholder="Contoh: Cinematic drone shot of lush green Indonesian rice terraces at golden sunrise, smooth camera motion, 4k"></textarea></div>' +
      '<div class="btn-row">' +
      '<button class="btn primary" id="vgRunBtn" onclick="runQuickVideoGen()">🚀 Generate Video</button>' +
      '<button class="btn" onclick="openView(\'settings\')">🔑 Cek Kunci Kie.ai</button>' +
      '</div>' +
      '<div class="output-box" id="vgStatus">Siap membuat video. Pastikan minimal 1 API Key Kie.ai tersimpan.</div>' +
      '</div></div>';
  }

  window.runQuickVideoGen = async function () {
    var key = pickKieKey();
    var out = document.getElementById('vgStatus');
    var prompt = (document.getElementById('vgPrompt').value || '').trim();
    var model = document.getElementById('vgModel').value;
    var ratio = document.getElementById('vgRatio').value;
    if (!key) { out.textContent = '⚠️ Belum ada API Key Kie.ai. Tambahkan di menu Pengaturan Kunci.'; return; }
    if (!prompt) { showToast('Isi prompt video terlebih dahulu'); return; }
    var btn = document.getElementById('vgRunBtn');
    btn.disabled = true;
    out.textContent = '⏳ Mengirim tugas ke Kie.ai (' + model + ')...';
    try {
      var base = (getBaseUrls().kieBaseUrl || 'https://api.kie.ai').replace(/\/+$/, '');
      var isVeo = model.indexOf('veo') === 0;
      var endpoint = isVeo ? base + '/api/v1/veo/generate' : base + '/api/v1/jobs/createTask';
      var body = isVeo
        ? { prompt: prompt, model: model, aspectRatio: ratio }
        : { model: model, input: { prompt: prompt, aspect_ratio: ratio } };
      var resp = await webFetchWithCors(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'Authorization': 'Bearer ' + key },
        body: JSON.stringify(body)
      });
      var data = await resp.json();
      var taskId = data && data.data && (data.data.taskId || data.data.id);
      if (!taskId) throw new Error((data && data.msg) || 'Task ID tidak diterima dari Kie.ai.');
      out.textContent = '✅ Tugas video dibuat!\nTask ID: ' + taskId + '\nStatus: Sedang diproses di server Kie.ai. Cek riwayat di studio Text to Video atau tunggu beberapa saat.';
    } catch (err) {
      out.textContent = '⚠️ ' + (err && err.message ? err.message : 'Gagal membuat tugas video.');
    } finally {
      btn.disabled = false;
    }
  };

  function renderCalculator(area) {
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">🧮 Kalkulator Cuan &amp; Monetisasi YouTube</h2><p class="panel-sub">Simulasi estimasi pendapatan AdSense (RPM) dan target 4.000 jam tayang secara instan.</p></div></div>' +
      '<div class="form-grid">' +
      '<div><label class="field-label">Estimasi Views / Bulan</label><input class="field-input" type="number" id="calcViews" value="100000" oninput="recalcCuan()" /></div>' +
      '<div><label class="field-label">RPM (Rp per 1.000 views)</label><input class="field-input" type="number" id="calcRpm" value="12000" oninput="recalcCuan()" /></div>' +
      '<div><label class="field-label">Rata-rata Durasi Tonton (menit)</label><input class="field-input" type="number" id="calcAvgMin" value="3.5" step="0.5" oninput="recalcCuan()" /></div>' +
      '</div>' +
      '<div class="output-box" id="calcResult"></div>' +
      '</div></div>';
    recalcCuan();
  }

  window.recalcCuan = function () {
    var views = Number(document.getElementById('calcViews').value || 0);
    var rpm = Number(document.getElementById('calcRpm').value || 0);
    var avgMin = Number(document.getElementById('calcAvgMin').value || 0);
    var estMonthly = (views / 1000) * rpm;
    var watchHours = (views * avgMin) / 60;
    var pct = Math.min(100, Math.round((watchHours / 4000) * 100));
    var fmtRp = new Intl.NumberFormat('id-ID').format(Math.round(estMonthly));
    var fmtHours = new Intl.NumberFormat('id-ID').format(Math.round(watchHours));
    document.getElementById('calcResult').textContent =
      '💰 Estimasi Penghasilan Bulanan: Rp ' + fmtRp + '\n' +
      '⏱️ Total Jam Tayang Terkumpul: ' + fmtHours + ' jam (' + pct + '% dari syarat 4.000 jam YPP)\n' +
      '📈 Estimasi Penghasilan Tahunan: Rp ' + new Intl.NumberFormat('id-ID').format(Math.round(estMonthly * 12));
  };

  var teleTimer = null;
  function renderTeleprompter(area) {
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">📜 Teleprompter YT &amp; Cek Panjang Judul</h2><p class="panel-sub">Tempel naskah untuk dibaca otomatis dan uji keterbacaan judul YouTube (ideal ≤ 60 karakter).</p></div></div>' +
      '<div><label class="field-label">Cek Judul YouTube</label><input class="field-input" id="seoTitleCheck" placeholder="Ketik judul video YouTube Anda..." oninput="updateTitleScore()" />' +
      '<div id="seoTitleFeedback" style="font-size:12px;margin-top:5px;color:var(--text-muted)">0 / 60 karakter (Ideal: 45–60 karakter)</div></div>' +
      '<div><label class="field-label">Naskah Teleprompter</label><textarea class="field-textarea" id="teleInput" oninput="syncTeleStage()">Halo sobat kreator Lemari Kangbas! Hari ini kita akan membahas strategi membuat konten yang konsisten, tajam di 3 detik pertama, dan menarik penonton baru secara organik.</textarea></div>' +
      '<div class="btn-row">' +
      '<button class="btn primary" id="telePlayBtn" onclick="toggleTelePlay()">▶ Mulai Gulir</button>' +
      '<button class="btn" onclick="document.getElementById(\'teleStage\').scrollTop=0">↺ Ulang</button>' +
      '<button class="btn" onclick="document.getElementById(\'teleStage\').classList.toggle(\'mirrored\')">🪞 Cermin</button>' +
      '<label style="font-size:12px;color:var(--text-muted)">Kecepatan: <input type="range" id="teleSpeed" min="1" max="8" value="2" /></label>' +
      '</div>' +
      '<div class="tele-stage" id="teleStage" style="font-size:22px;"></div>' +
      '</div></div>';
    syncTeleStage();
  }

  window.updateTitleScore = function () {
    var val = (document.getElementById('seoTitleCheck').value || '').trim();
    var el = document.getElementById('seoTitleFeedback');
    var len = val.length;
    if (len === 0) el.textContent = '0 / 60 karakter (Ideal: 45–60 karakter)';
    else if (len <= 60) el.textContent = '✅ ' + len + ' karakter — Aman, tidak terpotong di layar HP!';
    else el.textContent = '⚠️ ' + len + ' karakter — Terlalu panjang, berisiko terpotong di hasil pencarian.';
  };
  window.syncTeleStage = function () {
    var stage = document.getElementById('teleStage');
    var inp = document.getElementById('teleInput');
    if (stage && inp) stage.textContent = inp.value;
  };
  window.toggleTelePlay = function () {
    var btn = document.getElementById('telePlayBtn');
    var stage = document.getElementById('teleStage');
    if (teleTimer) {
      clearInterval(teleTimer);
      teleTimer = null;
      if (btn) btn.textContent = '▶ Mulai Gulir';
      return;
    }
    if (btn) btn.textContent = '⏸ Jeda';
    teleTimer = setInterval(function () {
      var spd = Number((document.getElementById('teleSpeed') && document.getElementById('teleSpeed').value) || 2);
      if (stage) stage.scrollTop += spd;
    }, 45);
  };

  function renderVault(area) {
    var items = getVaultItems();
    var listHtml = '';
    for (var i = 0; i < items.length; i++) {
      var it = items[i];
      listHtml += '<div class="panel" style="padding:13px">' +
        '<div class="panel-header"><div><strong>' + escHtml(it.title) + '</strong><div class="panel-sub">' + escHtml(it.tool) + ' · ' + escHtml(it.createdAt) + '</div></div>' +
        '<div class="btn-row">' +
        '<button class="btn" onclick="copyVaultItem(\'' + it.id + '\')">📋 Salin</button>' +
        '<button class="btn danger" onclick="deleteVaultItem(\'' + it.id + '\')">🗑 Hapus</button>' +
        '</div></div>' +
        '<div class="output-box" style="max-height:180px">' + escHtml(it.body) + '</div>' +
        '</div>';
    }
    if (!listHtml) listHtml = '<div class="panel"><p style="margin:0;color:var(--text-muted)">Gudang Konten masih kosong. Simpan hasil dari alat AI atau buat catatan baru di atas.</p></div>';
    area.innerHTML = '<div class="container"><div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">🔖 Gudang Konten (Web Vault)</h2><p class="panel-sub">Arsip ide, lirik, riset SEO &amp; skrip tersimpan lokal di browser.</p></div>' +
      '<button class="btn" onclick="exportVaultJson()">⬇ Ekspor JSON</button></div>' +
      '<div class="form-grid">' +
      '<input class="field-input" id="vaultNewTitle" placeholder="Judul catatan..." />' +
      '<button class="btn primary" onclick="addManualVaultNote()">+ Simpan Catatan</button>' +
      '</div>' +
      '<textarea class="field-textarea" id="vaultNewBody" placeholder="Tulis ide konten, skrip, atau catatan riset di sini..."></textarea>' +
      '</div>' + listHtml + '</div>';
  }

  window.addManualVaultNote = function () {
    var t = (document.getElementById('vaultNewTitle').value || '').trim();
    var b = (document.getElementById('vaultNewBody').value || '').trim();
    if (!b) { showToast('Isi catatan tidak boleh kosong'); return; }
    saveVaultItem('Catatan Manual', t || 'Ide Konten', b);
    renderVault(document.getElementById('contentArea'));
  };
  window.copyVaultItem = function (id) {
    var items = getVaultItems();
    for (var i = 0; i < items.length; i++) {
      if (items[i].id === id) { copyText(items[i].body, items[i].title); return; }
    }
  };
  window.deleteVaultItem = function (id) {
    var items = getVaultItems().filter(function (x) { return x.id !== id; });
    try { localStorage.setItem('kangbas_web_vault_v1', JSON.stringify(items)); } catch (e) {}
    renderVault(document.getElementById('contentArea'));
  };
  window.exportVaultJson = function () {
    var blob = new Blob([JSON.stringify(getVaultItems(), null, 2)], { type: 'application/json' });
    var a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'kangbas_gudang_konten.json';
    a.click();
  };

  function renderAcademy(area) {
    var html = '';
    for (var i = 0; i < ACADEMY_GUIDES.length; i++) {
      var g = ACADEMY_GUIDES[i];
      var pts = '';
      for (var p = 0; p < g.points.length; p++) pts += '<li style="margin-bottom:5px">' + escHtml(g.points[p]) + '</li>';
      html += '<div class="panel">' +
        '<div class="panel-header"><div><span class="tool-card-badge">' + escHtml(g.cat) + '</span><h3 class="panel-title" style="margin-top:6px">' + escHtml(g.title) + '</h3></div>' +
        '<button class="btn primary" onclick="openView(\'' + g.tool + '\')">Buka Alat →</button></div>' +
        '<ul style="margin:0;padding-left:18px;color:var(--text-muted);font-size:13px;line-height:1.5">' + pts + '</ul>' +
        '</div>';
    }
    area.innerHTML = '<div class="container"><div class="panel"><h2 class="panel-title">🎓 Akademi Kreator Digital kangbas.my.id</h2><p class="panel-sub">Materi terkurasi untuk membangun channel YouTube, video pendek, dan konten audio dari nol.</p></div>' + html + '</div>';
  }

  var webKeyProviderChoice = 'auto';
  window.setWebKeyProviderChoice = function (prov) {
    webKeyProviderChoice = prov || 'auto';
    renderSettings(document.getElementById('contentArea'));
  };

  var COPY_ICON_SVG = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path></svg>';

  function renderSettings(area) {
    var records = normalizeKeyRecords();
    var gem = getGeminiKey();
    var openAi = getOpenAiKey();
    var bases = getBaseUrls();
    var summary = getCachedCreditSummary();
    var keysList = '';
    for (var i = 0; i < records.length; i++) {
      var r = records[i];
      var k = r.key;
      var masked = k.length > 10 ? (k.slice(0, 5) + '••••' + k.slice(-4)) : k;
      var pLabel = getWebProviderMeta(r.provider).badge;
      var credStr = typeof r.credits === 'number'
        ? (' · ' + formatCreditsNum(r.credits) + ' kredit')
        : (r.statusNote ? (' · ' + r.statusNote) : '');
      keysList += '<div style="display:flex;align-items:center;justify-content:space-between;gap:8px;padding:8px 10px;border:1px solid var(--border);border-radius:10px;background:var(--bg-input)">' +
        '<span style="font-family:monospace;font-size:12px;overflow:hidden;text-overflow:ellipsis">#' + (i + 1) + ' [<b style="color:#ffb300">' + escHtml(pLabel) + '</b>] ' + escHtml(masked) + '<span style="color:var(--fanta)">' + escHtml(credStr) + '</span></span>' +
        '<div style="display:flex;align-items:center;gap:6px;flex-shrink:0">' +
        '<button type="button" class="btn" style="padding:6px 9px;font-size:11.5px;display:inline-flex;align-items:center;justify-content:center" title="Salin kunci" aria-label="Salin kunci" onclick="copyWebKey(' + i + ')">' + COPY_ICON_SVG + '</button>' +
        '<button type="button" class="btn danger" style="padding:6px 10px;font-size:11.5px" onclick="removeWebKey(' + i + ')">Hapus</button></div></div>';
    }
    if (!keysList) keysList = '<p style="margin:0;color:var(--text-muted);font-size:12.5px">Belum ada kunci tersimpan.</p>';

    var totalStr = typeof summary.combined === 'number' ? (formatCreditsNum(summary.combined) + ' kredit') : (summary.activeKeyCount > 0 ? summary.activeKeyCount + ' kunci aktif' : '0 kredit');
    var brkHtml = buildProviderBreakdownHtml(summary);

    var provOpts = [{ id: 'auto', label: 'Otomatis' }];
    for (var poIdx = 0; poIdx < WEB_PROVIDER_LIST.length; poIdx++) {
      provOpts.push({ id: WEB_PROVIDER_LIST[poIdx].id, label: WEB_PROVIDER_LIST[poIdx].label });
    }
    var provChipsHtml = '';
    for (var pIdx = 0; pIdx < provOpts.length; pIdx++) {
      var po = provOpts[pIdx];
      provChipsHtml += '<button type="button" class="filter-chip ' + (webKeyProviderChoice === po.id ? 'active' : '') + '" onclick="setWebKeyProviderChoice(\'' + po.id + '\')">' + escHtml(po.label) + '</button>';
    }

    area.innerHTML = '<div class="container">' +
      '<div class="panel">' +
      '<div class="panel-header"><div><h2 class="panel-title">🔑 Pengaturan Kunci · Semua Provider AI</h2>' +
      '<p class="panel-sub">Mendukung Kie.ai, Suno API, fal.ai, Replicate, AI/ML API, Runway, MusicAPI.ai, PiAPI, ElevenLabs, Gemini &amp; OpenAI. Kolom kredit menjumlahkan saldo seluruh API key aktif secara otomatis.</p></div>' +
      '<button type="button" class="btn primary" id="settingsCheckCreditBtn" onclick="refreshTopbarCredits(true)">↻ Cek Saldo Semua</button></div>' +
      '<div id="settingsCreditSummaryBox" style="padding:10px 12px;border-radius:12px;border:1px solid rgba(255,179,0,0.55);background:rgba(255,179,0,0.08);font-size:12.5px"><div><b>Kolom Kredit (Total Semua API Key)</b>: <span style="color:#ffb300;font-weight:800;font-size:14px">' + totalStr + '</span></div>' + (brkHtml ? '<div style="margin-top:6px;display:flex;flex-wrap:wrap;gap:5px">' + brkHtml + '</div>' : '') + '</div>' +
      '<div><div class="field-label" style="color:#ffb300">🔗 Buat Kunci Baru Provider (Ketuk untuk Membuka):</div>' +
      '<div class="amber-link-row">' +
      '<a class="amber-chip" href="https://kie.ai/api-key" target="_blank" rel="noopener">🔑 Kie.ai ↗</a>' +
      '<a class="amber-chip" href="https://sunoapi.org" target="_blank" rel="noopener">🎵 Suno API ↗</a>' +
      '<a class="amber-chip" href="https://fal.ai/dashboard/keys" target="_blank" rel="noopener">⚡ fal.ai ↗</a>' +
      '<a class="amber-chip" href="https://replicate.com/account/api-tokens" target="_blank" rel="noopener">🔁 Replicate ↗</a>' +
      '<a class="amber-chip" href="https://aimlapi.com/app/keys" target="_blank" rel="noopener">🧠 AI/ML API ↗</a>' +
      '<a class="amber-chip" href="https://dev.runwayml.com" target="_blank" rel="noopener">🎬 Runway API ↗</a>' +
      '<a class="amber-chip" href="https://musicapi.ai" target="_blank" rel="noopener">🎶 MusicAPI.ai ↗</a>' +
      '<a class="amber-chip" href="https://piapi.ai/workspace" target="_blank" rel="noopener">🌀 PiAPI ↗</a>' +
      '<a class="amber-chip" href="https://elevenlabs.io/app/settings/api-keys" target="_blank" rel="noopener">🎙️ ElevenLabs ↗</a>' +
      '<a class="amber-chip" href="https://aistudio.google.com/apikey" target="_blank" rel="noopener">✨ Gemini API ↗</a>' +
      '<a class="amber-chip" href="https://platform.openai.com/api-keys" target="_blank" rel="noopener">🤖 OpenAI / ChatGPT ↗</a>' +
      '<a class="amber-chip" href="https://console.cloud.google.com/apis/credentials" target="_blank" rel="noopener">🎯 YouTube Data API ↗</a>' +
      '<a class="amber-chip" href="https://dash.cloudflare.com/profile/api-tokens" target="_blank" rel="noopener">☁️ Cloudflare Token (Web/Email) ↗</a>' +
      '</div></div>' +
      '<div><div class="field-label">Pilih Provider Kunci (atau Otomatis)</div><div class="chip-row" style="margin-top:4px">' + provChipsHtml + '</div></div>' +
      '<div><label class="field-label">Tempel 1 atau Banyak API Key (semua provider video, musik, suara, Gemini AIza..., OpenAI sk-...)</label>' +
      '<textarea class="field-textarea" id="webKeysBulkInput" placeholder="Tempel satu atau banyak API key (misal: fal:..., replicate: r8_..., elevenlabs: sk_..., runway: key_..., kie/suno/aiml/musicapi/piapi)..."></textarea></div>' +
      '<div class="btn-row">' +
      '<button type="button" class="btn primary" onclick="saveWebKeysBulk()">+ Simpan &amp; Cek Saldo</button>' +
      '<button type="button" class="btn" style="display:inline-flex;align-items:center;gap:5px" onclick="copyAllWebKeys()">' + COPY_ICON_SVG + ' Salin Semua</button>' +
      '<button type="button" class="btn danger" onclick="clearWebKeys()">Hapus Semua</button>' +
      '</div>' +
      '<div style="display:flex;flex-direction:column;gap:6px">' + keysList + '</div>' +
      '</div>' +
      '<div class="panel">' +
      '<h3 class="panel-title">✨ Kunci Gemini, OpenAI (ChatGPT) &amp; Endpoint Studio</h3>' +
      '<p class="panel-sub">Mode ChatGPT otomatis berjalan dengan kredit Kie.ai bila OpenAI API Key dikosongkan. Token Cloudflare hanya untuk deploy web &amp; Worker Email (bukan video/musik).</p>' +
      '<div class="form-grid">' +
      '<div><label class="field-label">Gemini API Key · <a class="amber-link" href="https://aistudio.google.com/apikey" target="_blank" rel="noopener">Buat Kunci Gemini ↗</a></label><input class="field-input" type="password" id="webGemInput" value="' + escHtml(gem) + '" placeholder="AIza..." /></div>' +
      '<div><label class="field-label">OpenAI Key Opsional · <a class="amber-link" href="https://platform.openai.com/api-keys" target="_blank" rel="noopener">Buat Kunci OpenAI ↗</a></label><input class="field-input" type="password" id="webOpenAiInput" value="' + escHtml(openAi) + '" placeholder="sk-... (kosongkan untuk otomatis via Kie.ai)" /></div>' +
      '<div><label class="field-label">Base URL Kie.ai</label><input class="field-input" id="webKieBase" value="' + escHtml(bases.kieBaseUrl || 'https://api.kie.ai') + '" /></div>' +
      '<div><label class="field-label">Base URL Suno API</label><input class="field-input" id="webSunoBase" value="' + escHtml(bases.sunoBaseUrl || 'https://api.sunoapi.org') + '" /></div>' +
      '</div>' +
      '<details style="margin-top:8px"><summary style="cursor:pointer;font-size:12.5px;color:#ffb300;font-weight:700">Endpoint Base URL Provider Tambahan (fal.ai, Replicate, AI/ML, Runway, MusicAPI, PiAPI, ElevenLabs)</summary>' +
      '<div class="form-grid" style="margin-top:8px">' +
      '<div><label class="field-label">Base URL fal.ai</label><input class="field-input" id="webFalBase" value="' + escHtml(bases.falBaseUrl || 'https://api.fal.ai') + '" /></div>' +
      '<div><label class="field-label">Base URL Replicate</label><input class="field-input" id="webReplicateBase" value="' + escHtml(bases.replicateBaseUrl || 'https://api.replicate.com') + '" /></div>' +
      '<div><label class="field-label">Base URL AI/ML API</label><input class="field-input" id="webAimlBase" value="' + escHtml(bases.aimlBaseUrl || 'https://api.aimlapi.com') + '" /></div>' +
      '<div><label class="field-label">Base URL Runway</label><input class="field-input" id="webRunwayBase" value="' + escHtml(bases.runwayBaseUrl || 'https://api.dev.runwayml.com') + '" /></div>' +
      '<div><label class="field-label">Base URL MusicAPI.ai</label><input class="field-input" id="webMusicApiBase" value="' + escHtml(bases.musicApiBaseUrl || 'https://api.musicapi.ai') + '" /></div>' +
      '<div><label class="field-label">Base URL PiAPI</label><input class="field-input" id="webPiApiBase" value="' + escHtml(bases.piApiBaseUrl || 'https://api.piapi.ai') + '" /></div>' +
      '<div><label class="field-label">Base URL ElevenLabs</label><input class="field-input" id="webElevenBase" value="' + escHtml(bases.elevenLabsBaseUrl || 'https://api.elevenlabs.io') + '" /></div>' +
      '</div></details>' +
      '<div class="btn-row">' +
      '<button class="btn primary" onclick="saveWebEndpoints()">Simpan Pengaturan</button>' +
      '<button class="btn" onclick="openThemeModal()">🎨 Pilih Tema Bergambar</button>' +
      '</div>' +
      '</div></div>';
  }

  window.saveWebKeysBulk = function () {
    var raw = (document.getElementById('webKeysBulkInput').value || '').trim();
    if (!raw) { showToast('Tempel minimal 1 API key'); return; }
    var lines = raw.split(/\r?\n/);
    var records = normalizeKeyRecords();
    var existing = Object.create(null);
    for (var r = 0; r < records.length; r++) existing[records[r].key] = true;
    var added = 0;
    for (var l = 0; l < lines.length; l++) {
      var line = String(lines[l] || '').trim();
      if (!line || line.charAt(0) === '#') continue;
      var lineHint = detectWebLineHint(line);
      var cleaned = line
        .replace(/^\s*\d+[\.\)\-:]\s+/, '')
        .replace(/^\s*[-*•]+\s+/, '')
        .replace(/^\s*\[[^\]]+\]\s*/, '')
        .replace(/\bbearer\s+/gi, ' ')
        .replace(/^\s*(?:api[_-]?key|token|key|kie|suno|fal|replicate|aiml|runway|musicapi|piapi|elevenlabs)\s*[:=]\s*/i, ' ');
      var tokens = cleaned.split(/[\s,;|{}\[\]()"`']+/).map(function (t) { return t.trim(); }).filter(function (t) {
        return t.length >= 12 && !/^https?:/i.test(t) && t.indexOf('://') === -1 && !/^\d+$/.test(t);
      });
      for (var i = 0; i < tokens.length; i++) {
        var tk = tokens[i];
        if (tk.indexOf('AIza') === 0 || tk.indexOf('AQ.') === 0) {
          try { localStorage.setItem('kangbas_gemini_api_key_v1', tk); } catch (e) {}
          added++;
        } else if (tk.indexOf('sk-') === 0 && tk.indexOf('sk-ant-') !== 0 && webKeyProviderChoice !== 'aiml_api') {
          try { localStorage.setItem('kangbas_openai_api_key_v1', tk); } catch (e) {}
          added++;
        } else if (!existing[tk]) {
          existing[tk] = true;
          var prov = inferWebProviderFromKey(tk) || lineHint || webKeyProviderChoice || 'auto';
          records.unshift({ key: tk, provider: normalizeWebProviderId(prov), status: 'ready', credits: null, statusNote: '' });
          added++;
        }
      }
    }
    persistKeyRecords(records);
    showToast(added + ' kunci tersimpan');
    renderSettings(document.getElementById('contentArea'));
    refreshTopbarCredits(true);
  };

  window.copyWebKey = function (idx) {
    var records = normalizeKeyRecords();
    var rec = records[idx];
    if (!rec || !rec.key) return;
    copyText(rec.key, 'API Key #' + (idx + 1));
  };

  window.copyAllWebKeys = function () {
    var records = normalizeKeyRecords();
    if (!records.length) { showToast('Belum ada kunci tersimpan.'); return; }
    var all = records.map(function (r) { return r.key; }).join('\n');
    copyText(all, records.length + ' API Key');
  };

  window.removeWebKey = function (idx) {
    var records = normalizeKeyRecords();
    records.splice(idx, 1);
    persistKeyRecords(records);
    renderSettings(document.getElementById('contentArea'));
  };

  window.clearWebKeys = function () {
    persistKeyRecords([]);
    renderSettings(document.getElementById('contentArea'));
  };

  window.saveWebEndpoints = function () {
    var gem = (document.getElementById('webGemInput').value || '').trim();
    var oaiEl = document.getElementById('webOpenAiInput');
    var oai = oaiEl ? (oaiEl.value || '').trim() : '';
    var bases = getBaseUrls();
    function readBase(elId, fallbackVal) {
      var el = document.getElementById(elId);
      return el ? ((el.value || fallbackVal).trim().replace(/\/+$/, '')) : fallbackVal;
    }
    bases.kieBaseUrl = readBase('webKieBase', 'https://api.kie.ai');
    bases.sunoBaseUrl = readBase('webSunoBase', 'https://api.sunoapi.org');
    bases.falBaseUrl = readBase('webFalBase', 'https://api.fal.ai');
    bases.replicateBaseUrl = readBase('webReplicateBase', 'https://api.replicate.com');
    bases.aimlBaseUrl = readBase('webAimlBase', 'https://api.aimlapi.com');
    bases.runwayBaseUrl = readBase('webRunwayBase', 'https://api.dev.runwayml.com');
    bases.musicApiBaseUrl = readBase('webMusicApiBase', 'https://api.musicapi.ai');
    bases.piApiBaseUrl = readBase('webPiApiBase', 'https://api.piapi.ai');
    bases.elevenLabsBaseUrl = readBase('webElevenBase', 'https://api.elevenlabs.io');
    try {
      if (gem) localStorage.setItem('kangbas_gemini_api_key_v1', gem);
      else localStorage.removeItem('kangbas_gemini_api_key_v1');
      if (oai) localStorage.setItem('kangbas_openai_api_key_v1', oai);
      else localStorage.removeItem('kangbas_openai_api_key_v1');
      localStorage.setItem('nk_provider_base_urls_v1', JSON.stringify(bases));
    } catch (e) {}
    showToast('Pengaturan Kunci tersimpan');
    refreshTopbarCredits(false);
  };

  applyTheme(getSavedTheme());
  initVisitorDetection();
  openView('home');
  refreshTopbarCredits(false);
  document.addEventListener('visibilitychange', function () {
    if (!document.hidden) refreshTopbarCreditsIfStale();
  });
  openWelcomeModal();
})();
</script>
</body>
</html>
""".trimIndent()
    }

    private fun jsonString(value: String): String {
        val escaped = value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
        return "\"$escaped\""
    }
}
