# Giải thích Lambda Expression và Cách hoạt động trong Package `card`

Tài liệu này tổng hợp khái niệm **Lambda Expression** trong Java và phân tích chi tiết cách biểu thức Lambda được thiết kế, lưu trữ và thực thi trong package `ProjectOop.card` (kèm luồng tương tác với `CardSquare` và `GameController`).

---

## 1. Lambda trong Java là gì?

### 1.1. Khái niệm
**Lambda Expression** (ra mắt từ **Java 8**) là một **hàm ẩn danh** (*anonymous function*) — tức là một đoạn mã có danh sách tham số và phần thân xử lý nhưng **không cần tên hàm** và **không cần khai báo một class riêng** để bọc nó lại.

Thay vì chỉ truyền **dữ liệu** (số, chuỗi, đối tượng) vào hàm/constructor, Lambda cho phép coi **một hành vi (đoạn logic xử lý)** như một giá trị để truyền trực tiếp làm tham số.

### 1.2. Cú pháp chuẩn
```java
(danh_sách_tham_số) -> biểu_thức_hoặc_khối_lệnh
```
Gồm 3 phần:
1. `(danh_sách_tham_số)`: Các tham số đầu vào (ví dụ `(p, all, b)`).
2. `->`: Toán tử mũi tên (*arrow token*), tách phần tham số và phần thân.
3. Phần thân thực thi có 2 dạng:
   - **Expression Lambda (1 dòng):** Không cần ngoặc nhọn `{}` hay dấu `;` bên trong.
     ```java
     (p, all, b) -> p.addMoney(50)
     ```
   - **Block Lambda (nhiều dòng):** Bọc trong cặp `{ ... }`, có thể chứa vòng lặp, câu lệnh `if`, biến cục bộ...
     ```java
     (p, all, b) -> {
         int cost = calculateRepairCost(p, 25, 100);
         p.deductMoney(cost);
     }
     ```

### 1.3. Điều kiện đi kèm: Functional Interface & Suy luận kiểu (Type Inference)
Trong Java, Lambda **không đứng độc lập** mà luôn phải gắn với một **Functional Interface** — tức là một `interface` có **duy nhất 1 phương thức trừu tượng** (*Single Abstract Method - SAM*), thường được đánh dấu bằng annotation `@FunctionalInterface`.

- **Suy luận kiểu (Type Inference):** Nhờ trình biên dịch biết trước chữ ký của phương thức duy nhất trong Functional Interface, bạn **không cần ghi lại kiểu dữ liệu** của tham số khi viết Lambda.
  Ví dụ, với `CardEffect.execute(Player player, List<Player> allPlayers, Board board)`:
  - `p` tự động được hiểu là `Player`
  - `all` tự động được hiểu là `List<Player>`
  - `b` tự động được hiểu là `Board`

### 1.4. So sánh trước và sau khi dùng Lambda (Ví dụ lá bài `CH_14`)

**Cách cũ (Anonymous Inner Class trước Java 8):**
```java
deck.addCard(new ActionCard(
        "CH_14", CardType.CHANCE, "Ngân hàng chia cổ tức",
        "Ngân hàng chia cổ tức: Nhận $50 từ Ngân hàng.",
        new CardEffect() {
            @Override
            public void execute(Player p, List<Player> all, Board b) {
                p.addMoney(50);
            }
        }
));
```

**Cách dùng Lambda (trong `CardDeck.java`):**
```java
deck.addCard(new ActionCard("CH_14", CardType.CHANCE, "Ngân hàng chia cổ tức",
        "Ngân hàng chia cổ tức: Nhận $50 từ Ngân hàng.",
        (p, all, b) -> p.addMoney(50)));
```
Cả hai cách đều tạo ra một đối tượng cài đặt `CardEffect`, nhưng Lambda loại bỏ toàn bộ mã khung rườm rà (`new CardEffect() { @Override public void execute(...) { ... } }`), chỉ giữ lại đúng phần nghiệp vụ cốt lõi.

---

## 2. Kiến trúc áp dụng Lambda trong Package `card`

Package `ProjectOop.card` kết hợp Lambda với **Strategy Pattern / Command Pattern** thông qua 4 thành phần chính, liên kết trực tiếp với `square/CardSquare.java` và `GameController.java`:

1. **`card/CardEffect.java` — Functional Interface định nghĩa "khuôn mẫu hành vi"**
   ```java
   @FunctionalInterface
   public interface CardEffect {
       void execute(Player player, List<Player> allPlayers, Board board);
   }
   ```
   Đây là "điểm neo" để Java biên dịch mọi biểu thức Lambda của 32 lá bài thành đối tượng `CardEffect`.

