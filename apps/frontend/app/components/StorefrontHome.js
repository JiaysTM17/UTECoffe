'use client';

import Link from 'next/link';
import { useEffect, useMemo, useState } from 'react';
import SiteChrome from './SiteChrome';
import {
  CURATED_PRODUCTS,
  CURATED_STORES,
  FEATURED_CATEGORIES,
  formatVnd,
} from '../lib/catalog';

function normalizeProduct(raw) {
  return {
    id: raw.id,
    name: raw.name,
    slug: raw.slug,
    categoryName: raw.category?.name || raw.categoryName || 'Đặc Sản',
    description:
      raw.description ||
      'Hương vị nguyên bản từ hạt Arabica chín cây tuyển chọn, pha thủ công tinh tế.',
    imageUrl: raw.imageUrl || '/assets/images/products/pourover-v60.jpg',
    basePrice: raw.basePrice || 55000,
    isFeatured: Boolean(raw.isFeatured),
  };
}

export default function StorefrontHome() {
  const [products, setProducts] = useState(CURATED_PRODUCTS);
  const [stores, setStores] = useState(CURATED_STORES);
  const [selectedCategory, setSelectedCategory] = useState('ALL');
  const [liveSynced, setLiveSynced] = useState(false);

  useEffect(() => {
    let active = true;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 5000);

    Promise.allSettled([
      fetch('/api/products', { signal: controller.signal, cache: 'no-store' }).then((r) =>
        r.ok ? r.json() : null
      ),
      fetch('/api/stores', { signal: controller.signal, cache: 'no-store' }).then((r) =>
        r.ok ? r.json() : null
      ),
    ])
      .then(([prodRes, storeRes]) => {
        if (!active) return;
        const prodList = prodRes.status === 'fulfilled' ? prodRes.value?.data : null;
        if (Array.isArray(prodList) && prodList.length > 0) {
          setProducts(prodList.slice(0, 12).map(normalizeProduct));
          setLiveSynced(true);
        }
        const storeList = storeRes.status === 'fulfilled' ? storeRes.value?.data : null;
        if (Array.isArray(storeList) && storeList.length > 0) {
          setStores(storeList);
        }
      })
      .finally(() => clearTimeout(timeout));

    return () => {
      active = false;
      clearTimeout(timeout);
      controller.abort();
    };
  }, []);

  const displayedProducts = useMemo(() => {
    if (selectedCategory === 'ALL') return products.slice(0, 8);
    return products.filter((p) =>
      p.categoryName.toLowerCase().includes(selectedCategory.toLowerCase())
    );
  }, [products, selectedCategory]);

  return (
    <SiteChrome activeRoute="home">
      {/* Cinematic Hero Section */}
      <section className="hero-luxury py-5 position-relative">
        <div className="container py-lg-5">
          <div className="row align-items-center g-5">
            <div className="col-lg-7">
              <div
                className="d-inline-flex align-items-center gap-2 px-3 py-1 rounded-2 mb-3 border border-gold"
                style={{ background: 'var(--gold-subtle)' }}
              >
                <i className="fa-solid fa-sparkles text-gold small"></i>
                <span className="text-gold font-body small fw-medium">
                  Di sản Cà phê &amp; Trà Đặc sản Nguyên bản
                </span>
              </div>
              <h1
                className="display-3 fw-bold font-serif mb-3 text-primary"
                style={{ lineHeight: 1.15 }}
              >
                Nghệ Thuật Rang Mộc &amp; Tách Cà Phê Hoàn Hảo
              </h1>
              <p className="lead text-secondary mb-4 pe-lg-4" style={{ fontWeight: 300 }}>
                Tận hưởng tinh hoa từ độ cao 1.600m cao nguyên Cầu Đất. Mỗi hạt cà phê tại
                UTECoffe được tuyển chọn kỹ lưỡng, rang mộc thủ công từng mẻ nhỏ để lưu giữ
                trọn vẹn dải hương hoa quả phong phú và hậu vị ngọt sâu.
              </p>
              <div className="d-flex flex-wrap gap-3 mb-5">
                <Link href="/menu" className="btn btn-gold">
                  <i className="fa-solid fa-mug-hot me-1"></i> Khám Phá Thực Đơn
                </Link>
                <a href="/reservation" className="btn btn-outline-gold">
                  <i className="fa-solid fa-calendar-check me-1"></i> Đặt Bàn Thưởng Thức
                </a>
              </div>

              {/* Roastery Highlights Strip */}
              <div className="row g-3 pt-4 border-top border-gold">
                <div className="col-sm-4 col-6">
                  <div className="hero-stat-card">
                    <h3 className="font-serif text-gold fw-bold mb-1">85+ SCA</h3>
                    <div
                      className="text-secondary text-uppercase font-accent fw-semibold"
                      style={{ fontSize: '0.75rem', letterSpacing: '0.08em' }}
                    >
                      Điểm Cupping Đặc Sản
                    </div>
                  </div>
                </div>
                <div className="col-sm-4 col-6">
                  <div className="hero-stat-card">
                    <h3 className="font-serif text-gold fw-bold mb-1">1.600m</h3>
                    <div
                      className="text-secondary text-uppercase font-accent fw-semibold"
                      style={{ fontSize: '0.75rem', letterSpacing: '0.08em' }}
                    >
                      Độ Cao Cầu Đất Terroir
                    </div>
                  </div>
                </div>
                <div className="col-sm-4 col-6">
                  <div className="hero-stat-card">
                    <h3 className="font-serif text-gold fw-bold mb-1">03</h3>
                    <div
                      className="text-secondary text-uppercase font-accent fw-semibold"
                      style={{ fontSize: '0.75rem', letterSpacing: '0.08em' }}
                    >
                      Cửa Hàng Flagship
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div className="col-lg-5 text-center">
              <div className="position-relative d-inline-block">
                <div className="card-luxury p-3 shadow-md rounded-3">
                  <img
                    src="/assets/images/products/pourover-v60.jpg"
                    alt="UTECOFFE Signature Pour Over"
                    className="img-fluid rounded-3"
                    style={{ maxHeight: '480px', objectFit: 'cover' }}
                  />
                </div>
                <div
                  className="badge-luxury-tag px-3 py-1.5 small shadow-sm"
                  style={{ top: '14px', right: '14px', left: 'auto' }}
                >
                  <i className="fa-solid fa-award text-gold me-1"></i> Artisanal Roasters
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Signature Seasonal Menu Highlights */}
      <section className="py-5 bg-dark-roast">
        <div className="container py-4">
          <div className="section-title-wrap">
            <span className="section-subtitle">Bộ Sưu Tập Tuyển Chọn</span>
            <h2 className="section-title">Thức Uống Đặc Sản Nổi Bật</h2>
            <div className="gold-divider"></div>
            <div className="d-flex flex-wrap justify-content-center gap-2 mt-4">
              {FEATURED_CATEGORIES.map((cat) => (
                <button
                  key={cat.key}
                  type="button"
                  onClick={() => setSelectedCategory(cat.key)}
                  className={`btn btn-sm rounded-pill px-3 ${
                    selectedCategory === cat.key ? 'btn-gold' : 'btn-outline-gold'
                  }`}
                >
                  {cat.label}
                </button>
              ))}
            </div>
            {liveSynced && (
              <p className="text-gold small mt-3 mb-0">
                <i className="fa-solid fa-bolt me-1"></i> Đã đồng bộ trực tiếp từ kho thực
                đơn Backend
              </p>
            )}
          </div>

          <div className="row g-4">
            {displayedProducts.map((prod) => (
              <div className="col-lg-3 col-md-6" key={prod.slug || prod.id}>
                <div className="card card-luxury h-100 d-flex flex-column">
                  <a
                    href={`/menu/${prod.slug}`}
                    className="product-image-container d-block text-decoration-none position-relative"
                    title={`${prod.name} - Khám phá chi tiết`}
                  >
                    <img src={prod.imageUrl} alt={prod.name} />
                    {prod.isFeatured && (
                      <span className="badge-luxury-tag">
                        <i className="fa-solid fa-star text-gold me-1"></i> Bán Chạy
                      </span>
                    )}
                  </a>
                  <div className="card-body p-4 d-flex flex-column flex-grow-1">
                    <div className="d-flex justify-content-between align-items-start mb-2">
                      <span
                        className="text-gold font-accent small text-uppercase"
                        style={{ letterSpacing: '0.08em' }}
                      >
                        {prod.categoryName}
                      </span>
                      <span className="badge bg-espresso text-secondary small border border-gold">
                        <i className="fa-solid fa-fire-flame-curved me-1 text-gold"></i> Rang
                        Mộc
                      </span>
                    </div>
                    <h5
                      className="font-serif fw-bold mb-2"
                      style={{
                        minHeight: '2.85rem',
                        display: '-webkit-box',
                        WebkitLineClamp: 2,
                        WebkitBoxOrient: 'vertical',
                        overflow: 'hidden',
                      }}
                    >
                      <a
                        href={`/menu/${prod.slug}`}
                        className="text-primary text-decoration-none hover-gold"
                      >
                        {prod.name}
                      </a>
                    </h5>
                    <p
                      className="text-secondary small mb-3"
                      style={{
                        minHeight: '2.85rem',
                        display: '-webkit-box',
                        WebkitLineClamp: 2,
                        WebkitBoxOrient: 'vertical',
                        overflow: 'hidden',
                      }}
                    >
                      {prod.description}
                    </p>
                    <div className="mt-auto pt-3 border-top border-gold d-flex justify-content-between align-items-center">
                      <span className="font-serif fw-bold fs-5 text-gold">
                        {formatVnd(prod.basePrice)}
                      </span>
                      <a
                        href={`/menu/${prod.slug}`}
                        className="btn btn-sm btn-outline-gold rounded-pill px-3"
                      >
                        Chọn Món
                      </a>
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <div className="text-center mt-5">
            <Link href="/menu" className="btn btn-gold px-4">
              <i className="fa-solid fa-book-open me-2"></i> Xem Toàn Bộ Thực Đơn &amp; Bánh
              Pháp
            </Link>
          </div>
        </div>
      </section>

      {/* Flagship Store Network */}
      <section className="py-5">
        <div className="container py-3">
          <div className="section-title-wrap">
            <span className="section-subtitle">Không Gian Trải Nghiệm</span>
            <h2 className="section-title">Hệ Thống Cửa Hàng Flagship</h2>
            <div className="gold-divider"></div>
          </div>

          <div className="row g-4">
            {stores.map((s) => (
              <div className="col-lg-4 col-md-6" key={s.id || s.name}>
                <div className="card card-luxury h-100 p-4">
                  <div className="d-flex justify-content-between align-items-center mb-3">
                    <span className="badge bg-espresso text-gold border border-gold px-3 py-1">
                      Đang Mở Cửa
                    </span>
                    <span className="small text-secondary">
                      <i className="fa-regular fa-clock text-gold me-1"></i>
                      {s.openingTime || '07:00'} - {s.closingTime || '22:30'}
                    </span>
                  </div>
                  <h4 className="font-serif fw-bold text-primary mb-2">{s.name}</h4>
                  <p className="text-secondary small mb-3">
                    <i className="fa-solid fa-location-dot text-gold me-2"></i>
                    {s.address}
                  </p>
                  {s.highlight && (
                    <p className="text-gold small mb-4">
                      <i className="fa-solid fa-sparkles me-2"></i>
                      {s.highlight}
                    </p>
                  )}
                  <div className="mt-auto d-flex gap-2">
                    <a href="/reservation" className="btn btn-sm btn-gold flex-grow-1">
                      Đặt Bàn Ngay
                    </a>
                    <Link href="/stores" className="btn btn-sm btn-outline-gold">
                      Chi Tiết
                    </Link>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>
    </SiteChrome>
  );
}
