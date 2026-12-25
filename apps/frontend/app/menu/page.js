'use client';

import { useEffect, useMemo, useState } from 'react';
import SiteChrome from '../components/SiteChrome';
import {
  CURATED_PRODUCTS,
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

export default function MenuPage() {
  const [products, setProducts] = useState(CURATED_PRODUCTS);
  const [category, setCategory] = useState('ALL');
  const [query, setQuery] = useState('');
  const [liveCount, setLiveCount] = useState(0);

  useEffect(() => {
    let active = true;
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 5000);

    fetch('/api/products', { signal: ctrl.signal, cache: 'no-store' })
      .then((r) => (r.ok ? r.json() : null))
      .then((payload) => {
        if (!active) return;
        const list = payload?.data;
        if (Array.isArray(list) && list.length > 0) {
          setProducts(list.map(normalizeProduct));
          setLiveCount(list.length);
        }
      })
      .catch(() => {})
      .finally(() => clearTimeout(timer));

    return () => {
      active = false;
      clearTimeout(timer);
      ctrl.abort();
    };
  }, []);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return products.filter((item) => {
      const catOk =
        category === 'ALL' ||
        item.categoryName.toLowerCase().includes(category.toLowerCase());
      const qOk =
        !q ||
        item.name.toLowerCase().includes(q) ||
        item.description.toLowerCase().includes(q);
      return catOk && qOk;
    });
  }, [products, category, query]);

  return (
    <SiteChrome activeRoute="menu">
      <section className="py-5">
        <div className="container py-3">
          <div className="section-title-wrap mb-4">
            <span className="section-subtitle">Artisanal Collection</span>
            <h1 className="section-title">Thực Đơn UTECoffe Roastery</h1>
            <div className="gold-divider"></div>
            {liveCount > 0 && (
              <p className="text-gold small mt-2 mb-0">
                Đang hiển thị {liveCount} món đồng bộ trực tiếp từ Backend
              </p>
            )}
          </div>

          <div className="row g-3 align-items-center mb-4">
            <div className="col-lg-7 d-flex flex-wrap gap-2">
              {FEATURED_CATEGORIES.map((cat) => (
                <button
                  key={cat.key}
                  type="button"
                  onClick={() => setCategory(cat.key)}
                  className={`btn btn-sm rounded-pill px-3 ${
                    category === cat.key ? 'btn-gold' : 'btn-outline-gold'
                  }`}
                >
                  {cat.label}
                </button>
              ))}
            </div>
            <div className="col-lg-5">
              <input
                type="search"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Tìm Pour-Over, Trà Sen, Cheesecake..."
                className="form-control bg-dark text-light border-gold"
              />
            </div>
          </div>

          <div className="row g-4">
            {filtered.map((prod) => (
              <div className="col-lg-3 col-md-6" key={prod.slug || prod.id}>
                <div className="card card-luxury h-100 d-flex flex-column">
                  <a
                    href={`/menu/${prod.slug}`}
                    className="product-image-container d-block text-decoration-none position-relative"
                  >
                    <img src={prod.imageUrl} alt={prod.name} />
                    {prod.isFeatured && (
                      <span className="badge-luxury-tag">
                        <i className="fa-solid fa-star text-gold me-1"></i> Đặc Sản
                      </span>
                    )}
                  </a>
                  <div className="card-body p-4 d-flex flex-column flex-grow-1">
                    <span className="text-gold font-accent small text-uppercase mb-2">
                      {prod.categoryName}
                    </span>
                    <h5 className="font-serif fw-bold mb-2">
                      <a
                        href={`/menu/${prod.slug}`}
                        className="text-primary text-decoration-none hover-gold"
                      >
                        {prod.name}
                      </a>
                    </h5>
                    <p className="text-secondary small mb-3">{prod.description}</p>
                    <div className="mt-auto pt-3 border-top border-gold d-flex justify-content-between align-items-center">
                      <span className="font-serif fw-bold fs-5 text-gold">
                        {formatVnd(prod.basePrice)}
                      </span>
                      <a
                        href={`/menu/${prod.slug}`}
                        className="btn btn-sm btn-outline-gold rounded-pill px-3"
                      >
                        Tùy Chỉnh &amp; Đặt
                      </a>
                    </div>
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
