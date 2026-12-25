'use client';

import { useEffect, useState } from 'react';
import SiteChrome from '../components/SiteChrome';
import { CURATED_STORES } from '../lib/catalog';

export default function StoresPage() {
  const [stores, setStores] = useState(CURATED_STORES);

  useEffect(() => {
    let active = true;
    const ctrl = new AbortController();
    const timer = setTimeout(() => ctrl.abort(), 5000);

    fetch('/api/stores', { signal: ctrl.signal, cache: 'no-store' })
      .then((r) => (r.ok ? r.json() : null))
      .then((payload) => {
        if (!active) return;
        const list = payload?.data;
        if (Array.isArray(list) && list.length > 0) {
          setStores(list);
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

  return (
    <SiteChrome activeRoute="stores">
      <section className="py-5">
        <div className="container py-3">
          <div className="section-title-wrap mb-5">
            <span className="section-subtitle">Không Gian Thưởng Thức</span>
            <h1 className="section-title">Hệ Thống Chi Nhánh UTECoffe</h1>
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
                      {s.openingTime || '07:00'} - {s.closingTime || '22:30'}
                    </span>
                  </div>
                  <h4 className="font-serif fw-bold text-primary mb-2">{s.name}</h4>
                  <p className="text-secondary small mb-2">
                    <i className="fa-solid fa-location-dot text-gold me-2"></i>
                    {s.address}
                  </p>
                  {s.phoneNumber && (
                    <p className="text-secondary small mb-4">
                      <i className="fa-solid fa-phone text-gold me-2"></i>
                      {s.phoneNumber}
                    </p>
                  )}
                  <div className="mt-auto">
                    <a href="/reservation" className="btn btn-sm btn-gold w-100">
                      Đặt Bàn Tại Chi Nhánh Này
                    </a>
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
