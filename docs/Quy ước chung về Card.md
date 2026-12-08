# Hướng Dẫn Kỹ Thuật & Quy Ước Package Card

Package `ProjectOop.card` chịu trách nhiệm quản lý toàn bộ hệ thống thẻ bài trong game Cờ Tỷ Phú (Monopoly), bao gồm 2 bộ bài chính: **Cơ Hội (Chance)** và **Khí Vận (Community Chest)**.

---

## 1. Nguyên Tắc Cốt Lõi Khi Thiết Kế Hệ Thống Thẻ Bài

1. **Tuân thủ kiến trúc "1 Đối tượng = 1 Package":**
   * Package `ProjectOop.card` tự quản lý logic các lá bài (`Card`, `CardDeck`, `CardType`...) và thư mục tài nguyên `assets/` (hình ảnh minh họa thẻ, khung bài).
   
2. **Không đưa I/O vào Class:**
   * Không dùng `System.in`, `Scanner`, hoặc gắn trực tiếp cửa sổ đồ họa vào class thẻ bài.
   * Thẻ bài chỉ thực thi logic nghiệp vụ dựa trên dữ liệu (`Player`, `Board`, danh sách người chơi) và trả về thông tin kết quả (text/event) để `GameController` hoặc UI hiển thị.

3. **Nguyên lý vòng lặp bộ bài (Deck Cycle):**
   * Khi bắt đầu ván chơi, mỗi bộ bài (16 lá) được xáo ngẫu nhiên (`shuffle()`).
   * Người chơi rút lá bài trên cùng (`drawCard()` / `pollFirst()`), thực thi hiệu ứng `applyEffect()`.
   * **Ngoại lệ lá "Ra tù miễn phí" (Get Out of Jail Free):** Thẻ này được người chơi giữ lại trong túi (`outOfJailFreeTickets++` qua `addOutOfJailTicket()`) và **không** trả về bộ bài cho đến khi đã được sử dụng hoặc giao dịch.
   * Sau khi thực thi xong, lá bài thường được đưa xuống dưới đáy xấp bài (`returnCard()` / `addLast()`).

4. **Tương thích với các phương thức có sẵn của `Player`:**
   * Di chuyển: Dùng `p.moveTo(targetPos, canPassGo)` hoặc `p.move(steps)`.
   * Tiền tệ: Dùng `p.addMoney(amount)` và `p.deductMoney(amount)`.
   * Đi tù: Dùng `p.sendToJail()` (không qua ô GO, không cộng tiền).

---

## 2. Thiết Kế Hướng Đối Tượng (OOP Architecture)

### 2.1. Cấu trúc thư mục hiện tại (Đã hoàn thành)
```text
📦 ProjectOop
 ┗ 📂 card
   ┣ 📜 Quy ước chung về Card.md      # Tài liệu này
   ┣ 📜 Card.java                    # Lớp trừu tượng (Abstract Class)
   ┣ 📜 ActionCard.java              # Lớp thẻ cụ thể thực thi CardEffect
   ┣ 📜 CardEffect.java              # Functional Interface (Strategy/Command)
   ┣ 📜 CardType.java                # Enum (CHANCE, COMMUNITY_CHEST)
   ┣ 📜 CardDeck.java                # Quản lý xấp bài, xáo bài, rút bài & 32 lá chuẩn
   ┗ 📂 assets                       # Ảnh 32 lá bài (CH_01..16, CC_01..16), mặt sau & template
```

### 2.2. Lớp Trừu Tượng `Card`, `ActionCard` và `CardEffect`
* **Thuộc tính của `Card`:**
  * `protected String id`: Mã định danh lá bài (ví dụ: `"CH_01"`, `"CC_01"`).
  * `protected CardType cardType`: Loại thẻ (`CHANCE` hoặc `COMMUNITY_CHEST`).
  * `protected String title`: Tên ngắn gọn của lá bài.
  * `protected String description`: Nội dung chi tiết in trên thẻ.
* **Phương thức cốt lõi của `Card`:**
  ```java
  public abstract void applyEffect(Player player, List<Player> allPlayers, Board board);
  public void applyEffect(Player player) { applyEffect(player, null, null); }
  public boolean isKeptByPlayer() { return false; }
  ```