2. **`card/Card.java` — Lớp trừu tượng gốc của lá bài**
   Chứa các thông tin chung (`id`, `cardType`, `title`, `description`) và khai báo phương thức trừu tượng:
   - `public abstract void applyEffect(Player player, List<Player> allPlayers, Board board);`
   - `public boolean isKeptByPlayer()` (mặc định trả về `false`).

3. **`card/ActionCard.java` — Lớp cụ thể nắm giữ Lambda (`CardEffect`)**
   Thay vì tạo 32 lớp con kế thừa `Card`, chỉ có duy nhất lớp `ActionCard` nhận vào một đối tượng `CardEffect` thông qua **Composition**:
   ```java
   public class ActionCard extends Card {
       private final CardEffect effect;
       private final boolean keepByPlayer;
       ...
       @Override
       public void applyEffect(Player player, List<Player> allPlayers, Board board) {
           if (effect != null) {
               effect.execute(player, allPlayers, board);
           }
       }
   }
   ```

4. **`card/CardDeck.java` — Nơi khởi tạo 32 lá bài bằng Lambda**
   Hai factory method `createChanceDeck()` (16 lá `CH_01` – `CH_16`) và `createCommunityChestDeck()` (16 lá `CC_01` – `CC_16`) truyền trực tiếp 32 biểu thức Lambda vào constructor của `ActionCard`.

```mermaid
classDiagram
    class Card {
        <<abstract>>
        #String id
        #CardType cardType
        #String title
        #String description
        +applyEffect(Player, List~Player~, Board)*
        +isKeptByPlayer() boolean
    }
    class CardEffect {
        <<FunctionalInterface>>
        +execute(Player, List~Player~, Board)
    }
    class ActionCard {
        -CardEffect effect
        -boolean keepByPlayer
        +ActionCard(id, type, title, desc, CardEffect, boolean)
        +applyEffect(Player, List~Player~, Board)
        +isKeptByPlayer() boolean
    }
    class CardDeck {
        +createChanceDeck()$ CardDeck
        +createCommunityChestDeck()$ CardDeck
        +drawCard() Card
        +returnCard(Card)
    }

    Card <|-- ActionCard
    ActionCard o--> CardEffect : delegates execute()
    CardDeck ..> ActionCard : creates with Lambda
```

---

## 3. Cách Lambda hoạt động qua 2 giai đoạn

Điểm quan trọng nhất khi hiểu Lambda là **thời điểm viết Lambda không phải là thời điểm code bên trong Lambda chạy**. Quá trình này chia thành 2 giai đoạn tách biệt:

### Giai đoạn 1: Khởi tạo (Đóng gói hành vi — chưa thực thi)
Khi bàn cờ khởi tạo gọi `CardDeck.createChanceDeck()` và `CardDeck.createCommunityChestDeck()`:
- Mỗi lệnh `new ActionCard(..., (p, all, b) -> ...)` chỉ **đóng gói đoạn logic** thành một instance của `CardEffect` và lưu vào thuộc tính `private final CardEffect effect` bên trong `ActionCard`.
- **Chưa có bất kỳ câu lệnh nào bên trong thân Lambda được chạy** (chưa ai bị trừ tiền, cộng tiền hay di chuyển).

### Giai đoạn 2: Thực thi tại Runtime (Khi người chơi rút trúng thẻ)
Khi người chơi dừng chân tại ô Cơ Hội / Khí Vận (`CardSquare`), chuỗi lời gọi diễn ra như sau:

1. `GameController.handleCardSquare(player, cardSq)` gọi `cardSq.applyEffect(player, activePlayers, board)`.
2. `CardSquare.applyEffect(...)` rút lá trên cùng bằng `deck.drawCard()` (lấy ra một đối tượng `ActionCard`) và lưu vào `lastDrawnCard`.
3. `CardSquare` gọi `card.applyEffect(p, allPlayers, board)`.
4. `ActionCard.applyEffect(...)` kiểm tra `effect != null` và gọi **`effect.execute(player, allPlayers, board)`**. **Lúc này, phần thân Lambda của lá bài đó mới thực sự chạy** với dữ liệu thật của `player`, `activePlayers` và `board`.
5. Quay lại `CardSquare`: nếu `!card.isKeptByPlayer()`, lá bài được trả về đáy bộ bài bằng `deck.returnCard(card)` (còn thẻ giữ lại như `CH_11`, `CC_05` thì không trả ngay).
6. Quay lại `GameController.handleCardSquare(...)`:
   - Nếu `drawnCard.isKeptByPlayer()`, lưu lá bài vào `heldGetOutOfJailCards`.
   - Gọi `handleCardFinancialShortage(player, drawnCard)` để xử lý cứu nợ / thế chấp cưỡng chế / phá sản nếu hiệu ứng Lambda vừa làm số dư bị âm.
   - Nếu vị trí người chơi thay đổi (`player.getPosition() != posBefore`) và không ở tù, kích hoạt tiếp hiệu ứng ô mới (trừ trường hợp tiền thuê đặc biệt của `CH_04`, `CH_05`, `CH_06` đã được xử lý ngay trong Lambda).

