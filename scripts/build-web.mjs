import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const ROOT_DIR = path.resolve(__dirname, '..');

const EXPORTER_PATH = path.join(ROOT_DIR, 'app/src/main/java/com/example/util/StudioHtmlExporter.kt');
const ASSETS_DIR = path.join(ROOT_DIR, 'public/assets');
const DRAWABLE_DIR = path.join(ROOT_DIR, 'app/src/main/res/drawable');
const DIST_DIR = path.join(ROOT_DIR, 'dist');

const MODULES = [
  { id: 'ngaji', title: 'Konten Ngaji', icon: '📖', assetPath: 'aistudio/konten_ngaji.html' },
  { id: 'music', title: 'Musik Pro', icon: '🎵', assetPath: 'aistudio/index_b65593b1.html' },
  { id: 'video', title: 'Text to Video', icon: '🎬', assetPath: 'aistudio/index_a169c71e.html' },
  { id: 'animasi', title: 'Animasi Foto', icon: '✨', assetPath: 'aistudio/animasi_studio.html' },
  { id: 'sniper', title: 'Sniper YT', icon: '🎯', assetPath: 'aistudio/sniper_yt.html' },
  { id: 'email', title: 'Kangbas Email', icon: '✉️', assetPath: 'aistudio/index_ae5a2b0f.html' }
];