* **Triển khai bằng `ActionCard` & `@FunctionalInterface CardEffect`:**
  * `CardEffect` định nghĩa hàm `void execute(Player player, List<Player> allPlayers, Board board)` để truyền hiệu ứng dưới dạng Lambda trong `CardDeck.createChanceDeck()` và `CardDeck.createCommunityChestDeck()`.
  * `ActionCard` kế thừa `Card`, đóng gói `CardEffect` và cờ `boolean keepByPlayer` (mặc định `false`, đặt `true` cho thẻ *Ra tù miễn phí*).

---

## 3. Danh Mục 16 Lá Bài CHANCE (Cơ Hội)

> **Lưu ý ánh xạ bàn cờ Việt Nam trong `Board.java`:**
> * Ô **GO**: Ô 0
> * Ô **Hải Phòng** (St. Charles Place): Ô 11
> * Ô **Nha Trang** (Illinois Avenue): Ô 24
> * Ô **Hà Nội** (Boardwalk): Ô 39
> * Ô **Ga Lào Cai** (Reading Railroad): Ô 5
> * Các ô Ga tàu: 5, 15, 25, 35
> * Các ô Tiện ích: 12 (Điện), 28 (Nước)

| ID | Tên lá bài | Nội dung chi tiết | Logic xử lý trong `applyEffect` |
|:---|:---|:---|:---|
| **CH_01** | Tiến tới ô GO | *Tiến thẳng tới ô Khởi hành (GO). Nhận $200.* | `player.moveTo(0, true)` |
| **CH_02** | Tiến tới Nha Trang | *Tiến thẳng tới Nha Trang (ô 24). Nếu đi qua GO, nhận $200.* | `player.moveTo(24, true)` |
| **CH_03** | Tiến tới Hải Phòng | *Tiến thẳng tới Hải Phòng (ô 11). Nếu đi qua GO, nhận $200.* | `player.moveTo(11, true)` |
| **CH_04** | Tiến tới Dịch vụ Tiện ích gần nhất | *Đi tới Công ty Điện hoặc Nước gần nhất. Nếu chưa có chủ, được mua từ Ngân hàng. Nếu đã có chủ, tung xúc xắc và trả gấp 10 lần số điểm vừa tung.* | Tìm ô tiện ích gần nhất (12 hoặc 28). `player.moveTo(nearestUtility, true)`. Kích hoạt tiền thuê đặc biệt (x10 xúc xắc). |
| **CH_05** | Tiến tới Ga tàu gần nhất (1) | *Đi tới Ga tàu gần nhất. Nếu đã có chủ, trả gấp đôi tiền thuê thông thường. Nếu chưa có chủ, có thể mua từ Ngân hàng.* | Tìm Ga gần nhất (5, 15, 25, 35). `player.moveTo(nearestRailroad, true)`. Áp dụng x2 tiền thuê nếu có chủ. |
| **CH_06** | Tiến tới Ga tàu gần nhất (2) | *Đi tới Ga tàu gần nhất (lá số 2, hiệu ứng tương tự CH_05).* | Tương tự **CH_05**. |
| **CH_07** | Chuyến đi đến Ga Lào Cai | *Đi thẳng đến Ga Lào Cai (ô 5). Nếu đi qua GO, nhận $200.* | `player.moveTo(5, true)` |
| **CH_08** | Tiến tới Hà Nội | *Tiến thẳng tới ô đắt giá nhất: Hà Nội (ô 39).* | `player.moveTo(39, false)` |
| **CH_09** | Đi lùi 3 ô | *Lùi lại 3 ô và kích hoạt hiệu ứng của ô dừng chân.* | `player.move(-3)`. Sau đó gọi `board.getSquare(player.getPosition()).applyEffect(player)`. |
| **CH_10** | Vào tù ngay lập tức | *Vào tù ngay lập tức. Không đi qua ô GO, không nhận $200.* | `player.sendToJail()` |
| **CH_11** | Thẻ ra tù miễn phí | *Thẻ này được giữ lại cho đến khi cần dùng hoặc bán lại.* | `player.addOutOfJailTicket()` (`keepByPlayer = true`). Không đưa lại vào xấp bài cho đến khi dùng xong. |
| **CH_12** | Sửa chữa bất động sản | *Bảo trì toàn bộ tài sản: Trả $25 cho mỗi căn nhà, $100 cho mỗi khách sạn đang sở hữu.* | Gọi `CardDeck.calculateRepairCost(player, 25, 100)`, sau đó `player.deductMoney(cost)`. |
| **CH_13** | Phạt vi phạm giao thông | *Chạy quá tốc độ: Nộp phạt $15 cho Ngân hàng.* | `player.deductMoney(15)` |
| **CH_14** | Ngân hàng chia cổ tức | *Ngân hàng chia cổ tức: Nhận $50 từ Ngân hàng.* | `player.addMoney(50)` |
| **CH_15** | Đáo hạn khoản vay | *Khoản vay xây dựng của bạn đáo hạn: Nhận $150.* | `player.addMoney(150)` |
| **CH_16** | Bầu làm Chủ tịch HĐQT | *Bạn được bầu làm Chủ tịch HĐQT: Trả cho mỗi người chơi khác $50.* | Duyệt `allPlayers`. Với mỗi người khác còn chơi (`!other.isBankrupt()`): `player.deductMoney(50)`, `other.addMoney(50)`. |

