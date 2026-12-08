# Power Chamber

**Shotgun năng lượng hai nòng với cơ chế nạp 9 giây, 6 cấp sức mạnh và vùng nổ hình cầu.**

Power Chamber mang đến một khẩu shotgun 3D có thể hút năng lượng từ xung quanh, tích lực trong lõi rồi giải phóng bằng một phát bắn công phá. Bạn có thể bắn nhanh, nạp một phần hoặc chờ đủ 9 giây để khai hỏa toàn lực. Mỗi khẩu súng có cấp riêng, cho phép điều chỉnh sức phá phù hợp với cách chơi hoặc sự kiện trên server.

## Điểm nổi bật

- **Hai nòng, mô hình 3D:** thân súng lớn cùng lõi năng lượng đổi màu theo mức nạp.
- **Nạp năng lượng theo thời gian:** thanh năng lượng chuyển từ xanh sang vàng rồi đỏ; thời gian nạp và bán kính nổ hiển thị ngay trên màn hình.
- **6 cấp sức mạnh:** phát toàn lực có bán kính từ 50 đến 160 block tùy cấp. Súng mới mặc định ở cấp 4, với bán kính toàn lực 100 block.
- **Vụ nổ hình cầu:** phá địa hình theo khoảng cách tới tâm va chạm, tạo miệng hố tròn và lòng hố cong.
- **Hiệu ứng khi nạp và khai hỏa:** các luồng năng lượng xoắn quanh người, góc nhìn zoom nhẹ khi nạp, khói đen lan rộng cùng tiếng nổ và âm dội.
- **Không cần đạn:** cầm súng, tích năng lượng và thả chuột phải để bắn.

## Cách sử dụng

1. Cầm **Power Chamber** trên tay.
2. Nhấn rồi thả chuột phải để bắn nhanh, với bán kính nổ 5 block.
3. Giữ chuột phải để nạp. Thả trước 9 giây để bắn theo mức năng lượng đã tích.
4. Giữ đủ **9 giây**, sau đó thả để bắn toàn lực. Phát này có sát thương cơ bản gấp **10 lần** phát thường.
5. Bạn có thể tiếp tục giữ sau khi nạp đầy để chờ thời điểm khai hỏa. Đổi sang vật phẩm khác để hủy nạp.

Thời gian hồi là **0,6 giây** cho phát thường hoặc nạp một phần, và **3 giây** cho phát toàn lực.

Các chức năng hỗ trợ hoạt động tự động khi dùng súng:

| Chức năng | Cách sử dụng |
| --- | --- |
| Thanh năng lượng | Giữ chuột phải để xem cấp súng, phần trăm nạp, thời gian và bán kính nổ hiện tại. |
| Màu lõi và hiệu ứng hút năng lượng | Tiếp tục nạp để thấy năng lượng chuyển xanh → vàng → đỏ. |
| Zoom khi nạp | Góc nhìn tự thu hẹp nhẹ khi nạp, rồi trở lại khi thả hoặc hủy nạp. |
| Giật lùi khi bắn | Tự xuất hiện khi khai hỏa; phát toàn lực có lực giật mạnh hơn. |
| Khói, chớp nổ và âm dội | Tự phát khi đạn va chạm và phát nổ. |

Các hiệu ứng trên không cần phím bật riêng. Lệnh đổi cấp được hướng dẫn bên dưới.

## Các cấp sức mạnh

Các con số dưới đây là **bán kính**, tính bằng block.

| Cấp súng | Nạp dưới 9 giây | Nạp đủ 9 giây |
| --- | --- | --- |
| 1 | 5 → 20 | 50 |
| 2 | 5 → 25 | 60 |
| 3 | 5 → 30 | 80 |
| 4 — mặc định | 5 → 30 | 100 |
| 5 | 5 → 40 | 130 |
| 6 | 5 → 50 | 160 |

Cấp được lưu riêng trên từng khẩu súng. Viên đạn đã bắn giữ cấp và mức năng lượng của phát bắn đó.

## Cách lấy súng

Bạn có thể lấy súng trong tab **Combat** của Creative, chế tạo trong bàn chế tạo hoặc dùng lệnh:

```mcfunction
/give @s powerchamber:power_chamber
```

Công thức chế tạo:

| | | |
| --- | --- | --- |
| Trống | Phôi sắt | Phôi sắt |
| Redstone | Phôi netherite | Phôi sắt |
| Phôi netherite | Trống | Trống |

## Hướng dẫn lệnh

