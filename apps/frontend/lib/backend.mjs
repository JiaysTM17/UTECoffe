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
    const text = (await response.text()).trim();
    const ready = response.status === 200 && /^PONG(?:$| - UTECoffe Platform Online\b)/.test(text);
    return { ready, httpStatus: response.status, backendResponse: ready ? text.slice(0, 200) : undefined };
  } catch {
    return { ready: false, error: controller.signal.aborted ? 'timeout' : 'unreachable' };
  } finally {
    clearTimeout(timer);
  }
}
