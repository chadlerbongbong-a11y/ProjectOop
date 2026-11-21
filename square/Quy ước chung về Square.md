# Hướng Dẫn Kỹ Thuật Package Square

Package `ProjectOop.square` quản lý toàn bộ 40 ô trên bàn cờ Monopoly. Mọi loại ô đều kế thừa lớp trừu tượng `Square`.

---

## 1. Nguyên Tắc Cốt Lõi Khi Viết Ô Mới

* **Phân định rõ hiệu ứng bắt buộc và hành động tự chọn:**
* `applyEffect(Player p)`: Chỉ thực hiện những tác động bắt buộc xảy ra ngay khi chân vừa chạm ô (bị trừ thuế, trả tiền thuê, bị bắt vào tù, rút thẻ bài).
* **Hành động chủ động:** Các tương tác như mua đất, nâng cấp nhà, nộp tiền bảo lãnh... phải tách thành các hàm nghiệp vụ riêng như `buyAsset`, `upgrade`, `payBail`. `GameController` hoặc giao diện người dùng sẽ hỏi người chơi trước rồi mới gọi các hàm này.


* **Không đưa I/O vào class:** Tuyệt đối không dùng `Scanner`, không gắn giao diện đồ họa hoặc nhập xuất bàn phím trực tiếp bên trong các ô. Package này chỉ chứa dữ liệu và logic thuần túy.

---

## 2. Trạng Thái Hiện Tại Của Package (Đã hoàn thành 12 lớp/enum + Assets)

* `Square`: Lớp cha trừu tượng lưu vị trí (`position`), tên (`name`) và phương thức trừu tượng `applyEffect(Player p)`.
* `AssetSquare`: Lớp cha của các ô có thể sở hữu (`PropertySquare`, `RailroadSquare`, `UtilitySquare`), quản lý giá mua (`price`), chủ sở hữu (`owner`), trạng thái thế chấp (`isMortgaged`), thao tác mua (`canBuy`, `buyAsset`), thế chấp/chuộc lại (`canMortgage`, `mortgage`, `canUnmortgage`, `unmortgage`) và khung `applyEffect(Player p)` ủy quyền tính thuê qua `calculateRent(Player visitor)`.
* `ColorGroup`: Enum định nghĩa 8 nhóm màu (`BROWN` đến `DARK_BLUE`) kèm tên hiển thị và tổng số ô trong từng nhóm (`2` hoặc `3`).
* `PropertySquare`: Quản lý đất màu, cấp nhà (`houseLevel` từ 0 đến 5), `houseCost`, hệ số tiền thuê (`RENT_MULTIPLIERS = {1, 5, 15, 36, 44, 52}`), nhân đôi khi đủ bộ màu ở cấp 0, kiểm tra thế chấp toàn nhóm màu (`canMortgage`) và nâng cấp nhà đều tay (`canUpgrade`, `upgrade`).
* `RailroadSquare`: Ô nhà ga (kế thừa `AssetSquare`), tính tiền thuê lũy tiến theo số nhà ga chủ sở hữu đang nắm giữ.
* `UtilitySquare`: Ô tiện ích (kế thừa `AssetSquare`), tính tiền thuê theo điểm xúc xắc `visitor.getLastDiceRoll()` và số tiện ích đã sở hữu.
* `JailSquare`: Phân biệt ô Vào tù (`isGoToJail = true`, ô 30) và ô Thăm tù (`isGoToJail = false`, ô 10), cung cấp các hàm nộp tiền bảo lãnh (`payBail`) và dùng thẻ ra tù (`useTicketToFree`).
* `TaxSquare`: Ô nộp thuế cho Ngân hàng (ô 4 và ô 38).
* `CardSquare` & `ChanceSquare`: Ô rút thẻ Cơ Hội / Khí Vận (`ChanceSquare` kế thừa `CardSquare` để tương thích ngược).
* `GoSquare` & `FreeParkingSquare`: Các ô góc không có chủ sở hữu tại vị trí 0 và 20.
* `square/assets/`: Bộ ảnh 40 ô (`cells_40/`, `cells_40_upright/`) và các icon nhà/khách sạn, thuế, ga tàu, tiện ích phục vụ UI.

---

## 3. Đặc Tả Chi Tiết Các Loại Ô Đã Triển Khai

### TaxSquare (Ô Thuế)

