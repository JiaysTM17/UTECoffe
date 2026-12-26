import { NextResponse } from 'next/server';

const BACKEND_URL = process.env.BACKEND_URL || 'https://utecoffe-platform.onrender.com';

export async function middleware(request) {
  if (request.method !== 'GET') {
    return NextResponse.next();
  }

  const { pathname } = request.nextUrl;
  if (
    pathname.startsWith('/api/') ||
    pathname.startsWith('/assets/') ||
    pathname.startsWith('/_next/') ||
    pathname.startsWith('/ws-utecoffe') ||
    pathname === '/waking' ||
    pathname === '/ping' ||
    pathname === '/favicon.ico' ||
    pathname === '/robots.txt' ||
    pathname === '/sitemap.xml'
  ) {
    return NextResponse.next();
  }

  const accept = request.headers.get('accept') || '';
  if (!accept.includes('text/html')) {
    return NextResponse.next();
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 4500);
  try {
    const pingRes = await fetch(`${BACKEND_URL}/ping`, {
      method: 'GET',
      cache: 'no-store',
      signal: controller.signal,
      headers: { 'User-Agent': 'Vercel-Edge-WakeGuard/1.0' },
    });
    if (pingRes.ok) {
      return NextResponse.next();
    }
  } catch (_) {
    // Backend is cold-booting or momentarily unreachable; fall through to waking page
  } finally {
    clearTimeout(timer);
  }

  return NextResponse.rewrite(new URL('/waking', request.url));
}

export const config = {
  matcher: ['/((?!_next/|assets/|api/|ws-utecoffe|favicon\\.ico|robots\\.txt|sitemap\\.xml).*)'],
};
