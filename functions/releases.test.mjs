import assert from 'node:assert/strict';
import test from 'node:test';
import { onRequestGet } from './releases/[[path]].js';

test('serves a versioned CastBay Launcher APK for its matching release', async () => {
  const keys = [];
  const context = {
    params: { path: 'v1.1.0/castbay-launcher-1.1.0.apk' },
    request: new Request('https://launcher.castbay.app/releases/v1.1.0/castbay-launcher-1.1.0.apk'),
    env: {
      TV_STORAGE: {
        async get(key) {
          keys.push(key);
          return { body: new Uint8Array([1, 2, 3]), size: 3, httpEtag: '"test"' };
        },
      },
    },
  };

  const response = await onRequestGet(context);
  assert.equal(response.status, 200);
  assert.deepEqual([...new Uint8Array(await response.arrayBuffer())], [1, 2, 3]);
  assert.deepEqual(keys, ['releases/v1.1.0/castbay-launcher-1.1.0.apk']);
});

test('does not serve a versioned APK under a different release version', async () => {
  const context = {
    params: { path: 'v1.1.0/castbay-launcher-1.1.1.apk' },
    request: new Request('https://launcher.castbay.app/releases/v1.1.0/castbay-launcher-1.1.1.apk'),
    env: { TV_STORAGE: { async head() { return null; }, async get() { return null; } } },
  };

  const response = await onRequestGet(context);
  assert.equal(response.status, 404);
});

test('returns the checksum for a versioned launcher asset', async () => {
  const keys = [];
  const digest = 'a'.repeat(64);
  const context = {
    params: { path: 'v1.1.0/castbay-launcher-1.1.0.apk.sha256' },
    request: new Request('https://launcher.castbay.app/releases/v1.1.0/castbay-launcher-1.1.0.apk.sha256'),
    env: {
      TV_STORAGE: {
        async head(key) { keys.push(key); return { customMetadata: { sha256: digest } }; },
      },
    },
  };

  const response = await onRequestGet(context);
  assert.equal(response.status, 200);
  assert.equal(await response.text(), `${digest}  castbay-launcher-1.1.0.apk\n`);
  assert.deepEqual(keys, ['releases/v1.1.0/castbay-launcher-1.1.0.apk']);
});
