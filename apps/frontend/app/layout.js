export const metadata = {
  title: 'UTECoffe — Specialty Tea & Coffee Roastery',
  description:
    'Thương hiệu Cà phê rang mộc thủ công & Trà hoa cao cấp UTECoffe từ cao nguyên Cầu Đất 1.600m.',
  icons: {
    icon: '/assets/images/favicon.png',
  },
};

export default function RootLayout({ children }) {
  return (
    <html lang="vi" data-theme="dark">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="" />
        <link
          href="https://fonts.googleapis.com/css2?family=Cormorant+Garamond:ital,wght@0,500;0,600;0,700;1,400&family=Montserrat:wght@400;500;600;700&family=Playfair+Display:ital,wght@0,500;0,600;0,700;1,400&family=Plus+Jakarta+Sans:wght@300;400;500;600;700&display=swap"
          rel="stylesheet"
        />
        <link
          href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css"
          rel="stylesheet"
        />
        <link
          rel="stylesheet"
          href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.5.2/css/all.min.css"
        />
        <link rel="stylesheet" href="/assets/css/luxury.css" />
      </head>
      <body>{children}</body>
    </html>
  );
}