```mermaid
sequenceDiagram
    participant GC as GameController
    participant CS as CardSquare
    participant Deck as CardDeck
    participant AC as ActionCard
    participant Lambda as CardEffect (Lambda)

    GC->>CS: applyEffect(player, activePlayers, board)
    CS->>Deck: drawCard()
    Deck-->>CS: trả về ActionCard
    CS->>AC: applyEffect(player, activePlayers, board)
    AC->>Lambda: execute(player, activePlayers, board)
    Note over Lambda: Thân Lambda mới chạy tại đây<br/>(cộng/trừ tiền, di chuyển, vào tù...)
    Lambda-->>AC: xong
    AC-->>CS: xong
    alt !card.isKeptByPlayer()
        CS->>Deck: returnCard(card)
    end
    CS-->>GC: trả về drawnCard
    GC->>GC: handleCardFinancialShortage() & kiểm tra đổi vị trí
```

---

## 4. Phân loại các dạng Lambda đang dùng trong `CardDeck.java`

Tất cả 32 lá bài đều dùng chung chữ ký `(p, all, b)` nhưng mức độ sử dụng 3 tham số này khác nhau theo 4 nhóm:

| Nhóm | Số lá tiêu biểu | Tham số thực dùng | Mục đích |
| :--- | :--- | :--- | :--- |
| **A. Expression Lambda (1 dòng)** | `CH_01`–`CH_03`, `CH_07`–`CH_11`, `CH_13`–`CH_15`, `CC_01`–`CC_08`, `CC_10`–`CC_13`, `CC_15`, `CC_16` | Chỉ dùng `p` (`all` và `b` bỏ qua) | Di chuyển cố định, cộng/trừ tiền đơn lẻ, vào tù, thêm vé ra tù |
| **B. Block Lambda gọi helper nội bộ** | `CH_12`, `CC_14` | Dùng `p` | Tính phí sửa chữa nhà/khách sạn qua `calculateRepairCost()` rồi trừ tiền |
| **C. Block Lambda đa người chơi** | `CH_16`, `CC_09` | Dùng `p` và `all` | Thu hoặc trả tiền cho từng người chơi khác còn hoạt động |
| **D. Block Lambda tương tác bàn cờ** | `CH_04`, `CH_05`, `CH_06` | Dùng `p` và `b` | Tìm ô Tiện ích / Ga tàu gần nhất trên `Board` và tính tiền thuê đặc biệt |

### Minh họa chi tiết từng nhóm trong `CardDeck.java`

- **Nhóm A — Expression Lambda (1 dòng):**
  ```java
  // Di chuyển qua GO nhận $200 (CH_01)
  (p, all, b) -> p.moveTo(0, true)

  // Cộng tiền trực tiếp (CC_02)
  (p, all, b) -> p.addMoney(200)

  // Giữ thẻ ra tù miễn phí — truyền thêm keepByPlayer = true (CH_11, CC_05)
  new ActionCard("CH_11", CardType.CHANCE, "Thẻ ra tù miễn phí",
          "Thẻ này được giữ lại cho đến khi cần dùng hoặc bán lại.",
          (p, all, b) -> p.addOutOfJailTicket(), true)
  ```
  *Lưu ý:* Dù chỉ dùng `p`, Lambda **vẫn phải khai báo đủ 3 tham số `(p, all, b)`** để khớp đúng chữ ký của `CardEffect.execute(Player, List<Player>, Board)`.

- **Nhóm B — Block Lambda tính phí bảo trì (`CH_12`, `CC_14`):**
  ```java
  (p, all, b) -> {
      int cost = calculateRepairCost(p, 25, 100);
      p.deductMoney(cost);
  }
  ```

- **Nhóm C — Block Lambda tương tác nhiều người chơi (`CH_16`, `CC_09`):**
  ```java
  // CC_09: Thu của mỗi người chơi khác chưa phá sản $10
  (p, all, b) -> {
      if (all != null) {
          for (Player other : all) {
              if (other != p && !other.isBankrupt()) {
                  other.deductMoney(10);
                  p.addMoney(10);
              }
          }
      } else {
          p.addMoney(10);
      }
  }
  ```

