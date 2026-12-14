import { serveApk } from '../_lib/r2-download.js';
export async function onRequestGet(context) {
  const path=Array.isArray(context.params.path)?context.params.path.join('/'):context.params.path;
  const versioned=path?.match(/^(v?\d+(?:\.\d+)+)\/(castbay-launcher-\d+(?:\.\d+)+\.apk)$/);
  if(versioned && versioned[1].replace(/^v/, '') === versioned[2].slice('castbay-launcher-'.length, -'.apk'.length)) {
    return serveApk(context,`releases/${path}`);
  }
  const versionedChecksum=path?.match(/^(v?\d+(?:\.\d+)+)\/(castbay-launcher-(\d+(?:\.\d+)+)\.apk)\.sha256$/);
  const legacyChecksum=path?.match(/^(v?\d+(?:\.\d+)+)\/(castbay-tv(?:-guard)?\.apk)\.sha256$/);
  const checksum=versionedChecksum && versionedChecksum[1].replace(/^v/, '') === versionedChecksum[3]
    ? {key: `${versionedChecksum[1]}/${versionedChecksum[2]}`, name: versionedChecksum[2]}
    : legacyChecksum ? {key: `${legacyChecksum[1]}/${legacyChecksum[2]}`, name: legacyChecksum[2]} : null;
  if(checksum) {
    const object=await context.env.TV_STORAGE.head(`releases/${checksum.key}`);
    const digest=object?.customMetadata?.sha256;
    if(!/^[a-f0-9]{64}$/i.test(digest||'')) return new Response('Checksum unavailable',{status:404});
    return new Response(`${digest.toLowerCase()}  ${checksum.name}\n`,{headers:{'Content-Type':'text/plain; charset=utf-8','Cache-Control':'public, max-age=31536000, immutable','X-Content-Type-Options':'nosniff'}});
  }
  if(!/^v?\d+(?:\.\d+)+\/castbay-tv(?:-guard)?\.apk$/.test(path||'')) return new Response('Not found',{status:404});
  return serveApk(context,`releases/${path}`);
}
