import { NextResponse } from 'next/server';
import { checkBackend } from '../../../lib/backend.mjs';

export const dynamic = 'force-dynamic';

export async function GET() {
  const start = Date.now();
  const { ready, ...details } = await checkBackend(8000, 'Vercel-Cron-KeepAlive/1.0');
  return NextResponse.json({
    status: ready ? 'success' : 'waking',
    keepAlive: ready,
    ...details,
    latencyMs: Date.now() - start,
    timestamp: new Date().toISOString(),
    message: ready ? 'Backend ready.' : 'Backend starting or unavailable.',
  }, { headers: { 'Cache-Control': 'no-store' } });
}