- **Nhóm D — Block Lambda tương tác bàn cờ (`CH_04`, `CH_05`, `CH_06`):**
  ```java
  // CH_04: Tìm ô Điện lực (12) hoặc Nước sạch (28) gần nhất phía trước
  (p, all, b) -> {
      int[] utilities = {12, 28};
      int target = findNearestSquare(p.getPosition(), utilities);
      p.moveTo(target, true);
      if (b != null) {
          Square sq = b.getSquare(target);
          if (sq instanceof UtilitySquare) {
              UtilitySquare util = (UtilitySquare) sq;
              Player owner = util.getOwner();
              if (owner != null && owner != p && !util.isMortgaged()) {
                  int roll = p.getLastDiceRoll() > 0 ? p.getLastDiceRoll() : 7;
                  int rent = roll * 10;
                  p.deductMoney(rent);
                  owner.addMoney(rent);
              }
          }
      }
  }
  ```

---

## 5. Tại sao thiết kế dùng Lambda trong `card` lại hiệu quả?

1. **Tránh bùng nổ số lượng class (*Class Explosion*):**
   Nếu kế thừa trực tiếp từ `Card` cho mỗi lá bài khác nhau, dự án sẽ phải tạo tới **32 file/class** (`MoveToGoCard`, `BirthdayCard`, `TaxRepairCard`, ...). Với `ActionCard` + `CardEffect` Lambda, toàn bộ 32 lá bài chỉ cần **1 class `ActionCard`** và được khai báo tập trung trong `CardDeck.java`.
2. **Tuân thủ Open/Closed Principle (OCP) & Strategy Pattern:**
   Mỗi hiệu ứng là một chiến lược (`CardEffect`) độc lập. Khi cần thêm lá bài mới (ví dụ thưởng $300), chỉ cần thêm một dòng `deck.addCard(new ActionCard(..., (p, all, b) -> p.addMoney(300)))` mà **không phải sửa** `Card`, `ActionCard` hay `CardSquare`.
3. **Tách biệt rạch ròi giữa Data/Model và Controller/UI (MVC):**
   Các Lambda trong `CardDeck` chỉ tập trung thay đổi dữ liệu Domain (`Player`, `Board`), không chứa `System.out.println` hay code giao diện Swing. Việc hiển thị nội dung thẻ và xử lý cứu nợ/phá sản sau đó được `GameController` và tầng `ui` đảm nhiệm thống nhất.
4. **Một vài điểm cần lưu ý khi sử dụng:**
   - Khi debug hoặc đọc stack trace lỗi, tên phương thức sinh ra từ Lambda có dạng ẩn danh (ví dụ `CardDeck.lambda$createChanceDeck$...`).
   - Những Lambda lặp lại logic dài (như `CH_05` và `CH_06` đều xử lý "tiến tới Ga tàu gần nhất") có thể tách thành hàm helper `private static` trong `CardDeck` (tương tự `calculateRepairCost` và `findNearestSquare`) rồi gọi lại bên trong Lambda cho gọn hơn.

---

## 6. Hỏi đáp nhanh (Dùng khi bảo vệ đồ án OOP)

- **Hỏi: Tại sao `CardEffect` lại đánh dấu `@FunctionalInterface`?**
  > *Đáp:* Để khẳng định interface chỉ có duy nhất 1 phương thức trừu tượng (`execute`), cho phép dùng Lambda Expression thay cho Anonymous Class, đồng thời để trình biên dịch báo lỗi ngay nếu sau này có người vô tình thêm phương thức trừu tượng thứ hai vào `CardEffect`.

- **Hỏi: Tại sao không viết một hàm `switch (card.getId())` khổng lồ thay cho Lambda?**
  > *Đáp:* `switch-case` vi phạm nguyên lý Open/Closed (mỗi lần thêm lá bài phải sửa lại hàm trung tâm) và dồn toàn bộ logic vào một chỗ. Dùng `ActionCard` + Lambda giúp **hiệu ứng đi liền với dữ liệu của chính lá bài đó** theo đúng tư duy hướng đối tượng (Strategy Pattern).

- **Hỏi: Thời điểm `createChanceDeck()` chạy, code trong Lambda có thực thi luôn không?**
  > *Đáp:* Không. Lúc đó Lambda chỉ được tạo thành đối tượng `CardEffect` và cất trong thuộc tính `effect` của `ActionCard` (cơ chế *Lazy Execution*). Chỉ khi người chơi rút trúng thẻ và `ActionCard.applyEffect()` gọi `effect.execute(...)` thì code bên trong Lambda mới chạy.

- **Hỏi: Nếu một Lambda không cần dùng tới `all` và `b` (như `(p, all, b) -> p.addMoney(50)`), có bỏ bớt tham số được không?**
  > *Đáp:* Không. Số lượng tham số của Lambda phải khớp chính xác với phương thức trừu tượng `execute(Player, List<Player>, Board)` trong `CardEffect`.
