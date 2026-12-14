const RELEASES_API = 'https://api.github.com/repos/weenas/castbay-launcher/releases/latest';
const CACHE_KEY = 'https://launcher.castbay.app/__cache/latest-version-code';

async function latestVersionCode(context) {
  const cache = globalThis.caches?.default;
  const cacheKey = new Request(CACHE_KEY);
  const cached = await cache?.match(cacheKey);
  if (cached) return cached.text();

  const fetcher = context.env?.RELEASE_FETCH || fetch;
  const releaseResponse = await fetcher(RELEASES_API, {
    headers: { Accept: 'application/vnd.github+json', 'User-Agent': 'CastBay-Launcher' },
  });
  if (releaseResponse.status === 404) return '0';
  if (!releaseResponse.ok) throw new Error(`Release API returned ${releaseResponse.status}`);
  const release = await releaseResponse.json();
  const tag = String(release.tag_name || '').replace(/^v/, '');
  if (!/^\d+(?:\.\d+)+$/.test(tag)) throw new Error('Latest release has an invalid tag');

  const notesResponse = await fetcher(new URL('/changelog-notes.json', context.request.url), {
    headers: { Accept: 'application/json' },
  });
  if (!notesResponse.ok) throw new Error(`Release metadata returned ${notesResponse.status}`);
  const notes = await notesResponse.json();
  const item = Array.isArray(notes.releases) && notes.releases.find(releaseNote =>
    String(releaseNote.v || '').replace(/^v/, '') === tag,
  );
  const code = Number(item?.code);
  if (!Number.isSafeInteger(code) || code <= 0) throw new Error(`No version code is published for ${tag}`);

  const result = String(code);
  if (cache) {
    const response = new Response(result, { headers: { 'Cache-Control': 'public, max-age=300' } });
    context.waitUntil?.(cache.put(cacheKey, response));
  }
  return result;
}

export async function onRequestGet(context) {
  const file = context.params.file;
  if (file === 'version.txt') {
    try {
      const code = await latestVersionCode(context);
      return new Response(code, { headers: { 'Content-Type': 'text/plain; charset=utf-8', 'Cache-Control': 'no-cache' } });
    } catch {
      return new Response('Release metadata unavailable', { status: 503, headers: { 'Cache-Control': 'no-store' } });
    }
  }
  if (file === 'notes.json') return context.next();

  const name = file === 'castbay-tv.apk' || file === 'castbay-launcher.apk' ? file :
    /^castbay-launcher-\d+(?:\.\d+)+\.apk$/.test(file) ? file : null;
  if (!name) return context.next();

  const target = new URL(`https://github.com/weenas/castbay-launcher/releases/latest/download/${encodeURIComponent(name)}`);
  return Response.redirect(target, 302);
}
