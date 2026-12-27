# UTECoffe Frontend (Vercel Edge Layer)

Next.js chuyển tiếp các trang động đến Spring Boot trên Render. Tệp trong `public/assets` được phục vụ trực tiếp từ Vercel.

## Kiểm tra kết nối

| Đường dẫn | Ý nghĩa |
| --- | --- |
| `/api/health` | Kiểm tra ứng dụng Next.js. Phản hồi UP không xác nhận Spring Boot hoạt động. |
| `/api/keep-alive` | Chờ tối đa 8 giây cho phản hồi từ Render. Kiểm tra trường JSON `keepAlive` vì HTTP 200 cũng có thể đi kèm trạng thái `waking`. |
| `/ping` | Backend trả HTTP 200 với PONG và thông tin phiên bản khi đã sẵn sàng. |

Với yêu cầu GET nhận HTML, middleware chờ tối đa 4,5 giây để kiểm tra backend. Khi chưa kết nối được, trang chờ giữ nguyên URL, giãn khoảng cách giữa các lần thử lại tới 15 giây và tạm dừng khi tab bị ẩn. Nút **Thử kết nối ngay** cho phép kiểm tra lại sớm hơn.

Lịch kiểm tra định kỳ do [GitHub Actions](../../.github/workflows/keep-alive.yml) cấu hình mỗi 5 phút. Nếu trang chờ kéo dài, đối chiếu phản hồi của ba đường dẫn trên và xem nhật ký triển khai của Render.

## Kiểm thử cục bộ

Từ thư mục `apps/frontend`, dùng Node.js 22 trở lên.

```sh
npm ci --prefix . --workspaces=false
node --test tests/*.test.mjs
npm run build --prefix . --workspaces=false
```

## 📦 Triển khai lên Vercel
1. Đăng nhập vào [vercel.com](https://vercel.com).
2. Bấm **Add New** -> **Project** -> Chọn kho mã nguồn `UTECoffe`.
3. Trong phần **Project Settings**:
   - **Root Directory:** Chọn `apps/frontend`
   - **Framework Preset:** `Next.js`
4. Biến môi trường (Environment Variables):
   - `BACKEND_URL`: `https://utecoffe-platform.onrender.com`
5. Bấm **Deploy**.
6. Gắn tên miền `utecoffe.io.vn` vào mục **Settings -> Domains** trên Vercel.
