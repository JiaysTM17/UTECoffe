import { NextResponse } from 'next/server';

export const dynamic = 'force-dynamic';

export async function GET() {
  const html = `<!DOCTYPE html>
<html lang="vi">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Đang Khởi Động Máy Chủ - UTECoffe Artisanal Roastery</title>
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
  </style>
</head>
<body>
  <div class="card">
    <img src="/assets/images/logo_dark.svg" alt="UTECoffe" class="logo">
    <h1>Đang Đánh Thức Máy Chủ</h1>
    <p>
      Máy chủ backend vừa thức dậy sau thời gian nghỉ (Render Free Tier).
      Trang sẽ <strong>tự động chuyển vào ngay</strong> khi hệ thống sẵn sàng, bạn không cần tải lại thủ công.
    </p>
    <div class="progress-track"><div class="progress-bar"></div></div>
    <div class="status" id="wakeStatus">Đang kiểm tra kết nối backend... (<span id="elapsedSec">0</span>s)</div>
    <button type="button" class="btn" onclick="checkNow()">Thử kết nối ngay</button>
    <div class="meta">Thông thường quá trình khởi động mất khoảng 30 – 90 giây.</div>
  </div>
  <script>
    const startedAt = Date.now();
    let checking = false;
    function updateElapsed() {
      const el = document.getElementById('elapsedSec');
      if (el) el.textContent = String(Math.floor((Date.now() - startedAt) / 1000));
    }
    async function checkNow() {
      if (checking) return;
      checking = true;
      const statusEl = document.getElementById('wakeStatus');
      try {
        const res = await fetch('/api/keep-alive?t=' + Date.now(), { cache: 'no-store' });
        const data = await res.json();
        if (data && data.keepAlive) {
          if (statusEl) statusEl.textContent = 'Máy chủ đã sẵn sàng! Đang vào trang...';
          if (window.location.pathname === '/waking') {
            window.location.replace('/');
          } else {
            window.location.reload();
          }
          return;
        }
        if (statusEl) {
          statusEl.innerHTML = 'Máy chủ đang khởi động... (<span id="elapsedSec">' +
            Math.floor((Date.now() - startedAt) / 1000) + '</span>s)';
        }
      } catch (e) {
        if (statusEl) {
          statusEl.innerHTML = 'Đang chờ máy chủ phản hồi... (<span id="elapsedSec">' +
            Math.floor((Date.now() - startedAt) / 1000) + '</span>s)';
        }
      } finally {
        checking = false;
      }
    }
    setInterval(updateElapsed, 1000);
    setInterval(checkNow, 3500);
    setTimeout(checkNow, 1200);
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
