import { NextResponse } from 'next/server';

import { checkBackend } from './lib/backend.mjs';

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

  const { ready } = await checkBackend(4500, 'Vercel-Edge-WakeGuard/1.0');
  if (ready) return NextResponse.next();

  return NextResponse.rewrite(new URL('/waking', request.url));
}

export const config = {
  matcher: ['/((?!_next/|assets/|api/|ws-utecoffe|favicon\\.ico|robots\\.txt|sitemap\\.xml).*)'],
};
