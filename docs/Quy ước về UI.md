# Hướng Dẫn Tái Cấu Trúc & Quy Ước Thiết Kế Package UI (Java Swing)

> **Tài liệu đặc tả kỹ thuật dành riêng cho việc chuẩn hóa tầng Giao diện (GUI)**  
> **Mục tiêu cốt lõi:** Chuyển đổi file nguyên khối `GameUI.java` (~4.600 dòng) sang kiến trúc **MVC (Model - View - Controller)** chuẩn mực môn OOP; xóa bỏ hoàn toàn tình trạng trùng lặp logic game (Duplicate Engine) và kết nối trực tiếp với Core Engine đã hoàn thiện của dự án.

---

## 1. Vấn Đề Hiện Tại Của `GameUI.java` Cần Khắc Phục

1. **Vi phạm nguyên tắc Single Responsibility (Tạo ra "God Class"):**
   * Một file duy nhất đang gánh quá nhiều trách nhiệm: vừa nạp ảnh, vừa tự vẽ hình học (hơn 700 dòng code đồ họa trong `CardArtGenerator`), vừa tính tọa độ pixel bàn cờ, vừa timer animation xúc xắc/nhảy ô, vừa bắt click chuột modal, lại vừa... **tự viết lại luật chơi**.
2. **Duplicate Game Logic (Tự tạo Engine thứ hai trong `DemoState`):**
   * UI đang tự quản lý trạng thái riêng (`domainPlayers`, `currentTurnIndex`, `turnNumber`) thay vì dùng `GameController`.
   * Tự viết lại hàm giải quyết nợ và phá sản (`resolveDebtShortageUI`) trong khi `GameController.resolveDebtShortage()` đã được cài đặt cực kỳ chuẩn mực và kiểm thử kỹ lưỡng.
3. **Phát sinh lỗi nghiệp vụ do không dùng Core:**
   * Tiêu biểu tại dòng ~1315: gọi `cardSq.applyEffect(activeP, state.domainPlayers, null)` (truyền `board = null`), khiến toàn bộ các lá bài Cơ Hội/Khí Vận cần tương tác bàn cờ (tìm Ga gần nhất x2 tiền thuê, Tiện ích x10 điểm xúc xắc, đi lùi 3 ô) **bị mất sạch hiệu ứng đặc biệt**.
   * Bỏ quên package [`ProjectOop.trade`](../trade): Chưa tận dụng bộ xác thực `TradeValidator` và thực thi nguyên tử `TradeExecutor` đã viết sẵn.

---

## 2. Kiến Trúc Mục Tiêu Package `ProjectOop.ui` (Mô Hình MVC)

Package `ui` sẽ đóng vai trò **View** và **UI-Controller**, giao tiếp trực tiếp với các package **Model/Core Engine** sẵn có:

```text
📂 ProjectOop
 ┣ 📂 ui
 ┃ ┣ 📜 GameWindow.java           # [View Frame] JFrame chính, thanh tiêu đề, chứa các Panel con
 ┃ ┣ 📜 BoardPanel.java           # [View Bàn cờ] Vẽ ảnh nền 40 ô, vẽ nhà/khách sạn, animation nhảy quân cờ
 ┃ ┣ 📜 ControlPanel.java         # [View Thao tác] Cụm nút bấm: Lắc xúc xắc, Mua, Nâng cấp, Trade, Hết lượt
 ┃ ┣ 📜 PlayerInfoPanel.java      # [View Người chơi] Bảng thẻ góc phải: Avatar, tên, số dư $, số tài sản
 ┃ ┣ 📜 DiceAnimationPanel.java   # [View Xúc xắc] Vẽ animation 2 viên xúc xắc xoay và hiệu ứng nổ điểm
 ┃ ┣ 📜 AssetLoader.java          # [Helper Resource] Load & cache hình ảnh (board, token, card assets)
 ┃ ┣ 📜 CardArtGenerator.java     # [Helper Graphics] Chứa toàn bộ code vẽ thẻ bài 2D (cắt từ GameUI sang)
 ┃ ┣ 📂 dialogs                   # [Pop-up Modals] Các hộp thoại tương tác chuẩn JDialog
 ┃ ┃ ┣ 📜 BuyPropertyDialog.java  # Hộp thoại hỏi mua đất/ga/tiện ích
 ┃ ┃ ┣ 📜 CardEventDialog.java    # Hộp thoại hiển thị lá bài vừa rút (Cơ hội / Khí vận)
 ┃ ┃ ┣ 📜 UpgradeHouseDialog.java # Hộp thoại chọn ô đất để xây nhà / khách sạn
 ┃ ┃ ┣ 📜 MortgageDialog.java     # Hộp thoại quản lý thế chấp & chuộc lại đất
 ┃ ┃ ┣ 📜 TradeDialog.java        # Hộp thoại thương lượng giao dịch 2 chiều giữa 2 người chơi
 ┃ ┃ ┗ 📜 JailActionDialog.java   # Hộp thoại 3 lựa chọn ra tù (nộp $50, dùng thẻ, đổ đôi)
 ┃ ┗ 📜 UIController.java         # [Cầu nối] Bắt sự kiện người dùng từ UI, gọi GameController & Model
```