function jsonString(value) {
  const escaped = value.replace(/\\/g, '\\\\').replace(/"/g, '\\"');
  return `"${escaped}"`;
}

function readDataUri(filePath, mimeType) {
  const buf = fs.readFileSync(filePath);
  return `data:${mimeType};base64,${buf.toString('base64')}`;
}

function buildModuleEntriesJson() {
  const lines = ['['];
  MODULES.forEach((mod, index) => {
    const fullPath = path.join(ASSETS_DIR, mod.assetPath);
    if (!fs.existsSync(fullPath)) {
      throw new Error(`Module asset not found: ${fullPath}`);
    }
    const rawHtml = fs.readFileSync(fullPath, 'utf8');
    const b64 = Buffer.from(rawHtml, 'utf8').toString('base64');
    const comma = index < MODULES.length - 1 ? ',' : '';
    lines.push(
      `  {id:${jsonString(mod.id)},title:${jsonString(mod.title)},icon:${jsonString(mod.icon)},b64:${jsonString(b64)}}${comma}`
    );
  });
  lines.push(']');
  return lines.join('\n');
}

function extractTemplateBetween(source, startMarker, endMarker) {
  const startIdx = source.indexOf(startMarker);
  if (startIdx === -1) {
    throw new Error(`Start marker not found: ${startMarker}`);
  }
  const contentStart = startIdx + startMarker.length;
  const endIdx = source.indexOf(endMarker, contentStart);
  if (endIdx === -1) {
    throw new Error(`End marker not found: ${endMarker}`);
  }
  return source.slice(contentStart, endIdx);
}

function trimKotlinMultilineIndent(raw) {
  const lines = raw.replace(/\r\n/g, '\n').split('\n');
  if (lines.length && lines[0].trim() === '') lines.shift();
  if (lines.length && lines[lines.length - 1].trim() === '') lines.pop();
  let minIndent = Infinity;
  for (const line of lines) {
    if (line.trim().length === 0) continue;
    const match = line.match(/^ */);
    const indent = match ? match[0].length : 0;
    if (indent < minIndent) minIndent = indent;
  }
  if (!Number.isFinite(minIndent) || minIndent === 0) {
    return lines.join('\n');
  }
  return lines.map((line) => (line.length >= minIndent ? line.slice(minIndent) : '')).join('\n');
}

function main() {
  const exporterSrc = fs.readFileSync(EXPORTER_PATH, 'utf8');

  const manifestRaw = extractTemplateBetween(
    exporterSrc,
    'private fun buildWebManifestJson(): String = """\n',
    '\n    """.trimIndent()'
  );
  const manifestJson = trimKotlinMultilineIndent(manifestRaw);

  const swRaw = extractTemplateBetween(
    exporterSrc,
    'private fun buildServiceWorkerJs(): String = """\n',
    '\n    """.trimIndent()'
  );
  const swJs = trimKotlinMultilineIndent(swRaw);

  const htmlStart = '        return """\n<!DOCTYPE html>';
  const htmlStartIdx = exporterSrc.indexOf(htmlStart);
  if (htmlStartIdx === -1) {
    throw new Error('Could not locate HTML template inside StudioHtmlExporter.kt');
  }
  const tplStart = htmlStartIdx + '        return """\n'.length;
  const tplEndMarker = '\n""".trimIndent()';
  const tplEndIdx = exporterSrc.indexOf(tplEndMarker, tplStart);
  if (tplEndIdx === -1) {
    throw new Error('Could not locate end of HTML template inside StudioHtmlExporter.kt');
  }

  let html = exporterSrc.slice(tplStart, tplEndIdx);

  const moduleEntriesJson = buildModuleEntriesJson();
  const qrisDataUri = readDataUri(path.join(DRAWABLE_DIR, 'qris_kangbas.jpg'), 'image/jpeg');
  const themeKangbasUri = readDataUri(path.join(DRAWABLE_DIR, 'img_theme_kangbas.jpg'), 'image/jpeg');
  const themeEmeraldUri = readDataUri(path.join(DRAWABLE_DIR, 'img_theme_emerald.jpg'), 'image/jpeg');
  const themeCrimsonUri = readDataUri(path.join(DRAWABLE_DIR, 'img_theme_crimson.jpg'), 'image/jpeg');
  const themeOceanUri = readDataUri(path.join(DRAWABLE_DIR, 'img_theme_ocean.jpg'), 'image/jpeg');
  const themeLightUri = readDataUri(path.join(DRAWABLE_DIR, 'img_theme_light.jpg'), 'image/jpeg');

  const replacements = new Map([
    ['$moduleEntriesJson', moduleEntriesJson],
    ['${jsonString(qrisDataUri)}', jsonString(qrisDataUri)],
    ['${jsonString(themeKangbasUri)}', jsonString(themeKangbasUri)],
    ['${jsonString(themeEmeraldUri)}', jsonString(themeEmeraldUri)],
    ['${jsonString(themeCrimsonUri)}', jsonString(themeCrimsonUri)],
    ['${jsonString(themeOceanUri)}', jsonString(themeOceanUri)],
    ['${jsonString(themeLightUri)}', jsonString(themeLightUri)],
    ['${dollar}', '$']
  ]);

  for (const [token, value] of replacements.entries()) {
    if (!html.includes(token) && token !== '${dollar}') {
      throw new Error(`Expected template token missing: ${token}`);
    }
    html = html.split(token).join(value);
  }

  fs.mkdirSync(DIST_DIR, { recursive: true });
  fs.writeFileSync(path.join(DIST_DIR, 'index.html'), html, 'utf8');
  fs.writeFileSync(path.join(DIST_DIR, 'manifest.webmanifest'), manifestJson, 'utf8');
  fs.writeFileSync(path.join(DIST_DIR, 'sw.js'), swJs, 'utf8');
  fs.copyFileSync(path.join(DRAWABLE_DIR, 'qris_kangbas.jpg'), path.join(DIST_DIR, 'qris-shopeepay.jpg'));

  // Keep root index.html synchronized for static root hosts & ExampleRobolectricTest
  fs.writeFileSync(path.join(ROOT_DIR, 'index.html'), html, 'utf8');

  const sizeKb = (Buffer.byteLength(html, 'utf8') / 1024).toFixed(1);
  console.log(`[build-web] Generated dist/index.html (${sizeKb} KB), manifest.webmanifest, sw.js, qris-shopeepay.jpg, and /index.html`);
}

main();
