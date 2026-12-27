import test from 'node:test';
import assert from 'node:assert/strict';
import { backendUrl, checkBackend } from '../lib/backend.mjs';

test('backend URL is normalized for both rewrites and probes', () => {
  assert.equal(backendUrl(' https://example.org/base/// '), 'https://example.org/base');
  assert.equal(backendUrl('   '), 'https://utecoffe-platform.onrender.com');
});

test('accepts the Spring Boot response without caching or following redirects', async () => {
  const result = await checkBackend(1000, 'test', async (url, options) => {
    assert.ok(url.endsWith('/ping'));
    assert.equal(options.cache, 'no-store');
    assert.equal(options.redirect, 'manual');
    return new Response('PONG - UTECoffe Platform Online (Build abc)');
  });
  assert.equal(result.ready, true);
});

for (const [status, body] of [[200, '<html>PONG</html>'], [302, 'PONG'], [502, 'PONG'], [200, '']]) {
  test('rejects ' + status + ' ' + body, async () => {
    const result = await checkBackend(1000, 'test', async () => new Response(body, { status }));
    assert.equal(result.ready, false);
    assert.equal(result.httpStatus, status);
    assert.equal(result.backendResponse, undefined);
  });
}

test('does not forward network error details', async () => {
  const result = await checkBackend(1000, 'test', async () => { throw Error('internal details'); });
  assert.deepEqual(result, { ready: false, error: 'unreachable' });
});

test('bounds the wait for a stalled response body', async () => {
  const result = await checkBackend(15, 'test', async (_, { signal }) => ({
    status: 200,
    text: () => new Promise((_, reject) => signal.addEventListener('abort', reject, { once: true })),
  }));
  assert.deepEqual(result, { ready: false, error: 'timeout' });
});

for (const [status, hint, expected] of [[429, 'bad', 30], [429, '2', 15], [503, '45', 45], [429, '999', 120]]) {
  test('retry delay for ' + status + ' with hint ' + hint, async () => {
    const result = await checkBackend(1000, 'test', async () =>
      new Response('', { status, headers: { 'Retry-After': hint } }));
    assert.equal(result.ready, false);
    assert.equal(result.retryAfterSeconds, expected);
  });
}