---

## 4. Danh Mục 16 Lá Bài COMMUNITY CHEST (Khí Vận)

| ID | Tên lá bài | Nội dung chi tiết | Logic xử lý trong `applyEffect` |
|:---|:---|:---|:---|
| **CC_01** | Tiến tới ô GO | *Tiến thẳng tới ô Khởi hành (GO). Nhận ngay $200.* | `player.moveTo(0, true)` |
| **CC_02** | Ngân hàng chuyển nhầm tiền | *Ngân hàng hạch toán nhầm có lợi cho bạn: Nhận $200.* | `player.addMoney(200)` |
| **CC_03** | Viện phí bác sĩ | *Chi phí khám bệnh bác sĩ: Trả $50.* | `player.deductMoney(50)` |
| **CC_04** | Bán cổ phiếu | *Thu lợi nhuận từ việc bán cổ phiếu: Nhận $50.* | `player.addMoney(50)` |
| **CC_05** | Thẻ ra tù miễn phí | *Thẻ này được giữ lại cho đến khi cần dùng hoặc bán lại.* | `player.addOutOfJailTicket()` (`keepByPlayer = true`). Giữ lại thẻ, chưa hoàn vào xấp bài. |
| **CC_06** | Vào tù ngay lập tức | *Đi thẳng vào tù. Không đi qua ô GO, không nhận $200.* | `player.sendToJail()` |
| **CC_07** | Quỹ tiết kiệm nghỉ lễ | *Quỹ tiết kiệm nghỉ lễ của bạn đáo hạn: Nhận $100.* | `player.addMoney(100)` |
| **CC_08** | Hoàn thuế thu nhập | *Được hoàn trả thuế thu nhập cá nhân: Nhận $20.* | `player.addMoney(20)` |
| **CC_09** | Chúc mừng sinh nhật | *Hôm nay là sinh nhật bạn: Thu của mỗi người chơi khác $10.* | Duyệt `allPlayers`. Với mỗi người chơi khác (`!other.isBankrupt()`): `other.deductMoney(10)`, `player.addMoney(10)`. |
| **CC_10** | Bảo hiểm nhân thọ đáo hạn | *Hợp đồng bảo hiểm nhân thọ đáo hạn: Nhận $100.* | `player.addMoney(100)` |
| **CC_11** | Nộp viện phí bệnh viện | *Viện phí bệnh viện: Trả $100 cho Ngân hàng.* | `player.deductMoney(100)` |
| **CC_12** | Nộp học phí | *Thanh toán học phí: Trả $50 cho Ngân hàng.* | `player.deductMoney(50)` |
| **CC_13** | Thù lao tư vấn | *Nhận thù lao từ dịch vụ tư vấn: Nhận $25.* | `player.addMoney(25)` |
| **CC_14** | Thuế bảo trì đường phố | *Đánh thuế tu sửa đường sá: Trả $40 cho mỗi căn nhà và $115 cho mỗi khách sạn.* | Gọi `CardDeck.calculateRepairCost(player, 40, 115)`, sau đó `player.deductMoney(cost)`. |
| **CC_15** | Giải nhì sắc đẹp | *Đạt giải nhì trong cuộc thi sắc đẹp: Nhận $10.* | `player.addMoney(10)` |
| **CC_16** | Tiền thừa kế | *Bạn được nhận tiền thừa kế: Nhận $100.* | `player.addMoney(100)` |

