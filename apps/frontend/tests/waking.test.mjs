import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';

const source = readFileSync(new URL('../app/waking/route.js', import.meta.url), 'utf8');
const script = source.match(/<script>([\s\S]+?)<\/script>/)[1];

function page(pathname, fetch) {
  const timers = new Map();
  const events = {};
  const navigation = [];
  const listen = (name, fn) => { events[name] = fn; };
  const button = { addEventListener: listen };
  const document = {
    hidden: false,
    addEventListener: listen,
    getElementById: id => id === 'retry' ? button : {},
  };
  const location = {
    pathname,
    reload: () => navigation.push('reload'),
    replace: path => navigation.push(path),
  };
  runInNewContext(script, {
    document, window: { location, addEventListener: listen }, fetch, AbortController,
    setTimeout(fn, delay) { timers.set(fn, delay); return fn; },
    clearTimeout(fn) { timers.delete(fn); },
  });
  return { timers, events, navigation, document, button };
}

test('pauses hidden tabs, resumes immediately and bounds retries', async () => {
  const p = page('/menu', async () => ({ ok: false }));
  p.document.hidden = true;
  p.events.visibilitychange();
  assert.equal(p.timers.size, 0);
  p.document.hidden = false;
  p.events.visibilitychange();
  assert.deepEqual([...p.timers.values()], [0]);
  for (const expected of [3500, 5250, 7875, 11813, 15000, 15000]) {
    await p.events.click();
    assert.deepEqual([...p.timers.values()], [expected]);
    assert.equal(p.button.disabled, false);
  }
});

for (const [path, expected] of [['/waking', '/'], ['/menu', 'reload']]) {
  test('only navigates once from ' + path, async () => {
    let calls = 0;
    const p = page(path, async () => {
      calls++;
      return { ok: true, json: async () => ({ keepAlive: true }) };
    });
    await Promise.all([p.events.click(), p.events.click()]);
    assert.equal(calls, 1);
    assert.deepEqual(p.navigation, [expected]);
    assert.equal(p.timers.size, 0);
  });
}

test('automatic retries honor the server delay', async () => {
  const p = page('/menu', async () => ({
    ok: true, json: async () => ({ keepAlive: false, retryAfterSeconds: 45 }),
  }));
  await p.timers.keys().next().value();
  assert.deepEqual([...p.timers.values()], [45000]);
});