---

## 3. Quy Tắc Tận Dụng Triệt Để Code Cũ (TUYỆT ĐỐI KHÔNG VIẾT LẠI LOGIC)

> [!IMPORTANT]
> **Nguyên tắc vàng:** UI chỉ làm 2 việc: **Hiển thị dữ liệu lên màn hình** và **bắt sự kiện click chuột/nút bấm**. Mọi quyết định thay đổi trạng thái game (trừ tiền, đổi chủ đất, kiểm tra điều kiện, xử lý nợ) **BẮT BUỘC gọi hàm có sẵn của Model và GameController**.

| Nghiệp vụ UI | KHÔNG ĐƯỢC LÀM ❌ | BẮT BUỘC TẬN DỤNG CÓ SẴN ✅ |
| :--- | :--- | :--- |
| **Gieo xúc xắc** | Tự sinh `Math.random()` hay tự gán điểm | Gọi `dice.roll()`, kiểm tra đổ đôi bằng `dice.isDouble()`, kiểm tra 3 lần đôi vào tù bằng `player.handleDiceRoll(dice)`. |
| **Mua tài sản** | Tự trừ tiền `player.deductMoney()` rồi gán `owner` | Gọi `asset.buyAsset(player)`. |
| **Nâng cấp nhà** | Tự viết điều kiện check đủ màu, tự tăng `houseLevel` | Gọi `prop.canUpgrade(player)` để bật/tắt nút xây; khi bấm xây gọi `prop.upgrade(player)`. |
| **Thế chấp / Chuộc đất** | Tự cộng 50% tiền, tự trừ tiền chuộc trong UI | Gọi `asset.canMortgage(player)` / `asset.mortgage(player)` và `asset.unmortgage(player)`. |
| **Thiếu tiền trả nợ / Phá sản** | Tự viết vòng lặp `resolveDebtShortageUI` | Gọi thẳng `gameController.resolveDebtShortage(debtor, shortage, creditor)`. |
| **Rút thẻ bài** | Truyền `null` cho tham số `board` | Gọi `cardSq.applyEffect(player, gameController.getActivePlayers(), gameController.getBoard())`. |
| **Giao dịch (Trade)** | Tự hoán đổi tài sản thủ công | Tạo `TradeOffer`, gọi `TradeValidator.validate(offer)` để lấy thông báo lỗi, gọi `TradeExecutor.executeTrade(offer)`. |

---

## 4. Kế Hoạch Triển Khai Chi Tiết Từng Bước (Refactoring Roadmap)

### Bước 1: Di dời code đồ họa nặng sang Helper (Giảm ngay ~1.500 dòng)
1. **Tạo `ui/CardArtGenerator.java`:**
   * Di chuyển nguyên vẹn `static class CardArtGenerator` (~700 dòng từ dòng 3979 trong `GameUI.java`) sang file này.
   * Để phương thức dạng `public static BufferedImage generateCardImage(...)`.
2. **Tạo `ui/AssetLoader.java`:**
   * Gom `AssetCache`, mảng `TOKEN_FILES`, `UPRIGHT_CARD_FILES` vào đây.
   * Cung cấp các hàm tiện ích: `getBoardImage()`, `getCardImage(int pos)`, `getTokenImage(int playerIndex)`.

