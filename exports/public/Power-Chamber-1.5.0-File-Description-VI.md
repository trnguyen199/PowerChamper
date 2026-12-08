# Power Chamber 1.5.0 — Fabric 1.21.1

**File cài đặt:** `Power-Chamber-1.21.1-1.5.0.jar`

Power Chamber 1.5.0 mang khẩu shotgun năng lượng hai nòng vào Minecraft Java 1.21.1. Giữ chuột phải để hút năng lượng, theo dõi thanh nạp xanh → vàng → đỏ, rồi thả để bắn. Nạp đủ 9 giây mở khóa phát toàn lực với sát thương cơ bản gấp 10 lần phát thường.

## Nội dung bản phát hành

- Tên mod và tên súng thống nhất là **Power Chamber**.
- ID mod: `powerchamber`.
- ID súng: `powerchamber:power_chamber`.
- Lệnh quản lý cấp súng: `/powerchamber level`.
- 6 cấp sức mạnh, mặc định là cấp 4. Phát toàn lực có bán kính 100 block ở cấp 4 và 160 block ở cấp 6.
- Mô hình súng 3D, hiệu ứng hút năng lượng, zoom khi nạp, khói nổ và âm dội sau vụ nổ.

## Yêu cầu và cài đặt

- **Minecraft:** Java Edition 1.21.1.
- **Mod loader:** Fabric Loader 0.16.5 trở lên.
- **Thư viện:** Fabric API dành cho Minecraft 1.21.1.
- **Java:** 21.

Chép `Power-Chamber-1.21.1-1.5.0.jar` và Fabric API vào thư mục `mods`, rồi khởi động bằng hồ sơ Fabric 1.21.1. Khi chơi multiplayer, cài ở cả server và máy người chơi. Dùng file `.jar` nêu trên để chơi; file có hậu tố `-sources.jar` chứa mã nguồn.

## Bắt đầu nhanh

Lấy súng trong tab **Combat** của Creative hoặc nhập:

```mcfunction
/give @s powerchamber:power_chamber
```

Cầm súng và sử dụng chuột phải:

| Chức năng | Thao tác |
| --- | --- |
| Bắn nhanh | Nhấn rồi thả chuột phải, tạo vụ nổ bán kính 5 block. |
| Nạp một phần | Giữ chuột phải và thả trước 9 giây; bán kính tăng theo mức nạp và cấp súng. |
| Bắn toàn lực | Giữ đủ 9 giây rồi thả để bắn với sát thương cơ bản gấp 10 lần phát thường. |
| Giữ trạng thái đầy | Tiếp tục giữ sau 9 giây để chờ thời điểm bắn. |
| Hủy nạp | Đổi sang vật phẩm khác trước khi khai hỏa. |

Thanh năng lượng tự hiển thị cấp, phần trăm nạp, thời gian và bán kính nổ. Zoom, màu lõi, hiệu ứng hút năng lượng, giật lùi, khói nổ và âm dội hoạt động tự động. Thời gian hồi là **0,6 giây** cho phát thường hoặc nạp một phần và **3 giây** cho phát toàn lực.

## Các lệnh trong game

| Lệnh | Chức năng |
| --- | --- |
| `/give @s powerchamber:power_chamber` | Nhận súng mới, mặc định cấp 4. |
| `/powerchamber level` | Xem cấp và bán kính nổ của súng đang cầm. |
| `/powerchamber level 1` | Đặt súng đang cầm thành cấp 1, có bán kính nhỏ nhất. |
| `/powerchamber level 2` | Đặt súng đang cầm thành cấp 2. |
| `/powerchamber level 6` | Đặt súng đang cầm thành cấp 6. |
| `/powerchamber level 6 Steve` | Đặt súng Steve đang cầm thành cấp 6. |

Cần bật cheats hoặc có quyền **OP mức 2 trở lên**. Cấp hợp lệ là **1–6**. Người chơi được xem hoặc đổi cấp phải cầm Power Chamber ở **tay chính**. Thay `Steve` bằng tên người chơi đang online.

## Giảm tải cho máy yếu

Việc phá địa hình được chia thành nhiều đợt, không sinh đồ rơi từ block hoặc đồ chứa bị phá và không tự tải chunk mới để phá block. Vụ nổ lớn vẫn có thể làm máy yếu giật hoặc khiến thế giới phản hồi chậm.

- Dùng `/powerchamber level 1` hoặc `/powerchamber level 2`, rồi ưu tiên bắn nhanh hoặc nạp dưới 9 giây. Cấp 1 nạp một phần có bán kính tối đa 20 block; nạp đầy vẫn đạt 50 block.
- Chờ vụ nổ trước xử lý xong, hạn chế nhiều phát toàn lực cùng lúc và tránh cấp 5–6 trên máy yếu.
- Nếu tụt FPS, thử **Options → Video Settings** với **Graphics: Fast**, **Render Distance: 6 chunks**, **Simulation Distance: 5 chunks** khi chơi đơn, **Particles: Decreased/Minimal** và **Clouds: Off**. Trên server, khoảng mô phỏng còn do server quyết định.

Đây là cấu hình ban đầu để thử, hiệu quả tùy máy. Điều chỉnh video chủ yếu giảm tải hiển thị; một số khói nổ được ưu tiên hiển thị nên giảm Particles không tắt hết khói. Phiên bản này chưa có chế độ hoặc lệnh **Low End** riêng. Tham khảo thêm [hỗ trợ hiệu năng Java Edition của Minecraft](https://help.minecraft.net/hc/en-us/articles/4409137348877).

## Khi cập nhật từ bản cũ

Thay file mod cũ bằng bản Power Chamber mới và chỉ giữ một phiên bản trong thư mục `mods`. Bản 1.5.0 đổi ID súng sang `powerchamber:power_chamber`; súng lưu từ các bản trước cần được cấp lại bằng lệnh `/give` ở trên, rồi đặt lại cấp, ví dụ `/powerchamber level 4`.

Vụ nổ phá địa hình, có thể gây sát thương cho người bắn và không tạo vật phẩm rơi từ block bị phá.
