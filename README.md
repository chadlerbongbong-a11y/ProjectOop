# Cờ Tỉ Phú

![Java](https://img.shields.io/badge/Language-Java%2017%2B-blue)
![Architecture](https://img.shields.io/badge/Architecture-OOP%20%7C%20Component--based-success)
![Status](https://img.shields.io/badge/Status-Playable%20(Core%20%2B%20Swing%20UI)-brightgreen)

Một hệ thống lõi (Core Engine) cho game board game theo phong cách Cờ Tỷ Phú, đã hoàn thiện vòng lặp chơi đầy đủ trên cả **Console (`GameController`)** lẫn **Giao diện đồ họa Java Swing 60 FPS (`ui/GameUI.java`)**. Dự án được thiết kế theo mô hình Hướng đối tượng (OOP) với kiến trúc phân tách cao: mỗi thực thể logic được đóng gói trong package riêng kèm tài nguyên đồ họa (UI/Assets) tương ứng, giúp hệ thống dễ dàng mở rộng, bảo trì và nâng cấp về sau.

---

## Cấu trúc Dự án (Project Structure)

Để tối ưu hóa việc quản lý mã nguồn và tài nguyên hình ảnh, dự án áp dụng cấu trúc **1 Đối tượng = 1 Package** dưới package gốc `ProjectOop`. Mỗi package tự quản lý logic nghiệp vụ và thư mục `assets/` riêng biệt.

```text
📦 ProjectOop
┣ 📜 GameController.java                      # Bộ điều phối trò chơi & vòng lặp Console
┣ 📜 run_game.bat                             # Script biên dịch & khởi chạy bản GUI Swing
┣ 📜 README.md                                # Tổng quan dự án, tiến độ & hướng dẫn chạy
┣ 📜 ARCHITECTURE.md                          # Đặc tả kiến trúc OOP, sơ đồ Class & Sequence
┣ 📂 board                                    # Quản lý bàn cờ 40 ô bản đồ Việt Nam
┃ ┣ 📜 Board.java
┃ ┣ 📜 RULES.md                               # Bộ luật chơi & quy chuẩn thông số Monopoly
┃ ┗ 📂 assets                                 # Ảnh nền bàn cờ (board.png, board_center.png...)
┣ 📂 card                                     # Hệ thống 32 thẻ Cơ Hội & Khí Vận
┃ ┣ 📜 Card.java                              # Abstract Class
┃ ┣ 📜 ActionCard.java                        # Thẻ thực thi hiệu ứng qua CardEffect
┃ ┣ 📜 CardDeck.java                          # Xáo bài, rút bài, hoàn trả bài & Factory 32 lá
┃ ┣ 📜 CardEffect.java                        # Functional Interface (Strategy/Command)
┃ ┣ 📜 CardType.java                          # Enum CHANCE / COMMUNITY_CHEST
┃ ┣ 📜 Quy ước chung về Card.md
┃ ┗ 📂 assets                                 # Ảnh 32 lá bài (CH_01..16, CC_01..16) & template
┣ 📂 dice                                     # Bộ sinh số ngẫu nhiên & luật đổ đôi
┃ ┣ 📜 Dice.java
┃ ┗ 📂 assets                                 # Hình ảnh 6 mặt xúc xắc & sprite sheet
┣ 📂 player                                   # Quản lý người chơi & tài sản
┃ ┣ 📜 Player.java
┃ ┗ 📂 assets                                 # Avatar & icon token 6 màu cho người chơi
┣ 📂 square                                   # Hệ thống 40 ô trên bàn cờ (Đa hình)
┃ ┣ 📜 Square.java                            # Abstract Class
┃ ┣ 📜 AssetSquare.java                       # Lớp cha tài sản (mua, thế chấp, chuộc, thuê)
┃ ┣ 📜 PropertySquare.java                    # Ô đất màu (8 ColorGroup, nâng cấp nhà 0-5)
┃ ┣ 📜 RailroadSquare.java                    # 4 ô nhà ga
┃ ┣ 📜 UtilitySquare.java                     # 2 ô tiện ích (Điện lực EVN, Nước sạch Sài Gòn)
┃ ┣ 📜 ColorGroup.java                        # Enum 8 nhóm màu & số lượng ô mỗi nhóm
┃ ┣ 📜 TaxSquare.java                         # Ô Thuế Thu nhập ($200) & Thuế cao cấp ($100)
┃ ┣ 📜 JailSquare.java                        # Ô Thăm tù (10) & Vào tù (30), bảo lãnh & thẻ ra tù
┃ ┣ 📜 CardSquare.java                        # Ô rút bài Cơ Hội / Khí Vận
┃ ┣ 📜 ChanceSquare.java                      # Kế thừa CardSquare (tương thích ngược)
┃ ┣ 📜 GoSquare.java                          # Ô khởi hành GO (0)
┃ ┣ 📜 FreeParkingSquare.java                 # Ô Bãi đỗ xe miễn phí (20)
┃ ┣ 📜 Quy ước chung về Square.md
┃ ┗ 📂 assets                                 # Ảnh 40 ô (cells_40, cells_40_upright) & icon nhà/khách sạn
┣ 📂 trade                                    # Hệ thống thương lượng & giao dịch giữa người chơi
┃ ┣ 📜 TradeOffer.java                        # Đóng gói gói đề nghị giao dịch
┃ ┣ 📜 TradeValidator.java                    # Kiểm tra tính hợp lệ theo luật Monopoly
┃ ┣ 📜 TradeValidationResult.java             # Kết quả & thông báo lỗi kiểm tra
┃ ┗ 📜 TradeExecutor.java                     # Thực thi hoán đổi tài sản nguyên tử (Atomic)
┣ 📂 ui                                       # Giao diện đồ họa Java Swing 60 FPS
┃ ┗ 📜 GameUI.java                            # Màn hình chọn người chơi, tung lượt, bàn cờ & modal
┗ 📂 docs                                     # Tài liệu đặc tả nghiệp vụ chi tiết
  ┣ 📜 GameController.md
  ┣ 📜 Quy ước chung về giao dịch (trade).md
  ┗ 📜 Quy ước chung về phá sản (bankruptcy).md
```

---

## Tiến độ & Tính năng hiện tại

### Đã hoàn thành
- ✅ **Core Engine (Domain OOP):** Hoàn chỉnh các package `board`, `square`, `player`, `dice`, `card`, `trade` độc lập hoàn toàn với I/O.
- ✅ **Bàn cờ Việt Nam 40 ô & 32 thẻ bài:** Đầy đủ 22 tỉnh/thành phố theo 8 `ColorGroup`, 4 ga tàu, 2 tiện ích, 2 ô thuế, nhà tù, bãi đỗ xe, cùng 16 thẻ Cơ Hội và 16 thẻ Khí Vận tuần hoàn.
- ✅ **Luật chơi & Hành động chủ động:** Đổ đôi đi tiếp, vi phạm tốc độ (3 lần đôi liên tiếp vào tù), xử lý ở tù 3 lựa chọn (nộp $50 / dùng thẻ ra tù / đổ đôi), nâng cấp nhà đều tay (1–4 nhà, cấp 5 khách sạn), thế chấp 50% và chuộc lại (+10% phí).
- ✅ **Giao dịch (Trade) & Phá sản (Bankruptcy):** Đàm phán đổi tiền, bất động sản (chặn khi nhóm màu còn nhà) và vé ra tù; tự động thế chấp cưỡng chế khi thiếu nợ trước khi tuyên bố phá sản và chuyển giao/thu hồi tài sản.
- ✅ **Hai chế độ chơi:**
  - **Console (`GameController.java`):** Vòng lặp game đầy đủ với menu hành động cuối lượt.
  - **Swing GUI 60 FPS (`ui/GameUI.java`):** Giao diện bàn cờ hoàn chỉnh từ bước chọn 2–6 người chơi, tung xúc xắc phân định thứ tự đi, hiệu ứng nhảy ô, quản lý tài sản, giao dịch trực quan và tổng kết người chiến thắng.

### Lộ trình mở rộng (Dự kiến)
- 🔲 **Đấu giá tài sản (Auction):** Mở đấu giá công khai khi người chơi từ chối mua ô trống hoặc phá sản do nợ Ngân hàng.
- 🔲 **Bán nhà / Khách sạn (`sellHouse()`):** Cho phép bán lại nhà cho Ngân hàng (50% `houseCost`) khi cần tiền mặt hoặc trước khi thế chấp/phá sản.
- 🔲 **Chuẩn hóa kiến trúc & kiểm thử:** Tách service giải quyết phá sản dùng chung giữa `GameController` và `GameUI`, bổ sung bộ test JUnit tự động và tùy chọn Bot/AI.

---

## Hướng dẫn chạy chương trình

**Yêu cầu:** JDK 17 trở lên. Lưu ý chạy từ thư mục gốc `ProjectOop` (hoặc đặt thư mục cha lên classpath) với encoding UTF-8.

### 1. Chạy Giao diện đồ họa (Swing GUI)
Trên Windows, có thể chạy trực tiếp file script có sẵn:
```bat
run_game.bat
```
Hoặc biên dịch và chạy thủ công (từ thư mục `ProjectOop`):
```powershell
mkdir out -Force
javac -encoding UTF-8 -d out board/*.java card/*.java dice/*.java player/*.java square/*.java trade/*.java GameController.java ui/GameUI.java
java -cp out ProjectOop.ui.GameUI
```

### 2. Chạy phiên bản Console
Sau khi biên dịch như trên, khởi chạy `GameController`:
```powershell
java -cp out ProjectOop.GameController
```

---

## Hệ thống tài liệu kỹ thuật

- [ARCHITECTURE.md](ARCHITECTURE.md) — Kiến trúc tổng thể, sơ đồ Class/Sequence và các nguyên lý OOP đã áp dụng.
- [board/RULES.md](board/RULES.md) — Bộ luật Cờ Tỷ Phú chuẩn và ánh xạ thông số bàn cờ.
- [square/Quy ước chung về Square.md](square/Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20Square.md) — Đặc tả hệ thống 40 ô đa hình.
- [card/Quy ước chung về Card.md](card/Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20Card.md) — Quy ước hệ thống 32 thẻ Cơ Hội & Khí Vận.
- [docs/GameController.md](docs/GameController.md) — Đặc tả luồng điều phối game loop và tương tác.
- [docs/Quy ước chung về phá sản (bankruptcy).md](docs/Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20ph%C3%A1%20s%E1%BA%A3n%20(bankruptcy).md) — Quy ước xử lý nợ, thế chấp cưỡng chế và phá sản.
- [docs/Quy ước chung về giao dịch (trade).md](docs/Quy%20%C6%B0%E1%BB%9Bc%20chung%20v%E1%BB%81%20giao%20d%E1%BB%8Bch%20(trade).md) — Đặc tả nghiệp vụ và kiến trúc package `trade`.
