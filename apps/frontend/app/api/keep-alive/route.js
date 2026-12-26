import { NextResponse } from 'next/server';

export const dynamic = 'force-dynamic';

export async function GET() {
  const backendUrl = process.env.BACKEND_URL || 'https://utecoffe-platform.onrender.com';
  const startTime = Date.now();
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 8000);
  try {
    const res = await fetch(`${backendUrl}/ping`, {
      cache: 'no-store',
      signal: controller.signal,
      headers: {
        'User-Agent': 'Vercel-Cron-KeepAlive/1.0',
      },
    });
    const duration = Date.now() - startTime;
    const text = await res.text();
    const isAlive = res.ok && text.includes('PONG');
    return NextResponse.json({
      status: isAlive ? 'success' : 'waking',
      keepAlive: isAlive,
      httpStatus: res.status,
      latencyMs: duration,
      timestamp: new Date().toISOString(),
      backendResponse: text.slice(0, 200).trim(),
      message: isAlive
        ? 'Render container keep-alive successfully triggered from Vercel Edge.'
        : 'Render backend is currently starting or unavailable.',
    });
  } catch (err) {
    return NextResponse.json({
      status: 'waking',
      keepAlive: false,
      latencyMs: Date.now() - startTime,
      timestamp: new Date().toISOString(),
      error: err.name === 'AbortError' ? 'Timeout waiting for Render backend (8s)' : (err.message || 'Unknown network error'),
    }, { status: 200 });
  } finally {
    clearTimeout(timer);
  }
}
