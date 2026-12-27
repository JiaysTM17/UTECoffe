import { NextResponse } from 'next/server';

export const dynamic = 'force-dynamic';

export async function GET() {
  const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Đang kết nối - UTECoffe Artisanal Roastery</title>
  <link rel="icon" type="image/png" href="/assets/images/favicon.png">
  <style>
    :root {
      color-scheme: dark;
      --bg: #0A0908;
      --card: #141210;
      --gold: #DEB76A;
      --gold-soft: rgba(222, 183, 106, 0.25);
      --text: #F5EFE6;
      --muted: #A79E90;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      padding: 24px;
      background: radial-gradient(circle at top, #1D1813 0%, var(--bg) 65%);
      color: var(--text);
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
    }
    .card {
      width: 100%;
      max-width: 480px;
      padding: 36px 28px;
      border-radius: 18px;
      background: var(--card);
      border: 1px solid var(--gold-soft);
      box-shadow: 0 20px 50px rgba(0, 0, 0, 0.65);
      text-align: center;
    }
    .logo { height: 46px; margin-bottom: 18px; }
    h1 {
      margin: 0 0 10px;
      font-size: 1.45rem;
      color: var(--gold);
      font-weight: 700;
    }
    p {
      margin: 0 0 22px;
      font-size: 0.94rem;
      line-height: 1.6;
      color: var(--muted);
    }
    .progress-track {
      width: 100%;
      height: 8px;
      border-radius: 999px;
      background: rgba(255, 255, 255, 0.08);
      overflow: hidden;
      margin-bottom: 16px;
    }
    .progress-bar {
      width: 28%;
      height: 100%;
      border-radius: 999px;
      background: linear-gradient(90deg, #B38C40, #F2D694, #B38C40);
      animation: slide 1.4s ease-in-out infinite;
    }
    @keyframes slide {
      0% { transform: translateX(-110%); }
      100% { transform: translateX(380%); }
    }
    .status {
      font-size: 0.85rem;
      color: var(--gold);
      margin-bottom: 18px;
      font-weight: 600;
    }
    .btn {
      display: inline-block;
      padding: 10px 22px;
      border-radius: 999px;
      border: 1px solid var(--gold);
      background: transparent;
      color: var(--gold);
      font-weight: 600;
      font-size: 0.88rem;
      cursor: pointer;
    }
    .btn:hover { background: var(--gold); color: #141210; }
    .meta { margin-top: 16px; font-size: 0.78rem; color: #7C7469; }
    .btn:disabled { cursor: wait; opacity: .7; }
    .btn:focus-visible { outline: 3px solid var(--gold); outline-offset: 4px; }
    @media (prefers-reduced-motion: reduce) {
      .progress-bar { animation: none; width: 100%; }
    }
  </style>
</head>
<body>
  <div class="card">
    <img src="/assets/images/logo_dark.svg" alt="UTECoffe" class="logo">
    <h1>Đang kết nối với UTECoffe</h1>
    <p>
      Bạn có thể giữ trang này mở. Khi kết nối thành công, hệ thống sẽ tự đưa bạn trở lại trang đã chọn.
    </p>
    <div class="progress-track" aria-hidden="true"><div class="progress-bar"></div></div>
    <div class="status" id="wakeStatus" role="status">Đang kiểm tra kết nối…</div>
    <button type="button" class="btn" id="retry">Thử kết nối ngay</button>
    <div class="meta">Nếu chờ lâu, hãy kiểm tra kết nối Internet của bạn.</div>
  </div>
  <script>
    const startedAt = Date.now();
    const statusEl = document.getElementById('wakeStatus');
    const retry = document.getElementById('retry');
    retry.addEventListener('click', checkNow);
    let checking = false;
    let done = false;
    let delay = 3500;
    let timer;

    function schedule(ms) {
      clearTimeout(timer);
      if (!done && !document.hidden) timer = setTimeout(checkNow, ms);
    }

    async function checkNow() {
      if (checking || done || document.hidden) return;
      clearTimeout(timer);
      checking = true;
      retry.disabled = true;
      const controller = new AbortController();
      const deadline = setTimeout(() => controller.abort(), 10000);
      try {
        const response = await fetch('/api/keep-alive', {
          cache: 'no-store',
          signal: controller.signal,
        });
        const result = response.ok ? await response.json() : {};
        if (Number.isFinite(result.retryAfterSeconds)) {
          delay = Math.max(delay, result.retryAfterSeconds * 1000);
        }
        if (result.keepAlive === true) {
          done = true;
          statusEl.textContent = 'Đã kết nối. Đang mở trang…';
          if (window.location.pathname === '/waking') window.location.replace('/');
          else window.location.reload();
          return;
        }
      } catch {
        // Network interruptions and invalid responses use the same retry path.
      } finally {
        clearTimeout(deadline);
        checking = false;
        retry.disabled = done;
      }
      const elapsed = Math.floor((Date.now() - startedAt) / 1000);
      statusEl.textContent = elapsed >= 90
        ? 'Máy chủ chưa phản hồi. Bạn có thể thử lại sau.'
        : 'Đang kết nối lại… (' + elapsed + ' giây)';
      schedule(delay);
      delay = Math.min(15000, Math.round(delay * 1.5));
    }

    document.addEventListener('visibilitychange', () => schedule(0));
    window.addEventListener('online', () => schedule(0));
    window.addEventListener('pageshow', event => {
      if (event.persisted) schedule(0);
    });
    schedule(1200);
  </script>
</body>
</html>`;

  return new NextResponse(html, {
    status: 200,
    headers: {
      'Content-Type': 'text/html; charset=utf-8',
      'Cache-Control': 'no-store, no-cache, must-revalidate',
    },
  });
}
