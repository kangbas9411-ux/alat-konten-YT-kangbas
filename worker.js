function corsHeaders(extra) {
  const h = new Headers(extra || {});
  h.set('Access-Control-Allow-Origin', '*');
  h.set('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  h.set(
    'Access-Control-Allow-Headers',
    'Content-Type, Authorization, X-API-Key, X-Runway-Version, xi-api-key, x-goog-api-key, Accept, Range'
  );
  h.set('Access-Control-Expose-Headers', 'Content-Length, Content-Range, Accept-Ranges, Content-Type');
  return h;
}

function isAllowedPublicTarget(rawUrl) {
  try {
    const u = new URL(rawUrl);
    if (u.protocol !== 'https:' && u.protocol !== 'http:') return null;
    const host = (u.hostname || '').toLowerCase();
    if (!host || host === 'localhost' || host === '0.0.0.0' || host === '::1' || host === '[::1]') {
      return null;
    }
    if (/^(127\.|10\.|192\.168\.|169\.254\.|172\.(1[6-9]|2\d|3[01])\.)/.test(host)) {
      return null;
    }
    return u;
  } catch {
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

  for (const headerName of [
    'Authorization',
    'X-API-Key',
    'X-Runway-Version',
    'xi-api-key',
    'x-goog-api-key',
    'Content-Type',
    'Accept',
    'Range'
  ]) {
    const val = request.headers.get(headerName);
    if (val) init.headers[headerName] = val;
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

  const reqHeaders = {
    'User-Agent': 'Mozilla/5.0 (compatible; KangbasStudio/1.0)',
    'Accept': '*/*'
  };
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
    return new Response(
      JSON.stringify({
        needsClientKey: true,
        error: 'GEMINI_API_KEY belum disetel di Cloudflare Worker. Gunakan kunci Gemini di menu Pengaturan web.'
      }),
      {
        status: 400,
        headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
      }
    );
  }

  const rawText = await request.text();
  let gemPayload = rawText;
  let isMediaTranscribe = false;
  try {
    const parsedReq = JSON.parse(rawText);
    if (parsedReq && parsedReq.mediaBase64 && !parsedReq.contents) {
      isMediaTranscribe = true;
      const safeDur = Math.max(1000, Math.round(parsedReq.durationMs || 15000));
      const mimeType = parsedReq.mimeType || 'video/mp4';
      const prompt = [
        'Transkripsikan seluruh ucapan, dialog, narasi, atau lirik lagu dari audio video ini dengan akurat dalam bahasa aslinya.',
        'Pecah menjadi potongan subtitle pendek (maksimal 2-6 kata per segmen).',
        `Setiap segmen wajib memiliki startMs dan endMs antara 0 sampai ${safeDur} milidetik dengan endMs > startMs.`,
        'Kembalikan JSON {"segments":[{"startMs":0,"endMs":2000,"text":"..."}]}.'
      ].join('\n');
      gemPayload = JSON.stringify({
        contents: [{ parts: [{ inline_data: { mime_type: mimeType, data: parsedReq.mediaBase64 } }, { text: prompt }] }],
        generationConfig: { responseMimeType: 'application/json' }
      });
    }
  } catch {}

  const models = ['gemini-3.8-flash', 'gemini-2.5-flash', 'gemini-2.0-flash'];
  let lastText = '';
  let lastStatus = 500;
  for (const model of models) {
    const gemResp = await fetch(
      'https://generativelanguage.googleapis.com/v1beta/models/' +
        model +
        ':generateContent?key=' +
        encodeURIComponent(env.GEMINI_API_KEY),
      {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'x-goog-api-key': env.GEMINI_API_KEY },
        body: gemPayload
      }
    );
    lastStatus = gemResp.status;
    lastText = await gemResp.text();
    if (gemResp.ok) {
      if (isMediaTranscribe) {
        try {
          const gJson = JSON.parse(lastText);
          const ansText = gJson?.candidates?.[0]?.content?.parts?.[0]?.text || '{"segments":[]}';
          const cleaned = ansText.replace(/^```json\s*|\s*```$/g, '');
          return new Response(cleaned, {
            status: 200,
            headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
          });
        } catch {}
      }
      return new Response(lastText, {
        status: gemResp.status,
        headers: corsHeaders({ 'Content-Type': 'application/json; charset=utf-8' })
      });
    }
  }
  return new Response(lastText || JSON.stringify({ error: 'Gemini error' }), {
    status: lastStatus || 500,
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

    if (env && env.ASSETS) {
      const assetResponse = await env.ASSETS.fetch(request);
      if (assetResponse.status !== 404) {
        return assetResponse;
      }
      const accept = request.headers.get('Accept') || '';
      if (accept.includes('text/html')) {
        return env.ASSETS.fetch(new Request(new URL('/index.html', request.url), request));
      }
      return assetResponse;
    }

    return new Response('Static assets binding (ASSETS) not configured.', { status: 500 });
  }
};