---

## 5. Các Thuật Toán Xử Lý Nghiệp Vụ Cần Chú Ý

### 5.1. Thuật toán tìm ô gần nhất (Nearest Railroad / Utility)
Trong thẻ `CH_04`, `CH_05`, `CH_06`, người chơi phải tiến tới ô Ga hoặc ô Tiện ích gần nhất phía trước mặt (được cài đặt thành phương thức `public static` trong `CardDeck.java`):
```java
public static int findNearestSquare(int currentPos, int[] candidatePositions) {
    int minDistance = 40;
    int target = candidatePositions[0];
    for (int pos : candidatePositions) {
        int distance = (pos - currentPos + 40) % 40;
        // distance == 0 nghĩa là đang đứng ngay tại ô đó, phải đi tiếp một vòng đến ô tiếp theo
        if (distance == 0) distance = 40; 
        if (distance < minDistance) {
            minDistance = distance;
            target = pos;
        }
    }
    return target;
}
```

### 5.2. Tính phí sửa chữa nhà và khách sạn
Khi người chơi rút trúng thẻ sửa nhà (`CH_12` hoặc `CC_14`), `CardDeck.calculateRepairCost(Player player, int houseCost, int hotelCost)` thực hiện:
```java
public static int calculateRepairCost(Player player, int houseCost, int hotelCost) {
    if (player == null || player.getOwnedAssets() == null) return 0;
    int houses = 0;
    int hotels = 0;

    for (AssetSquare asset : player.getOwnedAssets()) {
        if (asset instanceof PropertySquare) {
            PropertySquare prop = (PropertySquare) asset;
            int level = prop.getHouseLevel(); // 1 - 4 là nhà, 5 là khách sạn
            if (level == 5) {
                hotels++;
            } else if (level > 0 && level <= 4) {
                houses += level;
            }
        }
    }
    return (houses * houseCost) + (hotels * hotelCost);
}
```

### 5.3. Xử lý Thẻ Ra Tù Miễn Phí (`Get Out of Jail Free`)
* Khi rút trúng: Lá bài (`keepByPlayer = true`) được giữ lại ngoài `CardDeck` (không hoàn vào đáy bộ bài), gọi `player.addOutOfJailTicket()` để tăng `outOfJailFreeTickets++`.
* Khi người chơi dùng thẻ để ra tù: `JailSquare.useTicketToFree(player)` gọi `player.useOutOfJailTicket()` (`outOfJailFreeTickets--`), sau đó tầng điều phối (`GameController` hoặc `GameUI`) hoàn trả thẻ về đáy bộ bài bằng `deck.returnCard(...)`.

---

## 6. Kết Nối Với Package `Square` và Tầng Điều Phối

Trong package `ProjectOop.square` và `ProjectOop.board.Board`:
* **Dùng chung một lớp `CardSquare`:** Trong `Board.initializeBoard()`, hai bộ bài `chanceDeck` và `communityChestDeck` được khởi tạo, xáo trộn rồi truyền trực tiếp qua constructor vào từng ô `CardSquare`:
  * **Ô Khí vận (`CardType.COMMUNITY_CHEST`):** các ô `2`, `17`, `33` dùng `communityChestDeck`.
  * **Ô Cơ hội (`CardType.CHANCE`):** các ô `7`, `22`, `36` dùng `chanceDeck`.
* **Tương thích ngược:** Lớp `ChanceSquare` kế thừa từ `CardSquare` với `CardType.CHANCE`.
* **Luồng gọi tại tầng điều phối (`GameController` / `ui.GameUI`):**
  ```java
  if (sq instanceof CardSquare cardSq) {
      Card drawnCard = cardSq.applyEffect(player, activePlayers, board);
      // Hiển thị title/description của drawnCard,
      // và kích hoạt hiệu ứng ô mới nếu thẻ làm thay đổi vị trí người chơi.
  }
  ```
  Bên trong `CardSquare.applyEffect(player, allPlayers, board)`, lớp sẽ rút thẻ (`deck.drawCard()`), lưu `lastDrawnCard`, thực thi `card.applyEffect(...)`, và tự động gọi `deck.returnCard(card)` nếu `!card.isKeptByPlayer()`.
