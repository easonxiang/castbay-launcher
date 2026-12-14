import assert from 'node:assert/strict';
import test from 'node:test';
import { onRequestGet } from './download/[file].js';

function request(file, releaseFetch = async () => new Response('unexpected', { status: 500 })) {
  const context = {
    params: { file },
    request: new Request(`https://launcher.castbay.app/download/${file}`),
    env: { RELEASE_FETCH: releaseFetch },
    next() { return new Response('next', { status: 404 }); },
  };
  return onRequestGet(context);
}

test('serves the current Android version code from the latest published release', async () => {
  const calls = [];
  const response = await request('version.txt', async input => {
    calls.push(String(input));
    if (String(input).startsWith('https://api.github.com/')) {
      return Response.json({ tag_name: 'v1.1.0' });
    }
    return Response.json({ releases: [{ v: '1.1.0', code: 20 }] });
  });

  assert.equal(response.status, 200);
  assert.equal(await response.text(), '20');
  assert.deepEqual(calls, [
    'https://api.github.com/repos/weenas/castbay-launcher/releases/latest',
    'https://launcher.castbay.app/changelog-notes.json',
  ]);
});

test('returns zero when no stable release is published', async () => {
  const response = await request('version.txt', async () => new Response('not found', { status: 404 }));
  assert.equal(response.status, 200);
  assert.equal(await response.text(), '0');
});

test('redirects the stable launcher asset to GitHub Releases', async () => {
  const response = await request('castbay-launcher.apk');
  assert.equal(response.status, 302);
  assert.equal(response.headers.get('location'),
    'https://github.com/weenas/castbay-launcher/releases/latest/download/castbay-launcher.apk');
});

test('keeps the 1.1.0 legacy APK alias on its release asset', async () => {
  const response = await request('castbay-tv.apk');
  assert.equal(response.status, 302);
  assert.equal(response.headers.get('location'),
    'https://github.com/weenas/castbay-launcher/releases/latest/download/castbay-tv.apk');
});

test('passes static release notes through to Pages', async () => {
  const response = await request('notes.json');
  assert.equal(response.status, 404);
  assert.equal(await response.text(), 'next');
});
