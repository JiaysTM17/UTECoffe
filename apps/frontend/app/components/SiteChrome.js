'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';

export default function SiteChrome({ children, activeRoute = 'home' }) {
  const [theme, setTheme] = useState('dark');
  const [backendStatus, setBackendStatus] = useState('checking'); // checking | online | waking
  const [mobileOpen, setMobileOpen] = useState(false);

  useEffect(() => {
    const saved = window.localStorage.getItem('utecoffe_theme') || 'dark';
    setTheme(saved);
    document.documentElement.setAttribute('data-theme', saved);

    let cancelled = false;
    const warmBackend = async () => {
      try {
        const res = await fetch('/api/keep-alive', { cache: 'no-store' });
        const json = await res.json();
        if (!cancelled) {
          setBackendStatus(json?.keepAlive && json?.httpStatus === 200 ? 'online' : 'waking');
        }
      } catch {
        if (!cancelled) setBackendStatus('waking');
      }
    };

    warmBackend();
    const timer = setInterval(warmBackend, 240000);
    return () => {
      cancelled = true;
      clearInterval(timer);
    };
  }, []);

  const toggleTheme = () => {
    const next = theme === 'dark' ? 'light' : 'dark';
    setTheme(next);
    window.localStorage.setItem('utecoffe_theme', next);
    document.documentElement.setAttribute('data-theme', next);
  };

  return (
    <div className="bg-obsidian d-flex flex-column min-vh-100">
      {/* Top Luxury Announcement Banner */}
      <div className="top-announcement-bar">
        <div
          className="container-fluid px-3 px-xl-5 d-flex justify-content-between align-items-center flex-nowrap"
          style={{ maxWidth: '1720px', margin: '0 auto' }}
        >
          <div className="d-none d-lg-flex align-items-center gap-2 top-bar-info flex-shrink-0 text-nowrap">
            <i className="fa-solid fa-location-dot text-gold"></i>
            <span>Flagship: 01 Võ Văn Ngân, TP. Thủ Đức, TP.HCM</span>
          </div>
          <div className="mx-auto text-center top-bar-promo text-nowrap px-2">
            <i className="fa-solid fa-gem text-gold me-1"></i>
            <span className="top-bar-promo-text">
              Ưu đãi 20% đơn đầu tiên • Freeship toàn quốc từ 150.000₫
            </span>
          </div>
          <div className="d-none d-md-flex align-items-center gap-3 top-bar-right flex-shrink-0 text-nowrap">
            <span className="small">
              <span
                className="d-inline-block rounded-circle me-1"
                style={{
                  width: '8px',
                  height: '8px',
                  backgroundColor: backendStatus === 'online' ? '#3dd598' : '#deb76a',
                }}
              />
              {backendStatus === 'online'
                ? 'API Máy Chủ Sẵn Sàng'
                : backendStatus === 'checking'
                  ? 'Đang kết nối...'
                  : 'Đang đánh thức API'}
            </span>
            <span className="opacity-50">|</span>
            <a href="tel:19002026" className="top-bar-hotline">
              <i className="fa-solid fa-phone text-gold me-1"></i>1900 2026
            </a>
          </div>
        </div>
      </div>

      {/* Main Artisanal Navigation Bar */}
      <nav className="navbar navbar-expand-lg navbar-dark navbar-luxury sticky-top">
        <div
          className="container-fluid px-3 px-xl-5"
          style={{ maxWidth: '1720px', margin: '0 auto' }}
        >
          <Link className="navbar-brand d-flex align-items-center gap-2" href="/">
            <img
              src={
                theme === 'light'
                  ? '/assets/images/logo_light.svg'
                  : '/assets/images/logo_dark.svg'
              }
              alt="UTECoffe Specialty Roastery"
              style={{ height: '42px', width: 'auto' }}
            />
          </Link>

          <button
            className="navbar-toggler border-gold"
            type="button"
            aria-label="Mở điều hướng"
            onClick={() => setMobileOpen((prev) => !prev)}
          >
            <i className="fa-solid fa-bars text-gold"></i>
          </button>

          <div className={`collapse navbar-collapse ${mobileOpen ? 'show' : ''}`}>
            <ul className="navbar-nav mx-auto mb-2 mb-lg-0 gap-lg-2">
              <li className="nav-item">
                <Link
                  className={`nav-link nav-link-luxury ${activeRoute === 'home' ? 'active text-gold' : ''}`}
                  href="/"
                >
                  Trang Chủ
                </Link>
              </li>
              <li className="nav-item">
                <Link
                  className={`nav-link nav-link-luxury ${activeRoute === 'menu' ? 'active text-gold' : ''}`}
                  href="/menu"
                >
                  Thực Đơn
                </Link>
              </li>
              <li className="nav-item">
                <Link
                  className={`nav-link nav-link-luxury ${activeRoute === 'stores' ? 'active text-gold' : ''}`}
                  href="/stores"
                >
                  Cửa Hàng
                </Link>
              </li>
              <li className="nav-item">
                <a className="nav-link nav-link-luxury" href="/reservation">
                  Đặt Bàn
                </a>
              </li>
              <li className="nav-item">
                <a className="nav-link nav-link-luxury" href="/story">
                  Câu Chuyện
                </a>
              </li>
            </ul>

            <div className="d-flex align-items-center gap-2">
              <button
                type="button"
                onClick={toggleTheme}
                className="btn btn-sm btn-outline-gold rounded-pill px-3"
                title="Đổi giao diện Sáng / Tối"
              >
                <i
                  className={`fa-solid ${theme === 'dark' ? 'fa-sun' : 'fa-moon'} me-1`}
                ></i>
                {theme === 'dark' ? 'Sáng' : 'Tối'}
              </button>
              <a href="/cart" className="btn btn-sm btn-outline-gold rounded-pill px-3">
                <i className="fa-solid fa-bag-shopping me-1"></i> Giỏ Hàng
              </a>
              <a href="/auth/login" className="btn btn-sm btn-gold rounded-pill px-3">
                <i className="fa-solid fa-user me-1"></i> Đăng Nhập
              </a>
            </div>
          </div>
        </div>
      </nav>

      <main className="flex-grow-1">{children}</main>

      {/* Luxury Footer */}
      <footer className="bg-dark-roast border-top border-gold py-5 mt-5">
        <div className="container">
          <div className="row g-4">
            <div className="col-lg-5">
              <img
                src={
                  theme === 'light'
                    ? '/assets/images/logo_light.svg'
                    : '/assets/images/logo_dark.svg'
                }
                alt="UTECoffe Logo"
                style={{ height: '40px', width: 'auto' }}
                className="mb-3"
              />
              <p className="text-secondary small mb-3" style={{ maxWidth: '420px' }}>
                Hệ thống Chuỗi Cà Phê Rang Mộc Thủ Công &amp; Trà Đặc Sản Nguyên Bản từ
                cao nguyên Cầu Đất 1.600m — Trải nghiệm nhanh trên Vercel Edge CDN kết nối
                đồng bộ cùng máy chủ Spring Boot &amp; KDS thời gian thực.
              </p>
              <span className="badge bg-espresso text-gold border border-gold px-3 py-2">
                <i className="fa-solid fa-server me-2"></i>
                Trạng thái Backend:{' '}
                {backendStatus === 'online'
                  ? 'Trực tuyến (200 OK)'
                  : backendStatus === 'checking'
                    ? 'Đang kiểm tra kết nối...'
                    : 'Đang khởi động nền (Render)'}
              </span>
            </div>

            <div className="col-lg-3 col-md-6">
              <h6 className="font-serif text-gold fw-bold mb-3">Khám Phá Nhanh</h6>
              <ul className="list-unstyled d-flex flex-column gap-2 small">
                <li>
                  <Link href="/menu" className="text-secondary text-decoration-none">
                    Thực Đơn Đặc Sản
                  </Link>
                </li>
                <li>
                  <Link href="/stores" className="text-secondary text-decoration-none">
                    Hệ Thống Cửa Hàng
                  </Link>
                </li>
                <li>
                  <a href="/reservation" className="text-secondary text-decoration-none">
                    Đặt Bàn Trực Tuyến
                  </a>
                </li>
                <li>
                  <a href="/orders/tracking" className="text-secondary text-decoration-none">
                    Theo Dõi Đơn Hàng
                  </a>
                </li>
              </ul>
            </div>

            <div className="col-lg-4 col-md-6">
              <h6 className="font-serif text-gold fw-bold mb-3">Chi Nhánh Flagship</h6>
              <ul className="list-unstyled d-flex flex-column gap-2 small text-secondary">
                <li>
                  <i className="fa-solid fa-location-dot text-gold me-2"></i>
                  01 Võ Văn Ngân, TP. Thủ Đức, TP.HCM
                </li>
                <li>
                  <i className="fa-solid fa-location-dot text-gold me-2"></i>
                  68 Lê Lợi, Bến Nghé, Quận 1, TP.HCM
                </li>
                <li>
                  <i className="fa-solid fa-location-dot text-gold me-2"></i>
                  180 Ung Văn Khiêm, Q. Bình Thạnh, TP.HCM
                </li>
              </ul>
            </div>
          </div>

          <hr className="border-gold my-4 opacity-25" />
          <div className="d-flex flex-wrap justify-content-between align-items-center small text-muted">
            <span>© 2026 UTECoffe Specialty Tea &amp; Coffee Roastery. All rights reserved.</span>
            <span>Vercel Edge Storefront + Spring Boot 3.3.5 Backend</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
