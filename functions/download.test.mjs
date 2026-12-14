import assert from 'node:assert/strict';
import test from 'node:test';
import { onRequestGet } from './download/[file].js';

async function requestAsset(file) {
  const keys = [];
  const context = {
    params: { file },
    request: new Request(`https://launcher.castbay.app/download/${file}`),
    env: {
      TV_STORAGE: {
        async get(key) {
          keys.push(key);
          if (key === 'releases/latest.json') return { async json() { return { tag: 'v1.1.0' }; } };
          return { body: new Uint8Array([7, 8]), size: 2, httpEtag: '"test"' };
        },
      },
    },
    next() { return new Response('next', { status: 404 }); },
  };
  return { response: await onRequestGet(context), keys };
}

test('serves the versioned launcher asset', async () => {
  const { response, keys } = await requestAsset('castbay-launcher-1.1.0.apk');
  assert.equal(response.status, 200);
  assert.deepEqual([...new Uint8Array(await response.arrayBuffer())], [7, 8]);
  assert.deepEqual(keys, ['releases/latest.json', 'releases/v1.1.0/castbay-launcher-1.1.0.apk']);
});

test('keeps the legacy APK alias on its same-named asset', async () => {
  const { response, keys } = await requestAsset('castbay-tv.apk');
  assert.equal(response.status, 200);
  assert.equal(keys.at(-1), 'releases/v1.1.0/castbay-tv.apk');
});

test('serves the stable launcher asset name', async () => {
  const { response, keys } = await requestAsset('castbay-launcher.apk');
  assert.equal(response.status, 200);
  assert.equal(keys.at(-1), 'releases/v1.1.0/castbay-launcher.apk');
});