Các lệnh cần bật cheats trong chơi đơn hoặc có quyền **OP mức 2 trở lên** trên server. Với lệnh xem hoặc đổi cấp, người chơi được thao tác phải cầm Power Chamber ở **tay chính**.

| Lệnh | Công dụng |
| --- | --- |
| `/give @s powerchamber:power_chamber` | Nhận một khẩu súng ở cấp mặc định là 4. |
| `/powerchamber level` | Xem cấp và bán kính nổ của súng đang cầm. |
| `/powerchamber level 1` | Đặt súng đang cầm thành cấp 1, có bán kính nhỏ nhất. |
| `/powerchamber level 2` | Đặt súng đang cầm thành cấp 2. |
| `/powerchamber level 6` | Đặt súng đang cầm thành cấp tối đa là 6. |
| `/powerchamber level 6 Steve` | Đặt khẩu súng Steve đang cầm thành cấp 6. |

Thay số cấp bằng một số nguyên từ **1 đến 6**. Thay `Steve` bằng tên người chơi cần thao tác; người đó phải đang online và cầm súng ở tay chính. Lệnh đổi cấp áp dụng ngay cho khẩu súng đang cầm.

## Cài đặt

Yêu cầu **Minecraft Java Edition 1.21.1**, **Fabric Loader 0.16.5 trở lên**, **Fabric API dành cho 1.21.1** và **Java 21**.

1. Cài Fabric cho Minecraft 1.21.1.
2. Chép file mod Power Chamber và Fabric API vào thư mục `mods`.
3. Khởi động game bằng hồ sơ Fabric.

Khi chơi multiplayer, cài mod và Fabric API ở cả server lẫn máy của người chơi.

## Giảm tải cho máy yếu

Mod xử lý việc phá block **theo nhiều đợt** và dùng chung giới hạn xử lý cho các vụ nổ đang chờ. Block bị phá không tạo đồ rơi, kể cả đồ trong rương bị phá; việc phá địa hình không tự tải thêm chunk chưa được nạp. Những cơ chế này giúp hạn chế công việc dồn vào một lúc, nhưng vụ nổ lớn vẫn có thể gây giật hoặc làm thế giới phản hồi chậm trên máy yếu.

Để giảm khối lượng phá địa hình:

1. Cầm súng ở tay chính và dùng `/powerchamber level 1` hoặc `/powerchamber level 2`.
2. Ưu tiên bắn nhanh hoặc thả trước 9 giây. Ở cấp 1, nạp một phần có bán kính tối đa 20 block, trong khi nạp đầy vẫn tạo vụ nổ bán kính 50 block.
3. Chờ vụ nổ trước xử lý xong rồi mới bắn tiếp; hạn chế nhiều người khai hỏa toàn lực cùng lúc.
4. Tránh dùng cấp 5–6 cho các phát toàn lực trên máy yếu, vì bán kính nổ lần lượt là 130 và 160 block.

Nếu bị tụt FPS, vào **Options → Video Settings**. Có thể bắt đầu thử với các thiết lập sau, rồi điều chỉnh theo máy:

| Thiết lập | Giá trị để thử |
| --- | --- |
| Graphics | Fast |
| Render Distance | 6 chunks |
| Simulation Distance | 5 chunks khi chơi đơn; trên server, khoảng mô phỏng còn do server quyết định. |
| Particles | Decreased hoặc Minimal |
| Clouds | Off |

Các thiết lập video chủ yếu giảm tải hiển thị; việc tính toán phá block vẫn diễn ra ở server hoặc thế giới chơi đơn. Một số hiệu ứng khói của mod được ưu tiên hiển thị, nên giảm **Particles** không bảo đảm tắt hết khói. Bản hiện tại chưa có menu, lệnh hoặc chế độ **Low End** riêng.

Minecraft cũng hướng dẫn điều chỉnh video khi gặp vấn đề hiệu năng trong [trang hỗ trợ Java Edition](https://help.minecraft.net/hc/en-us/articles/4409137348877). Các giá trị trên là điểm bắt đầu để thử, hiệu quả thực tế phụ thuộc cấu hình máy và số vụ nổ.

## Đặc điểm vụ nổ

Vụ nổ phá địa hình và có thể gây sát thương cho cả người bắn nếu đứng trong phạm vi ảnh hưởng. Block bị phá không rơi vật phẩm; bedrock và các block bất hoại được giữ lại. Sát thương thực tế còn phụ thuộc giáp, hiệu ứng và luật chơi của Minecraft.