### Bước 2: Tách các hộp thoại tương tác sang `ui/dialogs/` (Giảm tiếp ~1.200 dòng)
Thay vì vẽ đè các hình chữ nhật và dùng `Hotspot` tọa độ chuột phức tạp, tách thành các class kế thừa `JDialog`:
* **`BuyPropertyDialog.java`:** Nhận vào `Player` và `AssetSquare`. Nút "Mua" gọi `asset.buyAsset(player)` rồi đóng hộp thoại.
* **`UpgradeHouseDialog.java`:** Lấy danh sách ô đất đủ điều kiện qua `player.getOwnedAssets()`, lọc bằng `prop.canUpgrade(player)`, cho người chơi chọn ô và gọi `prop.upgrade(player)`.
* **`MortgageDialog.java`:** Cho phép chọn ô đất thế chấp (`asset.mortgage()`) hoặc chuộc đất (`asset.unmortgage()`).
* **`TradeDialog.java`:** Giao diện chọn người giao dịch, chọn tài sản, khi bấm "Đồng ý" thì gọi `TradeExecutor.executeTrade(...)`.
* **`JailActionDialog.java`:** 3 nút:
  * Nộp bảo lãnh: `jailSquare.payBail(player)`.
  * Dùng vé ra tù: `jailSquare.useTicketToFree(player)`.
  * Đổ xúc xắc cầu may: lắc `dice.roll()`, nếu đôi thì `player.releaseFromJail()`.

### Bước 3: Tách giao diện bàn cờ (`BoardPanel.java`) và danh sách người chơi (`PlayerInfoPanel.java`)
1. **`BoardPanel.java` (extends `JPanel`):**
   * Chỉ giữ logic vẽ đồ họa: vẽ nền bàn cờ, vẽ 40 ô đất, vẽ cờ nhà/khách sạn trên ô.
   * Giữ lại animation quân cờ nhảy từng bước (`hopStepsRemaining`, `hopProgressTicks`) và timer repaint.
   * Vị trí quân cờ lấy trực tiếp từ `player.getPosition()`.
2. **`PlayerInfoPanel.java` (extends `JPanel`):**
   * Nhận danh sách `List<Player>` từ `GameController`.
   * Vẽ card thông tin từng người: Tên, avatar token, số dư `player.getBalance()`, số tài sản sở hữu `player.getOwnedAssets().size()`, cờ trong tù / phá sản.

### Bước 4: Xóa bỏ `DemoState`, tích hợp `UIController` với `GameController`
* Thay thế `DemoState` bằng đối tượng `GameController` duy nhất.
* Mọi hành động di chuyển lượt tiếp theo:
  1. Người chơi bấm nút **"Đổ Xúc Xắc"** trên `ControlPanel`.
  2. Bắt đầu animation xúc xắc xoay (`DiceAnimationPanel`).
  3. Lấy kết quả điểm, kích hoạt animation nhảy ô trên `BoardPanel`.
  4. Khi dừng chân: gọi `square = board.getSquare(player.getPosition())`. Mở dialog tương ứng nếu là ô đất vô chủ, ô thuế, ô thẻ bài.
  5. Nếu người chơi thiếu tiền thanh toán:
     ```java
     boolean bankrupt = gameController.resolveDebtShortage(debtor, shortage, creditor);
     if (bankrupt) {
         JOptionPane.showMessageDialog(this, debtor.getName() + " đã phá sản và bị loại khỏi trò chơi!");
     }
     ```
  6. Sau khi hoàn thành các tương tác: Nút **"Kết Thúc Lượt"** sáng lên để chuyển sang người chơi kế tiếp qua `gameController.nextPlayer()`.

---

## 5. Tiêu Chuẩn Nghiệm Thu (Definition of Done)
1. Thư mục `ui/` không còn file nào vượt quá **600 dòng code**.
2. Không còn bất kỳ đoạn mã nào tự ý trừ tiền hoặc gán chủ đất thủ công bên trong tầng UI.
3. Chạy được hoàn chỉnh ván cờ từ 2–6 người chơi, hiệu ứng hình ảnh mượt mà, đồng bộ 100% với luật chơi của `GameController`.