* **Vị trí:** Ô 4 (Thuế Thu nhập - $200), Ô 38 (Thuế cao cấp - $100).
* **Thuộc tính:** `taxAmount` (số tiền thuế quy định).
* **Cơ chế:** Trong `applyEffect`, gọi `p.deductMoney(taxAmount)`. Nếu người chơi không đủ tiền mặt, trừ tạm toàn bộ số dư còn lại (`p.deductMoney(p.getBalance())`) và **không** tự gọi `setBankrupt(true)` tại đây; phần nợ còn thiếu sẽ do tầng điều phối (`GameController.resolveDebtShortage` hoặc `GameUI.resolveDebtShortageUI`) xử lý thế chấp cưỡng chế hoặc tuyên bố phá sản.

### RailroadSquare (Ô Nhà Ga)

* **Vị trí:** 4 ô tại các vị trí 5 (Ga Lào Cai), 15 (Ga Nam Định), 25 (Ga Quy Nhơn), 35 (Ga Sài Gòn).
* **Kế thừa `AssetSquare`:** Giá niêm yết mặc định `RAILROAD_PRICE = 200`, sử dụng chung toàn bộ cơ chế mua (`canBuy`, `buyAsset`), thế chấp/chuộc lại và `applyEffect` từ lớp cha `AssetSquare` (không viết hàm `buyRailroad` riêng).
* **Cơ chế tiền thuê (`calculateRent`):** Trả về `0` nếu `isMortgaged()`; ngược lại tra bảng `RENT_BY_COUNT = {0, 25, 50, 100, 200}` theo số lượng nhà ga chủ sở hữu đang nắm giữ (1 ga $25, 2 ga $50, 3 ga $100, 4 ga $200).

### UtilitySquare (Ô Tiện Ích)

* **Vị trí:** Ô 12 (Điện lực EVN), Ô 28 (Nước sạch Sài Gòn).
* **Kế thừa `AssetSquare`:** Giá niêm yết mặc định `UTILITY_PRICE = 150`, sử dụng chung cơ chế mua (`canBuy`, `buyAsset`), thế chấp/chuộc lại và `applyEffect` từ `AssetSquare` (không viết hàm `buyUtility` riêng).
* **Cơ chế tiền thuê (`calculateRent`):** Trả về `0` nếu `isMortgaged()`; ngược lại lấy `visitor.getLastDiceRoll()` nhân theo bảng `RENT_MULTIPLIERS_BY_COUNT = {0, 4, 10}`:
  * Chủ sở hữu có 1 tiện ích: Tiền thuê = Điểm xúc xắc × 4.
  * Chủ sở hữu có cả 2 tiện ích: Tiền thuê = Điểm xúc xắc × 10.

### CardSquare & ChanceSquare (Ô Rút Bài: Cơ Hội & Khí Vận)
* Sử dụng một lớp chung `CardSquare` cho cả ô Cơ Hội (Chance) và ô Khí Vận (Community Chest).
* **Vị trí chuẩn Monopoly:**
  * **Ô Khí Vận (Community Chest):** 2, 17, 33.
  * **Ô Cơ Hội (Chance):** 7, 22, 36.
* **Thuộc tính:** Giữ một tham chiếu tới bộ bài tương ứng (`CardDeck`), loại thẻ (`CardType`), và lá bài vừa rút (`lastDrawnCard`).
* **Cơ chế:** Trong `applyEffect(Player p, List<Player> allPlayers, Board board)`, rút 1 lá bài ở đỉnh bộ bài (`deck.drawCard()`), kích hoạt hiệu ứng (`card.applyEffect(...)`) và trả thẻ về đáy xấp bài (`deck.returnCard(card)`) nếu `!card.isKeptByPlayer()`.
* **Tính tương thích ngược:** Lớp `ChanceSquare` kế thừa từ `CardSquare`.

### GoSquare & FreeParkingSquare (Khởi Hành, Đỗ Xe)

* **Vị trí:** Ô 0 (`GoSquare` — Khởi hành `GO`), Ô 20 (`FreeParkingSquare` — Đỗ xe miễn phí).
* **Thuộc tính:** Chỉ dùng `position` và `name`, không có giá mua và không có chủ sở hữu.
* **Cơ chế:** Hàm `applyEffect(Player p)` để trống. Tiền thưởng `$200` (`Player.PASS_GO_REWARD`) khi đi qua hoặc dừng lại ô `GO` được xử lý tập trung trong `Player.move(step)` và `Player.moveTo(targetPosition, canPassGo)`.

---
