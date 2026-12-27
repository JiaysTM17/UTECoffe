export function backendUrl(value = process.env.BACKEND_URL) {
  return (value?.trim() || 'https://utecoffe-platform.onrender.com').replace(/\/+$/, '');
}

export async function checkBackend(timeoutMs, userAgent, request = fetch) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const response = await request(backendUrl() + '/ping', {
      cache: 'no-store',
      redirect: 'manual',
      signal: controller.signal,
      headers: { 'User-Agent': userAgent },
    });
    if (response.status === 429 || response.status === 503) {
      const hint = response.headers.get('retry-after')?.trim();
      const seconds = hint && /^\d+$/.test(hint)
        ? Number(hint) : Math.ceil((Date.parse(hint) - Date.now()) / 1000);
      if (response.status === 429 || seconds > 0) {
        await response.body?.cancel();
        const retryAfterSeconds = seconds > 0 ? Math.min(120, Math.max(15, seconds)) : 30;
        return { ready: false, httpStatus: response.status, retryAfterSeconds };
      }
    }
    const text = (await response.text()).trim();
    const ready = response.status === 200 && /^PONG(?:$| - UTECoffe Platform Online\b)/.test(text);
    return { ready, httpStatus: response.status, backendResponse: ready ? text.slice(0, 200) : undefined };
  } catch {
    return { ready: false, error: controller.signal.aborted ? 'timeout' : 'unreachable' };
  } finally {
    clearTimeout(timer);
  }
}
